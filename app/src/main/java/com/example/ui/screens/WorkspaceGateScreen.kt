package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.LabInvite
import com.example.model.LabWorkspace
import com.example.ui.theme.*
import com.google.firebase.auth.FirebaseUser

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceGateScreen(
    user: FirebaseUser,
    userLabs: List<LabWorkspace>,
    pendingInvites: List<LabInvite>,
    activeLabId: String,
    isBusy: Boolean,
    errorMessage: String?,
    onCreateLab: (labName: String, centerName: String) -> Unit,
    onAcceptInvite: (LabInvite) -> Unit,
    onSelectLab: (String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var labName by remember { mutableStateOf("Diagnostic & Pathology Center") }
    var centerName by remember { mutableStateOf("Main Center") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Select or Create Lab Workspace", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = user.email ?: user.displayName ?: "Signed in",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = onSignOut,
                        enabled = !isBusy,
                        modifier = Modifier.testTag("workspace_sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Sign Out")
                    }
                }
            )
        },
        modifier = modifier
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        color = FlagHighBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = FlagHighRed)
                            Text(errorMessage, color = FlagHighRed, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                // Pending Invites Section
                if (pendingInvites.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = EmeraldContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, EmeraldTertiary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.MarkEmailUnread, contentDescription = null, tint = EmeraldTertiary)
                                Text(
                                    text = "Pending Staff Invitations (${pendingInvites.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldOnTertiaryContainer
                                )
                            }
                            pendingInvites.forEach { invite ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(invite.labName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = "Invited as: ${invite.role.label}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TealPrimary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Button(
                                            onClick = { onAcceptInvite(invite) },
                                            enabled = !isBusy,
                                            modifier = Modifier.testTag("accept_invite_${invite.id}")
                                        ) {
                                            Text("Accept & Join")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Existing Lab Workspaces Section
                if (userLabs.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Your Lab Workspaces (${userLabs.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            userLabs.forEach { lab ->
                                val isCurrent = lab.id == activeLabId
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isCurrent) TealPrimaryContainer.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                    border = BorderStroke(
                                        width = if (isCurrent) 1.5.dp else 1.dp,
                                        color = if (isCurrent) TealPrimary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = lab.settings.labName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${lab.settings.defaultCollectionCenter} • ${lab.memberUids.size} staff synced",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Button(
                                            onClick = { onSelectLab(lab.id) },
                                            enabled = !isBusy,
                                            modifier = Modifier.testTag("open_lab_${lab.id}")
                                        ) {
                                            Text(if (isCurrent) "Open Active" else "Switch Lab")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Create New Lab Workspace Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.AddBusiness, contentDescription = null, tint = TealPrimary)
                            Text(
                                text = "Create New Lab Workspace",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "Start a cloud-synced pathology lab with pre-loaded CBC, LFT, KFT, Lipid, Thyroid, HbA1c & Full Body tests. You become Admin and can invite staff anytime.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = labName,
                            onValueChange = { labName = it },
                            label = { Text("Lab / Diagnostic Center Name *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("create_lab_name_input")
                        )
                        OutlinedTextField(
                            value = centerName,
                            onValueChange = { centerName = it },
                            label = { Text("Main Collection Center / Branch") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("create_lab_center_input")
                        )
                        Button(
                            onClick = { onCreateLab(labName, centerName) },
                            enabled = !isBusy && labName.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("create_lab_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Provisioning Cloud Lab...")
                            } else {
                                Icon(Icons.Default.CloudDone, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Create Cloud Lab & Start as Admin", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
