package ai.ocbrain.companion.workspace

/**
 * Client-side representations of the canonical OCBrain Workspace entities.
 *
 * These are read models only. The PC Workspace remains the source of truth;
 * this module must not become an independent Workspace database.
 */

enum class ProjectStatus { ACTIVE, ARCHIVED, DELETED }
enum class SessionStatus { ACTIVE, PAUSED, CLOSED, ARCHIVED }
enum class DiscussionStatus { ACTIVE, PAUSED, ARCHIVED }
enum class TaskStatus {
    PLANNED,
    AWAITING_APPROVAL,
    APPROVED,
    EXECUTING,
    COMPLETED,
    FAILED,
    CANCELLED
}
enum class FileStatus { QUARANTINED, ACCEPTED, ACTIVE, ARCHIVED, DELETED }
enum class VerificationStatus { UNVERIFIED, VERIFIED, REFUTED }

data class ProjectSummary(
    val id: String,
    val name: String,
    val description: String?,
    val status: ProjectStatus
) {
    init {
        require(id.isNotBlank()) { "Project id must not be blank" }
        require(name.isNotBlank()) { "Project name must not be blank" }
    }
}

data class SessionSummary(
    val id: String,
    val projectId: String,
    val title: String,
    val status: SessionStatus
) {
    init {
        require(id.isNotBlank() && projectId.isNotBlank())
        require(title.isNotBlank())
    }
}

data class DiscussionSummary(
    val id: String,
    val sessionId: String,
    val title: String,
    val status: DiscussionStatus,
    val parentDiscussionId: String? = null
) {
    init {
        require(id.isNotBlank() && sessionId.isNotBlank())
        require(title.isNotBlank())
        require(parentDiscussionId != id) { "A discussion cannot be its own parent" }
    }
}

data class MessageSummary(
    val id: String,
    val discussionId: String,
    val sequence: Long,
    val authorLabel: String,
    val body: String,
    val createdAt: String,
    val attachmentFileIds: List<String> = emptyList()
) {
    init {
        require(id.isNotBlank() && discussionId.isNotBlank())
        require(sequence > 0)
        require(authorLabel.isNotBlank())
    }
}

data class TaskSummary(
    val id: String,
    val sessionId: String,
    val discussionId: String?,
    val title: String,
    val status: TaskStatus,
    val latestExecutionId: String? = null
) {
    init {
        require(id.isNotBlank() && sessionId.isNotBlank())
        require(title.isNotBlank())
    }
}

data class ExecutionSummary(
    val id: String,
    val taskId: String,
    val status: String,
    val startedAt: String?,
    val completedAt: String?,
    val resultArtifactIds: List<String> = emptyList()
) {
    init {
        require(id.isNotBlank() && taskId.isNotBlank())
        require(status.isNotBlank())
    }
}

data class WorkspaceFileSummary(
    val id: String,
    val projectId: String,
    val displayName: String,
    val mimeType: String?,
    val sizeBytes: Long,
    val status: FileStatus,
    val version: Long,
    val selected: Boolean = false,
    val attached: Boolean = false,
    val referenced: Boolean = false,
    val indexed: Boolean = false,
    val memorized: Boolean = false
) {
    init {
        require(id.isNotBlank() && projectId.isNotBlank())
        require(displayName.isNotBlank())
        require(sizeBytes >= 0)
        require(version >= 1)
    }
}

data class ArtifactSummary(
    val id: String,
    val projectId: String,
    val displayName: String,
    val artifactType: String,
    val version: Long,
    val sourceTaskId: String?,
    val sourceExecutionId: String?,
    val verificationStatus: VerificationStatus
) {
    init {
        require(id.isNotBlank() && projectId.isNotBlank())
        require(displayName.isNotBlank() && artifactType.isNotBlank())
        require(version >= 1)
    }
}

/**
 * A discussion context is only valid when its full ancestor chain is present.
 * The server independently enforces authorization and context isolation.
 */
data class WorkspaceScope(
    val projectId: String,
    val sessionId: String? = null,
    val discussionId: String? = null
) {
    init {
        require(projectId.isNotBlank())
        require(sessionId == null || sessionId.isNotBlank())
        require(discussionId == null || discussionId.isNotBlank())
        require(discussionId == null || sessionId != null) {
            "Discussion scope requires its parent session"
        }
    }
}
