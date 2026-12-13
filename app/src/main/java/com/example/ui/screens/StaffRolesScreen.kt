package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.LabInvite
import com.example.model.StaffMember
import com.example.model.StaffRole
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffRolesScreen(
    labName: String,
    currentUserId: String,
    currentUserEmail: String,
    currentRole: StaffRole,
    staffMembers: List<StaffMember>,
    sentInvites: List<LabInvite>,
    onBack: () -> Unit,
    onInviteStaff: (email: String, role: StaffRole) -> Unit,
    onUpdateStaffRole: (staffUid: String, role: StaffRole, active: Boolean) -> Unit,
    onRevokeInvite: (inviteId: String) -> Unit,
    onSyncStaffAccess: () -> Unit,
    onSwitchWorkspace: () -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler { onBack() }

    var inviteEmail by remember { mutableStateOf("") }
    var inviteRole by remember { mutableStateOf(StaffRole.RECEPTION) }
    val isAdmin = currentRole.canManageStaffAndSettings

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Team, Staff Roles & Cloud Sync", style = MaterialTheme.typography.titleMedium)
                        Text(labName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("staff_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Current User & Session Card
            item {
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Signed-In Account", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(currentUserEmail.ifBlank { currentUserId }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            StaffRoleBadge(role = currentRole)
                        }
                        Text(
                            text = currentRole.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onSwitchWorkspace,
                                modifier = Modifier.weight(1f).testTag("staff_switch_lab_button")
                            ) {
                                Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Switch Lab")
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = FlagHighRed),
                                border = BorderStroke(1.dp, FlagHighRed.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f).testTag("staff_sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Sign Out")
                            }
                        }
                    }
                }
            }

            // Invite Staff Form (Admin only)
            if (isAdmin) {
                item {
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.PersonAdd, contentDescription = null, tint = TealPrimary)
                                Text("Invite Staff Member", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            Text(
                                text = "Staff sign in with Google using the invited email address and automatically join this lab with their assigned role.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = inviteEmail,
                                onValueChange = { inviteEmail = it },
                                label = { Text("Staff Google Email *") },
                                placeholder = { Text("e.g., phlebo.clinic@gmail.com") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("staff_invite_email_input")
                            )
                            Text("Assign Role", style = MaterialTheme.typography.labelMedium)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StaffRole.entries.forEach { role ->
                                    FilterChip(
                                        selected = inviteRole == role,
                                        onClick = { inviteRole = role },
                                        label = { Text(role.label) }
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        onInviteStaff(inviteEmail, inviteRole)
                                        inviteEmail = ""
                                    },
                                    enabled = inviteEmail.contains("@"),
                                    modifier = Modifier.weight(1f).testTag("staff_send_invite_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Send Invite")
                                }
                                FilledTonalButton(
                                    onClick = onSyncStaffAccess,
                                    modifier = Modifier.testTag("staff_sync_access_button")
                                ) {
                                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Sync Access")
                                }
                            }
                        }
                    }
                }
            }

            // Staff Directory
            item {
                Text("Lab Team (${staffMembers.size})", style = MaterialTheme.typography.titleLarge)
            }

            items(staffMembers, key = { it.userId }) { member ->
                StaffMemberCard(
                    member = member,
                    isSelf = member.userId == currentUserId,
                    canEdit = isAdmin && member.userId != currentUserId,
                    onUpdateRole = { newRole, active ->
                        onUpdateStaffRole(member.userId, newRole, active)
                    }
                )
            }

            // Pending / Sent Invites
            if (isAdmin && sentInvites.isNotEmpty()) {
                item {
                    Text("Invitations Sent (${sentInvites.size})", style = MaterialTheme.typography.titleMedium)
                }
                items(sentInvites, key = { it.id }) { invite ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(invite.inviteEmail, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "${invite.role.label} • Status: ${invite.status}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = { onRevokeInvite(invite.id) },
                                colors = ButtonDefaults.textButtonColors(contentColor = FlagHighRed)
                            ) {
                                Text("Revoke")
                            }
                        }
                    }
                }
            }

            // Permissions Matrix Reference
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Role Permissions Matrix", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        StaffRole.entries.forEach { r ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                StaffRoleBadge(role = r)
                                Text(
                                    text = r.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StaffMemberCard(
    member: StaffMember,
    isSelf: Boolean,
    canEdit: Boolean,
    onUpdateRole: (StaffRole, Boolean) -> Unit
) {
    var roleMenuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = member.displayName.ifBlank { member.email.substringBefore("@") },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (isSelf) {
                            Surface(color = TealPrimaryContainer, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    "YOU",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TealOnPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (!member.active) {
                            Surface(color = FlagHighBg, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    "SUSPENDED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FlagHighRed,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = member.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StaffRoleBadge(role = member.role)
            }

            if (canEdit) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        OutlinedButton(
                            onClick = { roleMenuExpanded = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text("Change Role", style = MaterialTheme.typography.labelMedium)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(
                            expanded = roleMenuExpanded,
                            onDismissRequest = { roleMenuExpanded = false }
                        ) {
                            StaffRole.entries.forEach { roleOption ->
                                DropdownMenuItem(
                                    text = { Text(roleOption.label) },
                                    onClick = {
                                        roleMenuExpanded = false
                                        onUpdateRole(roleOption, member.active)
                                    }
                                )
                            }
                        }
                    }
                    TextButton(
                        onClick = { onUpdateRole(member.role, !member.active) },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = if (member.active) FlagHighRed else FlagNormalGreen
                        )
                    ) {
                        Text(if (member.active) "Suspend Access" else "Reactivate")
                    }
                }
            }
        }
    }
}

@Composable
fun StaffRoleBadge(role: StaffRole, modifier: Modifier = Modifier) {
    val (bg, fg) = when (role) {
        StaffRole.ADMIN -> TealPrimaryContainer to TealOnPrimaryContainer
        StaffRole.RECEPTION -> ClinicalBlueSecondary.copy(alpha = 0.14f) to ClinicalBlueSecondary
        StaffRole.PHLEBOTOMIST -> WarningAmberBg to WarningAmber
        StaffRole.PATHOLOGIST -> EmeraldContainer to EmeraldOnTertiaryContainer
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Text(
            text = role.label,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
