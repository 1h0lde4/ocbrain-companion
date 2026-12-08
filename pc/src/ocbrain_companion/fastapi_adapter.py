"""Optional FastAPI router adapter.

This module does not start a listener or create a separate Windows service.
The OCBrain desktop composition root may mount this router inside its existing
application after the real Workspace and security ports are wired.
"""

from __future__ import annotations

import json
from dataclasses import asdict
from typing import Any

from .contracts import CommandRequest, ProtocolError
from .gateway import CompanionGateway, Forbidden, InvalidRequest, Unauthorized


def create_router(gateway: CompanionGateway):
    try:
        from fastapi import APIRouter, Depends, Header, HTTPException, Query
        from fastapi.responses import StreamingResponse
        from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
    except ImportError as exc:  # pragma: no cover - optional dependency
        raise RuntimeError(
            "Install ocbrain-companion-host[api] to use the FastAPI adapter"
        ) from exc

    router = APIRouter(prefix="/companion/v1", tags=["OCBrain Companion"])
    bearer = HTTPBearer(auto_error=False)

    async def credential_from(
        credentials: HTTPAuthorizationCredentials | None = Depends(bearer),
    ) -> str:
        if credentials is None or credentials.scheme.lower() != "bearer":
            raise HTTPException(status_code=401, detail="paired-device credential required")
        return credentials.credentials

    def translate_error(exc: Exception) -> HTTPException:
        if isinstance(exc, Unauthorized):
            return HTTPException(status_code=401, detail=str(exc))
        if isinstance(exc, Forbidden):
            return HTTPException(status_code=403, detail=str(exc))
        if isinstance(exc, (InvalidRequest, ProtocolError)):
            return HTTPException(status_code=400, detail=str(exc))
        raise exc

    @router.get("/health")
    async def health() -> dict[str, str]:
        # Intentionally contains no machine, user, project, or runtime details.
        return {"status": "ready", "protocol_version": "1.0"}

    @router.get("/workspace/{resource}")
    async def query_workspace(
        resource: str,
        credential: str = Depends(credential_from),
        project_id: str | None = None,
        session_id: str | None = None,
        discussion_id: str | None = None,
        cursor: str | None = None,
        limit: int = Query(default=50, ge=1, le=200),
    ) -> Any:
        filters = {
            key: value
            for key, value in {
                "project_id": project_id,
                "session_id": session_id,
                "discussion_id": discussion_id,
            }.items()
            if value is not None
        }
        try:
            return await gateway.query(
                credential=credential,
                resource=resource,
                filters=filters,
                cursor=cursor,
                limit=limit,
            )
        except (Unauthorized, Forbidden, InvalidRequest) as exc:
            raise translate_error(exc)

    @router.post("/commands")
    async def submit_command(
        body: dict[str, Any],
        credential: str = Depends(credential_from),
    ) -> Any:
        try:
            request = CommandRequest.from_dict(body)
            return await gateway.submit_command(credential=credential, request=request)
        except (Unauthorized, Forbidden, InvalidRequest, ProtocolError) as exc:
            raise translate_error(exc)

    @router.get("/events")
    async def events(
        credential: str = Depends(credential_from),
        last_event_id: str | None = Header(default=None, alias="Last-Event-ID"),
        after_sequence: int | None = Query(default=None, ge=0),
    ):
        if last_event_id is not None:
            try:
                header_sequence = int(last_event_id)
            except ValueError as exc:
                raise HTTPException(status_code=400, detail="Last-Event-ID must be an integer") from exc
            if header_sequence < 0:
                raise HTTPException(status_code=400, detail="Last-Event-ID must be non-negative")
            if after_sequence is not None and after_sequence != header_sequence:
                raise HTTPException(status_code=400, detail="event cursor sources disagree")
            cursor = header_sequence
        else:
            cursor = after_sequence or 0

        async def event_frames():
            try:
                async for event in gateway.stream_events(
                    credential=credential,
                    after_sequence=cursor,
                ):
                    payload = json.dumps(asdict(event), separators=(",", ":"), allow_nan=False)
                    yield (
                        f"id: {event.sequence}\n"
                        f"event: {event.event_type}\n"
                        f"data: {payload}\n\n"
                    )
            except (Unauthorized, Forbidden, InvalidRequest) as exc:
                raise translate_error(exc)

        try:
            await gateway.authenticate(credential)
        except Unauthorized as exc:
            raise translate_error(exc)
        return StreamingResponse(
            event_frames(),
            media_type="text/event-stream",
            headers={
                "Cache-Control": "no-cache, no-transform",
                "X-Accel-Buffering": "no",
            },
        )

    return router
