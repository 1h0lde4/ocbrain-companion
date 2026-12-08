"""Fail-closed PC-side Companion gateway; no server lifecycle is created here."""

from __future__ import annotations

from collections.abc import AsyncIterator, Mapping
from typing import Any

from .contracts import (
    AuthenticatedCommand,
    CommandRequest,
    ProtocolError,
    WorkspaceEvent,
    WorkspaceScope,
)
from .ports import (
    DeviceAuthenticator,
    GovernancePort,
    WorkspaceCommandPort,
    WorkspaceEventPort,
    WorkspaceQueryPort,
)

QUERY_RESOURCES = frozenset(
    {
        "projects",
        "sessions",
        "discussions",
        "messages",
        "tasks",
        "executions",
        "files",
        "artifacts",
    }
)
QUERY_SCOPE_FILTERS = frozenset({"project_id", "session_id", "discussion_id"})


class Unauthorized(PermissionError):
    """The request did not authenticate as a paired device."""


class Forbidden(PermissionError):
    """The authenticated principal is not authorized for the operation."""


class InvalidRequest(ValueError):
    """The request is outside the supported Companion contract."""


class CompanionGateway:
    """Adapter from authenticated mobile requests into OCBrain application ports.

    Construction requires every authority-bearing dependency. There are no
    permissive defaults, development tokens, direct Runtime calls, or own
    server lifecycle. The desktop composition root owns the instance.
    """

    def __init__(
        self,
        *,
        authenticator: DeviceAuthenticator,
        workspace_queries: WorkspaceQueryPort,
        governance: GovernancePort,
        commands: WorkspaceCommandPort,
        events: WorkspaceEventPort,
    ) -> None:
        self._authenticator = authenticator
        self._workspace_queries = workspace_queries
        self._governance = governance
        self._commands = commands
        self._events = events

    async def authenticate(self, credential: str):
        if not isinstance(credential, str) or not credential.strip():
            raise Unauthorized("missing device credential")
        device = await self._authenticator.authenticate(credential)
        if device is None:
            raise Unauthorized("device credential is invalid or revoked")
        return device

    async def query(
        self,
        *,
        credential: str,
        resource: str,
        filters: Mapping[str, str] | None = None,
        cursor: str | None = None,
        limit: int = 50,
    ) -> Mapping[str, Any]:
        if resource not in QUERY_RESOURCES:
            raise InvalidRequest("unsupported Workspace query resource")
        if isinstance(limit, bool) or not isinstance(limit, int) or not 1 <= limit <= 200:
            raise InvalidRequest("limit must be between 1 and 200")

        scope_filters = dict(filters or {})
        unknown_filters = set(scope_filters) - QUERY_SCOPE_FILTERS
        if unknown_filters:
            raise InvalidRequest("unsupported Workspace scope filter")
        try:
            WorkspaceScope(
                project_id=scope_filters.get("project_id"),
                session_id=scope_filters.get("session_id"),
                discussion_id=scope_filters.get("discussion_id"),
            )
        except ProtocolError as exc:
            raise InvalidRequest("Workspace query scope is missing an ancestor") from exc

        device = await self.authenticate(credential)
        return await self._workspace_queries.query(
            principal_id=device.principal_id,
            resource=resource,
            filters=scope_filters,
            cursor=cursor,
            limit=limit,
        )

    async def submit_command(
        self, *, credential: str, request: CommandRequest
    ) -> Mapping[str, Any]:
        device = await self.authenticate(credential)
        decision = await self._governance.evaluate_action(
            principal_id=device.principal_id,
            device_id=device.device_id,
            action=request.command_type,
            target_entity_id=request.target_entity_id,
            target_entity_type=request.target_entity_type,
            payload=request.payload,
        )
        if not decision.allowed:
            raise Forbidden("OCBrain GovernanceKernel denied the command")

        command = AuthenticatedCommand(
            request=request,
            issued_by=device.principal_id,
            device_id=device.device_id,
        )
        return await self._commands.submit(command)

    async def stream_events(
        self, *, credential: str, after_sequence: int
    ) -> AsyncIterator[WorkspaceEvent]:
        if isinstance(after_sequence, bool) or not isinstance(after_sequence, int) or after_sequence < 0:
            raise InvalidRequest("after_sequence must be a non-negative integer")
        device = await self.authenticate(credential)
        last_sequence = after_sequence
        async for event in self._events.subscribe(
            principal_id=device.principal_id,
            device_id=device.device_id,
            after_sequence=after_sequence,
        ):
            # Defend the wire stream from duplicate or out-of-order replay.
            if event.sequence <= last_sequence:
                continue
            last_sequence = event.sequence
            yield event
