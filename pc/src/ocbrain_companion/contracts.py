"""Transport-neutral, validated Companion protocol value objects."""

from __future__ import annotations

import json
import re
from dataclasses import dataclass
from datetime import datetime
from typing import Any, Mapping
from uuid import UUID

PROTOCOL_VERSION = "1.0"
_COMMAND_TYPE = re.compile(r"^[a-z][a-z0-9_.-]{1,127}$")
_EVENT_TYPE = re.compile(r"^[a-z][a-z0-9_.-]{1,127}$")


class ProtocolError(ValueError):
    """Raised when a wire-protocol value is malformed or unsupported."""


def _non_empty(value: Any, field: str) -> str:
    if not isinstance(value, str) or not value.strip():
        raise ProtocolError(f"{field} must be a non-empty string")
    return value


def _uuid(value: Any, field: str) -> str:
    raw = _non_empty(value, field)
    try:
        return str(UUID(raw))
    except (ValueError, AttributeError) as exc:
        raise ProtocolError(f"{field} must be a UUID") from exc


def _timestamp(value: Any, field: str) -> str:
    raw = _non_empty(value, field)
    try:
        parsed = datetime.fromisoformat(raw.replace("Z", "+00:00"))
    except ValueError as exc:
        raise ProtocolError(f"{field} must be an ISO-8601 timestamp") from exc
    if parsed.tzinfo is None or parsed.utcoffset() is None:
        raise ProtocolError(f"{field} must include a timezone")
    return parsed.isoformat()


def _json_object(value: Any, field: str) -> dict[str, Any]:
    if not isinstance(value, Mapping):
        raise ProtocolError(f"{field} must be a JSON object")
    copied = dict(value)
    try:
        json.dumps(copied, allow_nan=False)
    except (TypeError, ValueError) as exc:
        raise ProtocolError(f"{field} must contain JSON-compatible values") from exc
    return copied


@dataclass(frozen=True, slots=True)
class WorkspaceScope:
    """Authorized query scope. Descendants require their complete ancestors."""

    project_id: str | None = None
    session_id: str | None = None
    discussion_id: str | None = None

    def __post_init__(self) -> None:
        for name in ("project_id", "session_id", "discussion_id"):
            value = getattr(self, name)
            if value is not None:
                _non_empty(value, name)
        if self.session_id is not None and self.project_id is None:
            raise ProtocolError("session_id requires project_id")
        if self.discussion_id is not None and self.session_id is None:
            raise ProtocolError("discussion_id requires session_id and project_id")


@dataclass(frozen=True, slots=True)
class CommandRequest:
    """Untrusted mobile command request.

    The wire request intentionally has no issuer or principal field. The PC
    derives the issuer from the authenticated paired-device identity.
    """

    command_id: str
    command_type: str
    issued_at: str
    payload: Mapping[str, Any]
    target_entity_id: str | None = None
    target_entity_type: str | None = None
    protocol_version: str = PROTOCOL_VERSION

    def __post_init__(self) -> None:
        object.__setattr__(self, "command_id", _uuid(self.command_id, "command_id"))
        object.__setattr__(self, "command_type", _non_empty(self.command_type, "command_type"))
        if not _COMMAND_TYPE.fullmatch(self.command_type):
            raise ProtocolError("command_type has invalid syntax")
        object.__setattr__(self, "issued_at", _timestamp(self.issued_at, "issued_at"))
        if self.protocol_version != PROTOCOL_VERSION:
            raise ProtocolError(f"unsupported protocol_version: {self.protocol_version}")
        if (self.target_entity_id is None) != (self.target_entity_type is None):
            raise ProtocolError("target_entity_id and target_entity_type must be supplied together")
        if self.target_entity_id is not None:
            _non_empty(self.target_entity_id, "target_entity_id")
            _non_empty(self.target_entity_type, "target_entity_type")
        object.__setattr__(self, "payload", _json_object(self.payload, "payload"))

    @classmethod
    def from_dict(cls, raw: Mapping[str, Any]) -> "CommandRequest":
        if not isinstance(raw, Mapping):
            raise ProtocolError("command request must be an object")
        allowed = {
            "protocol_version",
            "command_id",
            "command_type",
            "issued_at",
            "target_entity_id",
            "target_entity_type",
            "payload",
        }
        unknown = set(raw) - allowed
        if unknown:
            raise ProtocolError(f"unknown command fields: {', '.join(sorted(unknown))}")
        required = {"command_id", "command_type", "issued_at", "payload"}
        missing = required - set(raw)
        if missing:
            raise ProtocolError(f"missing command fields: {', '.join(sorted(missing))}")
        return cls(
            protocol_version=raw.get("protocol_version", PROTOCOL_VERSION),
            command_id=raw["command_id"],
            command_type=raw["command_type"],
            issued_at=raw["issued_at"],
            target_entity_id=raw.get("target_entity_id"),
            target_entity_type=raw.get("target_entity_type"),
            payload=raw["payload"],
        )


@dataclass(frozen=True, slots=True)
class AuthenticatedCommand:
    """Command enriched by the PC after successful device authentication."""

    request: CommandRequest
    issued_by: str
    device_id: str

    def __post_init__(self) -> None:
        _non_empty(self.issued_by, "issued_by")
        _non_empty(self.device_id, "device_id")


@dataclass(frozen=True, slots=True)
class WorkspaceEvent:
    """Authoritative workspace event exposed to an authorized device."""

    event_id: str
    sequence: int
    event_type: str
    occurred_at: str
    payload: Mapping[str, Any]
    protocol_version: str = PROTOCOL_VERSION

    def __post_init__(self) -> None:
        object.__setattr__(self, "event_id", _uuid(self.event_id, "event_id"))
        if isinstance(self.sequence, bool) or not isinstance(self.sequence, int) or self.sequence < 1:
            raise ProtocolError("sequence must be a positive integer")
        object.__setattr__(self, "event_type", _non_empty(self.event_type, "event_type"))
        if not _EVENT_TYPE.fullmatch(self.event_type):
            raise ProtocolError("event_type has invalid syntax")
        object.__setattr__(self, "occurred_at", _timestamp(self.occurred_at, "occurred_at"))
        if self.protocol_version != PROTOCOL_VERSION:
            raise ProtocolError(f"unsupported protocol_version: {self.protocol_version}")
        object.__setattr__(self, "payload", _json_object(self.payload, "payload"))
