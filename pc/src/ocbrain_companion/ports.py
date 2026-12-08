"""Required integration ports supplied by the OCBrain desktop composition root."""

from __future__ import annotations

from collections.abc import AsyncIterator, Mapping
from dataclasses import dataclass
from typing import Any, Protocol

from .contracts import AuthenticatedCommand, WorkspaceEvent


@dataclass(frozen=True, slots=True)
class AuthenticatedDevice:
    """Device identity resolved by the host pairing/authentication subsystem."""

    device_id: str
    principal_id: str
    display_name: str

    def __post_init__(self) -> None:
        if not self.device_id or not self.principal_id:
            raise ValueError("authenticated device must resolve device and principal IDs")


@dataclass(frozen=True, slots=True)
class GovernanceDecision:
    allowed: bool
    decision_id: str
    reason_code: str


class DeviceAuthenticator(Protocol):
    async def authenticate(self, credential: str) -> AuthenticatedDevice | None:
        """Validate a device credential and return its server-bound identity."""


class WorkspaceQueryPort(Protocol):
    async def query(
        self,
        *,
        principal_id: str,
        resource: str,
        filters: Mapping[str, str],
        cursor: str | None,
        limit: int,
    ) -> Mapping[str, Any]:
        """Read authorized, principal-filtered Workspace projections.

        Implementations must prevent unauthorized data and metadata existence
        leaks. This port must not read raw memory as Workspace data.
        """


class GovernancePort(Protocol):
    async def evaluate_action(
        self,
        *,
        principal_id: str,
        device_id: str,
        action: str,
        target_entity_id: str | None,
        target_entity_type: str | None,
        payload: Mapping[str, Any],
    ) -> GovernanceDecision:
        """Delegate to the existing OCBrain GovernanceKernel."""


class WorkspaceCommandPort(Protocol):
    async def submit(self, command: AuthenticatedCommand) -> Mapping[str, Any]:
        """Submit through the Workspace Application Layer.

        The implementation owns command_id idempotency, transactional domain
        mutation, EventStream append-before-projection, and result semantics.
        It must not invoke Runtime directly from this transport adapter.
        """


class WorkspaceEventPort(Protocol):
    def subscribe(
        self,
        *,
        principal_id: str,
        device_id: str,
        after_sequence: int,
    ) -> AsyncIterator[WorkspaceEvent]:
        """Yield only events visible to this principal/device, in sequence order."""
