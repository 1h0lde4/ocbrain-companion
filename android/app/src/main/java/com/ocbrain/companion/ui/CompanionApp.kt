package com.ocbrain.companion.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private enum class WorkspaceTab(val label: String) {
    HOME("Home"),
    PROJECTS("Projects"),
    DISCUSSIONS("Discussions"),
    FILES("Files"),
    SETTINGS("Settings"),
}

@Composable
fun CompanionApp() {
    var selectedTab by remember { mutableStateOf(WorkspaceTab.HOME) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                WorkspaceTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Text(tab.label.take(1)) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        when (selectedTab) {
            WorkspaceTab.HOME -> HomeScreen(
                contentPadding = innerPadding,
                onOpenProjects = { selectedTab = WorkspaceTab.PROJECTS },
                onOpenSettings = { selectedTab = WorkspaceTab.SETTINGS },
            )
            WorkspaceTab.PROJECTS -> EmptyWorkspaceScreen(
                title = "Projects",
                explanation = "Projects will be loaded from the paired OCBrain PC. No local or sample projects are created by the Companion.",
                contentPadding = innerPadding,
            )
            WorkspaceTab.DISCUSSIONS -> EmptyWorkspaceScreen(
                title = "Discussions",
                explanation = "Discussions belong to Sessions inside Projects. Select a Project and Session after the PC Workspace API is connected.",
                contentPadding = innerPadding,
            )
            WorkspaceTab.FILES -> EmptyWorkspaceScreen(
                title = "Files & Artifacts",
                explanation = "Project Files and provenance-bearing Artifacts are separate Workspace entities. They will appear here after connection.",
                contentPadding = innerPadding,
            )
            WorkspaceTab.SETTINGS -> EmptyWorkspaceScreen(
                title = "Connection & Settings",
                explanation = "Pairing, endpoint configuration, device permissions, and network controls are not enabled in this scaffold.",
                contentPadding = innerPadding,
            )
        }
    }
}

@Composable
private fun HomeScreen(
    contentPadding: PaddingValues,
    onOpenProjects: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text(
                    text = "OCBrain Companion",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Your OCBrain Workspace, on your phone.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("PC not connected", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "No PC has been paired. The Companion does not contact a cloud service or relay.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "Local access is the default. Internet access must be configured explicitly by the owner.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(onClick = onOpenSettings) {
                        Text("Connection settings")
                    }
                }
            }
        }
        item {
            Text("Workspace", style = MaterialTheme.typography.titleLarge)
            Text(
                "Projects contain Sessions. Sessions contain independent Discussions. Tasks, Executions, Files, and Artifacts retain their OCBrain identities.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        item {
            OutlinedButton(
                onClick = onOpenProjects,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Open projects")
            }
        }
        item {
            Text(
                "The app currently shows no sample data. Workspace content will only be displayed when supplied by an authenticated OCBrain PC.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyWorkspaceScreen(
    title: String,
    explanation: String,
    contentPadding: PaddingValues,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        Text(explanation, style = MaterialTheme.typography.bodyLarge)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "Not connected",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
