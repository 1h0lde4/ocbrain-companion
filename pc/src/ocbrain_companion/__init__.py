"""OCBrain Companion PC-side integration contracts.

This package is deliberately an adapter boundary, not a standalone service.
The OCBrain desktop application owns its lifecycle and injects its existing
Workspace query, Governance, command, and EventStream application services.
"""

from .contracts import (
    AuthenticatedCommand,
    CommandRequest,
    ProtocolError,
    WorkspaceEvent,
    WorkspaceScope,
)
from .gateway import CompanionGateway, Forbidden, Unauthorized

__all__ = [
    "AuthenticatedCommand",
    "CommandRequest",
    "CompanionGateway",
    "Forbidden",
    "ProtocolError",
    "Unauthorized",
    "WorkspaceEvent",
    "WorkspaceScope",
]
