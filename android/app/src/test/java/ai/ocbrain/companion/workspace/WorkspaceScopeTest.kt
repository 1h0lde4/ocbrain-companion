package ai.ocbrain.companion.workspace

import org.junit.Assert.assertThrows
import org.junit.Test

class WorkspaceScopeTest {
    @Test
    fun discussionScopeRequiresParentSession() {
        assertThrows(IllegalArgumentException::class.java) {
            WorkspaceScope(projectId = "project-1", discussionId = "discussion-1")
        }
    }

    @Test
    fun projectAndSessionScopeIsValid() {
        WorkspaceScope(projectId = "project-1", sessionId = "session-1")
    }
}
