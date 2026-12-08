import unittest

from ocbrain_companion.protocol import (
    CommandEnvelope,
    DeliveryAcknowledgement,
    EventEnvelope,
    ProtocolValidationError,
    SyncCursor,
)


class ProtocolContractTests(unittest.TestCase):
    def test_valid_command_envelope(self):
        envelope = CommandEnvelope(
            protocol_version=1,
            command_id="b8d78fb4-7d53-4bd2-9bb4-8d65b435db21",
            command_type="workspace.task.submit",
            issued_by_principal_id="principal-local-owner",
            issued_at="2026-12-08T10:00:00Z",
            target_entity_type="discussion",
            target_entity_id="discussion-123",
            payload={"text": "Summarize this project"},
        )
        self.assertEqual(envelope.protocol_version, 1)

    def test_command_id_must_be_uuid(self):
        with self.assertRaises(ProtocolValidationError):
            CommandEnvelope(
                protocol_version=1,
                command_id="not-a-uuid",
                command_type="workspace.task.submit",
                issued_by_principal_id="principal-local-owner",
                issued_at="2026-12-08T10:00:00Z",
                target_entity_type="discussion",
                target_entity_id="discussion-123",
                payload={},
            )

    def test_timestamp_requires_timezone(self):
        with self.assertRaises(ProtocolValidationError):
            EventEnvelope(
                protocol_version=1,
                event_id="b8d78fb4-7d53-4bd2-9bb4-8d65b435db21",
                stream_id="workspace",
                sequence=1,
                event_type="discussion.message.created",
                occurred_at="2026-12-08T10:00:00",
                entity_type="discussion",
                entity_id="discussion-123",
                payload={},
            )

    def test_event_sequence_must_be_positive(self):
        with self.assertRaises(ProtocolValidationError):
            EventEnvelope(
                protocol_version=1,
                event_id="b8d78fb4-7d53-4bd2-9bb4-8d65b435db21",
                stream_id="workspace",
                sequence=0,
                event_type="discussion.message.created",
                occurred_at="2026-12-08T10:00:00Z",
                entity_type="discussion",
                entity_id="discussion-123",
                payload={},
            )

    def test_sync_cursor_allows_initial_zero(self):
        self.assertEqual(SyncCursor("workspace", 0).last_sequence, 0)

    def test_delivery_ack_is_transport_level(self):
        ack = DeliveryAcknowledgement(
            message_id="b8d78fb4-7d53-4bd2-9bb4-8d65b435db21",
            received_at="2026-12-08T10:00:00Z",
            recipient_device_id="phone-01",
        )
        self.assertEqual(ack.recipient_device_id, "phone-01")


if __name__ == "__main__":
    unittest.main()
