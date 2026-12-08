package com.ocbrain.companion.model

/**
 * Client-side representations of authoritative OCBrain Workspace entities.
 *
 * These are transport models only. They do not create a second local domain
 * authority or define persistence semantics.
 */
data class ProjectSummary(
    val projectId: String,
    val name: String,
    val lifecycle: String,
)

data class SessionSummary(
    val sessionId: String,
    val projectId: String,
    val name: String,
    val lifecycle: String,
)

data class DiscussionSummary(
    val discussionId: String,
    val sessionId: String,
    val title: String,
    val parentDiscussionId: String?,
    val lifecycle: String,
    val updatedAt: String,
)

data class MessageSummary(
    val messageId: String,
    val discussionId: String,
    val authorKind: String,
    val body: String,
    val createdAt: String,
    val attachmentFileIds: List<String>,
)

data class TaskSummary(
    val taskId: String,
    val discussionId: String,
    val lifecycle: String,
)

data class ExecutionSummary(
    val executionId: String,
    val taskId: String,
    val lifecycle: String,
)

data class ProjectFileSummary(
    val fileId: String,
    val projectId: String,
    val displayName: String,
    val mediaType: String?,
    val sizeBytes: Long,
    val lifecycle: String,
    val version: Long,
)

data class ArtifactSummary(
    val artifactId: String,
    val projectId: String,
    val displayName: String,
    val artifactType: String,
    val version: Long,
    val verificationStatus: String,
    val sourceTaskId: String?,
    val sourceExecutionId: String?,
)
