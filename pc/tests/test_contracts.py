import unittest

from ocbrain_companion.contracts import CommandRequest, ProtocolError, WorkspaceScope


VALID_COMMAND = {
    "protocol_version": "1.0",
    "command_id": "c2b4d1f8-7a90-4cbe-9b8c-66e1be8f9b31",
    "command_type": "task.submit",
    "issued_at": "2026-12-08T10:00:00Z",
    "target_entity_id": "discussion-1",
    "target_entity_type": "discussion",
    "payload": {"text": "Summarize this project"},
}


class CommandRequestTests(unittest.TestCase):
    def test_valid_request_is_accepted(self):
        request = CommandRequest.from_dict(VALID_COMMAND)
        self.assertEqual(request.command_type, "task.submit")
        self.assertEqual(request.protocol_version, "1.0")

    def test_client_cannot_assert_issuer(self):
        body = dict(VALID_COMMAND, issued_by="admin")
        with self.assertRaises(ProtocolError):
            CommandRequest.from_dict(body)

    def test_timestamp_requires_timezone(self):
        body = dict(VALID_COMMAND, issued_at="2026-12-08T10:00:00")
        with self.assertRaises(ProtocolError):
            CommandRequest.from_dict(body)

    def test_payload_must_be_json_compatible(self):
        body = dict(VALID_COMMAND, payload={"bad": object()})
        with self.assertRaises(ProtocolError):
            CommandRequest.from_dict(body)

    def test_protocol_version_is_pinned(self):
        body = dict(VALID_COMMAND, protocol_version="2.0")
        with self.assertRaises(ProtocolError):
            CommandRequest.from_dict(body)


class WorkspaceScopeTests(unittest.TestCase):
    def test_global_scope_is_valid(self):
        WorkspaceScope()

    def test_session_requires_project(self):
        with self.assertRaises(ProtocolError):
            WorkspaceScope(session_id="session-1")

    def test_discussion_requires_session_and_project(self):
        with self.assertRaises(ProtocolError):
            WorkspaceScope(project_id="project-1", discussion_id="discussion-1")

    def test_full_scope_is_valid(self):
        WorkspaceScope(
            project_id="project-1",
            session_id="session-1",
            discussion_id="discussion-1",
        )


if __name__ == "__main__":
    unittest.main()
