import asyncio
import unittest
from datetime import datetime, timezone
from uuid import uuid4

from ocbrain_companion.contracts import CommandRequest, WorkspaceEvent
from ocbrain_companion.gateway import (
    CompanionGateway,
    Forbidden,
    InvalidRequest,
    Unauthorized,
)
from ocbrain_companion.ports import AuthenticatedDevice, GovernanceDecision


class FakeAuthenticator:
    async def authenticate(self, credential):
        if credential != "paired-device-token":
            return None
        return AuthenticatedDevice(
            device_id="phone-1",
            principal_id="principal-1",
            display_name="Test phone",
        )


class FakeQueries:
    def __init__(self):
        self.last_call = None

    async def query(self, **kwargs):
        self.last_call = kwargs
        return {"items": [], "next_cursor": None}


class FakeGovernance:
    def __init__(self, allowed=True):
        self.allowed = allowed
        self.last_call = None

    async def evaluate_action(self, **kwargs):
        self.last_call = kwargs
        return GovernanceDecision(
            allowed=self.allowed,
            decision_id="decision-1",
            reason_code="allowed" if self.allowed else "denied",
        )


class FakeCommands:
    def __init__(self):
        self.submitted = []

    async def submit(self, command):
        self.submitted.append(command)
        return {"status": "accepted", "command_id": command.request.command_id}


class FakeEvents:
    def __init__(self, events):
        self.events = events
        self.last_call = None

    async def subscribe(self, **kwargs):
        self.last_call = kwargs
        for event in self.events:
            yield event


def make_event(sequence):
    return WorkspaceEvent(
        event_id=str(uuid4()),
        sequence=sequence,
        event_type="execution.progress",
        occurred_at=datetime.now(timezone.utc).isoformat(),
        payload={"progress": sequence},
    )


def build_gateway(allowed=True, events=None):
    queries = FakeQueries()
    governance = FakeGovernance(allowed)
    commands = FakeCommands()
    event_port = FakeEvents(events or [])
    gateway = CompanionGateway(
        authenticator=FakeAuthenticator(),
        workspace_queries=queries,
        governance=governance,
        commands=commands,
        events=event_port,
    )
    return gateway, queries, governance, commands, event_port


class GatewayTests(unittest.TestCase):
    def test_missing_or_invalid_credential_fails_closed(self):
        gateway, *_ = build_gateway()
        with self.assertRaises(Unauthorized):
            asyncio.run(gateway.query(credential="", resource="projects"))
        with self.assertRaises(Unauthorized):
            asyncio.run(
                gateway.query(credential="not-paired", resource="projects")
            )

    def test_query_is_scoped_to_authenticated_principal(self):
        gateway, queries, *_ = build_gateway()
        result = asyncio.run(
            gateway.query(
                credential="paired-device-token",
                resource="projects",
                filters={"project_id": "project-1"},
            )
        )
        self.assertEqual(result["items"], [])
        self.assertEqual(queries.last_call["principal_id"], "principal-1")
        self.assertEqual(queries.last_call["filters"]["project_id"], "project-1")

    def test_discussion_query_requires_parent_session_and_project(self):
        gateway, queries, *_ = build_gateway()
        with self.assertRaises(InvalidRequest):
            asyncio.run(
                gateway.query(
                    credential="paired-device-token",
                    resource="messages",
                    filters={"project_id": "project-1", "discussion_id": "discussion-1"},
                )
            )
        self.assertIsNone(queries.last_call)

    def test_unknown_query_scope_filter_is_rejected(self):
        gateway, queries, *_ = build_gateway()
        with self.assertRaises(InvalidRequest):
            asyncio.run(
                gateway.query(
                    credential="paired-device-token",
                    resource="projects",
                    filters={"filesystem_path": "C:/private"},
                )
            )
        self.assertIsNone(queries.last_call)

    def test_unknown_query_resource_is_rejected(self):
        gateway, queries, *_ = build_gateway()
        with self.assertRaises(InvalidRequest):
            asyncio.run(
                gateway.query(
                    credential="paired-device-token",
                    resource="../../memory",
                )
            )
        self.assertIsNone(queries.last_call)

    def test_governance_denial_prevents_command_submission(self):
        gateway, _, governance, commands, _ = build_gateway(allowed=False)
        request = CommandRequest.from_dict({
            "command_id": "c2b4d1f8-7a90-4cbe-9b8c-66e1be8f9b31",
            "command_type": "task.submit",
            "issued_at": "2026-12-08T10:00:00Z",
            "payload": {"text": "do work"},
        })
        with self.assertRaises(Forbidden):
            asyncio.run(
                gateway.submit_command(
                    credential="paired-device-token",
                    request=request,
                )
            )
        self.assertEqual(governance.last_call["principal_id"], "principal-1")
        self.assertEqual(commands.submitted, [])

    def test_issuer_is_derived_from_authenticated_device(self):
        gateway, _, _, commands, _ = build_gateway(allowed=True)
        request = CommandRequest.from_dict({
            "command_id": "c2b4d1f8-7a90-4cbe-9b8c-66e1be8f9b31",
            "command_type": "task.submit",
            "issued_at": "2026-12-08T10:00:00Z",
            "payload": {"text": "do work"},
        })
        asyncio.run(
            gateway.submit_command(
                credential="paired-device-token",
                request=request,
            )
        )
        self.assertEqual(len(commands.submitted), 1)
        self.assertEqual(commands.submitted[0].issued_by, "principal-1")
        self.assertEqual(commands.submitted[0].device_id, "phone-1")

    def test_event_stream_uses_principal_and_resumes_monotonically(self):
        gateway, _, _, _, events = build_gateway(
            events=[make_event(4), make_event(5), make_event(5), make_event(7)]
        )
        received = asyncio.run(collect_events(gateway))
        self.assertEqual([event.sequence for event in received], [4, 5, 7])
        self.assertEqual(events.last_call["principal_id"], "principal-1")
        self.assertEqual(events.last_call["after_sequence"], 3)

    def test_invalid_event_cursor_is_rejected(self):
        gateway, *_ = build_gateway()
        with self.assertRaises(InvalidRequest):
            asyncio.run(collect_events(gateway, after_sequence=-1))


async def collect_events(gateway, after_sequence=3):
    return [
        event
        async for event in gateway.stream_events(
            credential="paired-device-token",
            after_sequence=after_sequence,
        )
    ]


if __name__ == "__main__":
    unittest.main()
