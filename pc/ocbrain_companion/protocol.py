"""Transport-neutral Companion protocol value objects.

These contracts are not an authorization implementation. The PC must authenticate
and authorize a command before handing it to OCBrain's Application Layer.
"""
from __future__ import annotations

from dataclasses import dataclass
from datetime import datetime
from typing import Any, Mapping
from uuid import UUID


class ProtocolValidationError(ValueError):
    """Raised when an envelope violates basic protocol invariants."""


def _require_uuid(value: str, field_name: str) -> None:
    try:
        UUID(value)
    except (ValueError, TypeError, AttributeError) as exc:
        raise ProtocolValidationError(f"{field_name} must be a UUID") from exc


def _require_timestamp(value: str, field_name: str) -> None:
    try:
        parsed = datetime.fromisoformat(value.replace("Z", "+00:00"))
    except (ValueError, TypeError, AttributeError) as exc:
        raise ProtocolValidationError(f"{field_name} must be an ISO-8601 timestamp") from exc
    if parsed.tzinfo is None:
        raise ProtocolValidationError(f"{field_name} must include a timezone")


@dataclass(frozen=True, slots=True)
class CommandEnvelope:
    """An idempotent, client-originated mutation request."""

    protocol_version: int
    command_id: str
    command_type: str
    issued_by_principal_id: str
    issued_at: str
    target_entity_type: str
    target_entity_id: str
    payload: Mapping[str, Any]

    def __post_init__(self) -> None:
        if self.protocol_version != 1:
            raise ProtocolValidationError("unsupported protocol_version")
        _require_uuid(self.command_id, "command_id")
        if not self.command_type.strip():
            raise ProtocolValidationError("command_type must not be empty")
        if not self.issued_by_principal_id.strip():
            raise ProtocolValidationError("issued_by_principal_id must not be empty")
        _require_timestamp(self.issued_at, "issued_at")
        if not self.target_entity_type.strip() or not self.target_entity_id.strip():
            raise ProtocolValidationError("target entity type and ID are required")
        if not isinstance(self.payload, Mapping):
            raise ProtocolValidationError("payload must be a mapping")


@dataclass(frozen=True, slots=True)
class EventEnvelope:
    """An authoritative event projection for client synchronization."""

    protocol_version: int
    event_id: str
    stream_id: str
    sequence: int
    event_type: str
    occurred_at: str
    entity_type: str
    entity_id: str
    payload: Mapping[str, Any]

    def __post_init__(self) -> None:
        if self.protocol_version != 1:
            raise ProtocolValidationError("unsupported protocol_version")
        _require_uuid(self.event_id, "event_id")
        if not self.stream_id.strip():
            raise ProtocolValidationError("stream_id must not be empty")
        if self.sequence < 1:
            raise ProtocolValidationError("sequence must be a positive integer")
        if not self.event_type.strip():
            raise ProtocolValidationError("event_type must not be empty")
        _require_timestamp(self.occurred_at, "occurred_at")
        if not self.entity_type.strip() or not self.entity_id.strip():
            raise ProtocolValidationError("entity type and ID are required")
        if not isinstance(self.payload, Mapping):
            raise ProtocolValidationError("payload must be a mapping")


@dataclass(frozen=True, slots=True)
class SyncCursor:
    """Last durably applied sequence for one event stream."""

    stream_id: str
    last_sequence: int

    def __post_init__(self) -> None:
        if not self.stream_id.strip():
            raise ProtocolValidationError("stream_id must not be empty")
        if self.last_sequence < 0:
            raise ProtocolValidationError("last_sequence cannot be negative")


@dataclass(frozen=True, slots=True)
class DeliveryAcknowledgement:
    """Transport receipt only; never means command acceptance or approval."""

    message_id: str
    received_at: str
    recipient_device_id: str

    def __post_init__(self) -> None:
        _require_uuid(self.message_id, "message_id")
        _require_timestamp(self.received_at, "received_at")
        if not self.recipient_device_id.strip():
            raise ProtocolValidationError("recipient_device_id must not be empty")
