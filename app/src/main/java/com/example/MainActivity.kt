package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.remote.FirestoreLimsRepository
import com.example.data.remote.WorkspaceAuthRepository
import com.example.model.LabOrder
import com.example.model.LabWorkspace
import com.example.model.StaffRole
import com.example.ui.auth.*
import com.example.ui.screens.*
import com.example.ui.theme.FlagHighBg
import com.example.ui.theme.FlagHighRed
import com.example.ui.theme.PathoLabTheme
import com.example.ui.viewmodel.LimsViewModel
import com.example.util.PrintAndShareHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

enum class MainNavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    OVERVIEW("Overview", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    REGISTER("Register", Icons.Filled.PersonAdd, Icons.Outlined.PersonAdd),
    SAMPLES("Samples", Icons.Filled.Biotech, Icons.Outlined.Biotech),
    DOCTORS("Doctors", Icons.Filled.MedicalServices, Icons.Outlined.MedicalServices),
    LAB_OPS("Lab Ops", Icons.Filled.Inventory2, Icons.Outlined.Inventory2)
}

sealed interface SubScreenRoute {
    data object None : SubScreenRoute
    data class Receipt(val orderId: String) : SubScreenRoute
    data class ResultEntry(val orderId: String) : SubScreenRoute
    data class ReportPreview(val orderId: String) : SubScreenRoute
    data class PatientHistory(val orderId: String) : SubScreenRoute
    data object SettingsBackup : SubScreenRoute
    data object StaffRoles : SubScreenRoute
    data object AdminPanel : SubScreenRoute
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PathoLabTheme {
                PathoLabRoot()
            }
        }
    }
}

@Composable
fun PathoLabRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val databaseId = remember(context) {
        context.getString(R.string.firestore_database_id)
    }
    val db: FirebaseFirestore = remember(databaseId) {
        Firebase.firestore(databaseId)
    }

    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    var authBusy by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(context)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            isLoading = authBusy,
            errorMessage = authError,
            onGoogleSignInClick = {
                scope.launch {
                    authBusy = true
                    authError = null
                    try {
                        val res = signInWithGoogleInteractive(context)
                        if (res.isFailure) {
                            authError = res.exceptionOrNull()?.localizedMessage
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } finally {
                        authBusy = false
                    }
                }
            }
        )
    } else {
        key(user.uid) {
            WorkspaceRouter(
                user = user,
                db = db,
                onSignOut = {
                    scope.launch {
                        signOutWithCredentialClear(context)
                    }
                }
            )
        }
    }
}

@Composable
private fun WorkspaceRouter(
    user: FirebaseUser,
    db: FirebaseFirestore,
    onSignOut: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val workspaceRepo = remember(db) { WorkspaceAuthRepository(db) }

    var membershipLoaded by remember(user.uid) { mutableStateOf(false) }
    var labsLoaded by remember(user.uid) { mutableStateOf(false) }

    val membership by remember(user.uid) {
        workspaceRepo.observeMembership(user.uid)
    }.collectAsStateWithLifecycle(initialValue = null)

    val userLabs by remember(user.uid) {
        workspaceRepo.observeUserLabs(user.uid)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val pendingInvites by remember(user.uid, user.email) {
        workspaceRepo.observePendingInvitesForEmail(user.email.orEmpty())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    LaunchedEffect(membership) { membershipLoaded = true }
    LaunchedEffect(userLabs) { labsLoaded = true }

    var showWorkspaceSelector by remember(user.uid) { mutableStateOf(false) }
    var activeLabOverride by remember(user.uid) { mutableStateOf<String?>(null) }
    var busy by remember(user.uid) { mutableStateOf(false) }
    var workspaceError by remember(user.uid) { mutableStateOf<String?>(null) }

    val resolvedLabId = remember(activeLabOverride, membership, userLabs) {
        val candidate = activeLabOverride ?: membership?.activeLabId
        when {
            !candidate.isNullOrBlank() && userLabs.any { it.id == candidate } -> candidate
            else -> userLabs.firstOrNull()?.id
        }
    }

    if (!membershipLoaded && !labsLoaded) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator()
                Text("Loading Cloud Lab Workspace...", style = MaterialTheme.typography.bodyMedium)
            }
        }
        return
    }

    if (resolvedLabId == null || showWorkspaceSelector) {
        WorkspaceGateScreen(
            user = user,
            userLabs = userLabs,
            pendingInvites = pendingInvites,
            activeLabId = resolvedLabId.orEmpty(),
            isBusy = busy,
            errorMessage = workspaceError,
            onCreateLab = { name, center ->
                scope.launch {
                    busy = true
                    workspaceError = null
                    try {
                        val res = workspaceRepo.createLabWorkspace(name, center)
                        if (res.isSuccess) {
                            activeLabOverride = res.getOrNull()
                            showWorkspaceSelector = false
                        } else {
                            workspaceError = res.exceptionOrNull()?.localizedMessage ?: "Failed to create lab workspace."
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } finally {
                        busy = false
                    }
                }
            },
            onAcceptInvite = { invite ->
                scope.launch {
                    busy = true
                    workspaceError = null
                    try {
                        val res = workspaceRepo.acceptLabInvite(invite)
                        if (res.isSuccess) {
                            activeLabOverride = res.getOrNull()
                            showWorkspaceSelector = false
                        } else {
                            workspaceError = res.exceptionOrNull()?.localizedMessage ?: "Failed to accept invite."
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } finally {
                        busy = false
                    }
                }
            },
            onSelectLab = { labId ->
                scope.launch {
                    busy = true
                    workspaceError = null
                    try {
                        workspaceRepo.switchActiveLab(labId)
                        activeLabOverride = labId
                        showWorkspaceSelector = false
                    } catch (e: CancellationException) {
                        throw e
                    } finally {
                        busy = false
                    }
                }
            },
            onSignOut = onSignOut
        )
    } else {
        key("${user.uid}_$resolvedLabId") {
            val viewModel: LimsViewModel = viewModel(
                key = "${user.uid}_$resolvedLabId",
                factory = viewModelFactory {
                    initializer {
                        LimsViewModel(
                            repository = FirestoreLimsRepository(
                                db = db,
                                currentUserId = user.uid,
                                labId = resolvedLabId
                            ),
                            workspaceRepo = workspaceRepo,
                            currentUserId = user.uid,
                            currentUserEmail = user.email.orEmpty()
                        )
                    }
                }
            )
            PathoLabApp(
                viewModel = viewModel,
                activeLabId = resolvedLabId,
                userLabs = userLabs,
                pendingInvitesCount = pendingInvites.size,
                onQuickSelectLab = { targetLabId ->
                    scope.launch {
                        try {
                            workspaceRepo.switchActiveLab(targetLabId)
                            activeLabOverride = targetLabId
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) { }
                    }
                },
                onSwitchWorkspace = { showWorkspaceSelector = true },
                onSignOut = onSignOut
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PathoLabApp(
    viewModel: LimsViewModel,
    activeLabId: String,
    userLabs: List<LabWorkspace>,
    pendingInvitesCount: Int,
    onQuickSelectLab: (String) -> Unit,
    onSwitchWorkspace: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val doctors by viewModel.doctors.collectAsStateWithLifecycle()
    val settlements by viewModel.settlements.collectAsStateWithLifecycle()
    val tests by viewModel.tests.collectAsStateWithLifecycle()
    val patients by viewModel.patients.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val filteredOrdersByBranch by viewModel.filteredOrdersByBranch.collectAsStateWithLifecycle()
    val availableBranches by viewModel.availableBranches.collectAsStateWithLifecycle()
    val selectedBranchFilter by viewModel.selectedBranchFilter.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    val inventory by viewModel.inventory.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val kpis by viewModel.dashboardKpis.collectAsStateWithLifecycle()
    val doctorLedgers by viewModel.doctorLedgers.collectAsStateWithLifecycle()
    val cashbookSummary by viewModel.cashbookSummary.collectAsStateWithLifecycle()
    val staffMembers by viewModel.staffMembers.collectAsStateWithLifecycle()
    val sentInvites by viewModel.sentInvites.collectAsStateWithLifecycle()
    val currentRole by viewModel.currentStaffRole.collectAsStateWithLifecycle()
    val isActiveUser by viewModel.isCurrentUserActive.collectAsStateWithLifecycle()
    val syncError by viewModel.syncError.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainNavTab.OVERVIEW) }
    var subRoute by remember { mutableStateOf<SubScreenRoute>(SubScreenRoute.None) }
    var showLabSwitcherDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.toastMessage.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (!isActiveUser) {
        Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, FlagHighRed.copy(alpha = 0.5f)),
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.Block, contentDescription = null, tint = FlagHighRed, modifier = Modifier.size(44.dp))
                    Text("Access Suspended", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Your access to ${settings.labName} has been suspended by the Lab Admin. Switch to another workspace or sign out.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onSwitchWorkspace, modifier = Modifier.weight(1f)) {
                            Text("Switch Lab")
                        }
                        Button(
                            onClick = onSignOut,
                            colors = ButtonDefaults.buttonColors(containerColor = FlagHighRed),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sign Out")
                        }
                    }
                }
            }
        }
        return
    }

    fun findOrder(orderId: String): LabOrder? = orders.firstOrNull { it.id == orderId }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val activeSub = subRoute) {
            is SubScreenRoute.Receipt -> {
                val order = findOrder(activeSub.orderId)
                if (order != null) {
                    val resolvedTubes = remember(order, tests) {
                        viewModel.resolveTubesForOrder(order)
                    }
                    ReceiptPreviewScreen(
                        order = order,
                        settings = settings,
                        tubes = resolvedTubes,
                        onBack = { subRoute = SubScreenRoute.None },
                        onOpenResultEntry = {
                            if (currentRole.canEnterResults) {
                                subRoute = SubScreenRoute.ResultEntry(order.id)
                            } else {
                                subRoute = SubScreenRoute.ReportPreview(order.id)
                            }
                        }
                    )
                } else {
                    subRoute = SubScreenRoute.None
                }
            }

            is SubScreenRoute.ResultEntry -> {
                val order = findOrder(activeSub.orderId)
                if (order != null) {
                    val resolvedTests = remember(order, tests) {
                        viewModel.resolveExpandedTestsForOrder(order)
                    }
                    TestResultEntryScreen(
                        order = order,
                        resolvedTests = resolvedTests,
                        existingResults = results,
                        allOrders = orders,
                        onBack = { subRoute = SubScreenRoute.None },
                        onSaveResults = { records, markReady ->
                            viewModel.saveTestResults(order.id, records, markReady) {
                                if (markReady) {
                                    subRoute = SubScreenRoute.ReportPreview(order.id)
                                }
                            }
                        },
                        onOpenReport = { subRoute = SubScreenRoute.ReportPreview(order.id) },
                        currentRole = currentRole
                    )
                } else {
                    subRoute = SubScreenRoute.None
                }
            }

            is SubScreenRoute.ReportPreview -> {
                val order = findOrder(activeSub.orderId)
                if (order != null) {
                    val resolvedTests = remember(order, tests) {
                        viewModel.resolveExpandedTestsForOrder(order)
                    }
                    ReportPreviewScreen(
                        order = order,
                        settings = settings,
                        resolvedTests = resolvedTests,
                        existingResults = results,
                        onBack = { subRoute = SubScreenRoute.None },
                        onEditResults = { subRoute = SubScreenRoute.ResultEntry(order.id) },
                        canEditResults = currentRole.canEnterResults
                    )
                } else {
                    subRoute = SubScreenRoute.None
                }
            }

            is SubScreenRoute.PatientHistory -> {
                val order = findOrder(activeSub.orderId)
                if (order != null) {
                    PatientHistoryScreen(
                        referenceOrder = order,
                        allOrders = orders,
                        allTests = tests,
                        allResults = results,
                        onBack = { subRoute = SubScreenRoute.None },
                        onOpenReport = { target -> subRoute = SubScreenRoute.ReportPreview(target.id) },
                        onOpenReceipt = { target -> subRoute = SubScreenRoute.Receipt(target.id) }
                    )
                } else {
                    subRoute = SubScreenRoute.None
                }
            }

            SubScreenRoute.SettingsBackup -> {
                SettingsBackupScreen(
                    settings = settings,
                    currentRole = currentRole,
                    currentUserEmail = viewModel.currentUserEmail,
                    onBack = { subRoute = SubScreenRoute.None },
                    onSaveSettings = { viewModel.updateSettings(it) },
                    onLoadDemoData = { viewModel.loadDemoData() },
                    onClearData = { viewModel.clearTransactionalData() },
                    onExportJson = { viewModel.generateBackupJson() },
                    onImportJson = { viewModel.restoreBackupJson(it) },
                    onOpenStaffRoles = { subRoute = SubScreenRoute.StaffRoles },
                    onSwitchWorkspace = onSwitchWorkspace,
                    onSignOut = onSignOut
                )
            }

            SubScreenRoute.StaffRoles -> {
                StaffRolesScreen(
                    labName = settings.labName,
                    currentUserId = viewModel.currentUserId,
                    currentUserEmail = viewModel.currentUserEmail,
                    currentRole = currentRole,
                    staffMembers = staffMembers,
                    sentInvites = sentInvites,
                    onBack = { subRoute = SubScreenRoute.None },
                    onInviteStaff = { email, role -> viewModel.inviteStaff(email, role) },
                    onUpdateStaffRole = { uid, role, active -> viewModel.updateStaffRole(uid, role, active) },
                    onRevokeInvite = { invId -> viewModel.revokeInvite(invId) },
                    onSyncStaffAccess = { viewModel.syncStaffPermissions() },
                    onSwitchWorkspace = onSwitchWorkspace,
                    onSignOut = onSignOut
                )
            }

            SubScreenRoute.AdminPanel -> {
                AdminPanelScreen(
                    settings = settings,
                    currentRole = currentRole,
                    orders = orders,
                    patients = patients,
                    tests = tests,
                    doctors = doctors,
                    settlements = settlements,
                    inventory = inventory,
                    expenses = expenses,
                    staffMembers = staffMembers,
                    sentInvites = sentInvites,
                    onBack = { subRoute = SubScreenRoute.None },
                    onSaveSettings = { viewModel.updateSettings(it) },
                    onUpdateOrder = { viewModel.updateOrderAsAdmin(it) },
                    onDeleteOrder = { viewModel.deleteOrder(it) },
                    onOpenOrderResults = { order -> subRoute = SubScreenRoute.ResultEntry(order.id) },
                    onOpenOrderReport = { order -> subRoute = SubScreenRoute.ReportPreview(order.id) },
                    onUpsertPatient = { viewModel.upsertPatient(it) },
                    onDeletePatient = { viewModel.deletePatient(it) },
                    onUpsertTest = { viewModel.upsertTest(it) },
                    onDeleteTest = { viewModel.deleteTest(it) },
                    onUpsertDoctor = { viewModel.upsertDoctor(it) },
                    onDeleteDoctor = { viewModel.deleteDoctor(it) },
                    onDeleteSettlement = { viewModel.deleteSettlement(it) },
                    onUpsertInventory = { viewModel.upsertInventoryItem(it) },
                    onDeleteInventory = { viewModel.deleteInventoryItem(it) },
                    onAddExpense = { t, c, a, m, n -> viewModel.addExpense(t, c, a, m, n) },
                    onEditExpense = { oldId, t, c, a, m, n -> viewModel.editExpense(oldId, t, c, a, m, n) },
                    onDeleteExpense = { viewModel.deleteExpense(it) },
                    onOpenStaffRoles = { subRoute = SubScreenRoute.StaffRoles },
                    onOpenSettingsBackup = { subRoute = SubScreenRoute.SettingsBackup },
                    onSwitchWorkspace = onSwitchWorkspace,
                    onSyncPermissions = { viewModel.syncStaffPermissions() }
                )
            }

            SubScreenRoute.None -> {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useNavRail = maxWidth >= 720.dp

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useNavRail) {
                            NavigationRail(
                                header = {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(top = 8.dp)
                                    ) {
                                        IconButton(onClick = { subRoute = SubScreenRoute.AdminPanel }) {
                                            Icon(Icons.Default.AdminPanelSettings, contentDescription = "Admin Control Panel")
                                        }
                                        IconButton(onClick = { subRoute = SubScreenRoute.StaffRoles }) {
                                            Icon(Icons.Default.Group, contentDescription = "Team and Roles")
                                        }
                                        IconButton(onClick = { subRoute = SubScreenRoute.SettingsBackup }) {
                                            Icon(Icons.Default.Settings, contentDescription = "Settings & Backup")
                                        }
                                    }
                                }
                            ) {
                                Spacer(Modifier.height(8.dp))
                                MainNavTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        Scaffold(
                            topBar = {
                                TopAppBar(
                                    title = {
                                        Column(
                                            modifier = Modifier
                                                .clickable { showLabSwitcherDialog = true }
                                                .testTag("topbar_lab_switcher")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = settings.labName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                Icon(
                                                    imageVector = Icons.Default.KeyboardArrowDown,
                                                    contentDescription = "Switch Lab Workspace",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Text(
                                                text = buildString {
                                                    append(selectedBranchFilter ?: settings.defaultCollectionCenter)
                                                    if (userLabs.size > 1) append(" • ${userLabs.size} Labs")
                                                    if (pendingInvitesCount > 0) append(" • $pendingInvitesCount Invite")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    },
                                    actions = {
                                        IconButton(
                                            onClick = { subRoute = SubScreenRoute.AdminPanel },
                                            modifier = Modifier.testTag("topbar_admin_panel_button")
                                        ) {
                                            Icon(
                                                Icons.Default.AdminPanelSettings,
                                                contentDescription = "Admin Panel",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clickable { subRoute = SubScreenRoute.StaffRoles }
                                                .padding(horizontal = 4.dp)
                                                .testTag("topbar_role_badge")
                                        ) {
                                            StaffRoleBadge(role = currentRole)
                                        }
                                        IconButton(
                                            onClick = { subRoute = SubScreenRoute.SettingsBackup },
                                            modifier = Modifier.testTag("topbar_settings_button")
                                        ) {
                                            Icon(Icons.Default.Settings, contentDescription = "Lab settings and backup")
                                        }
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.surface
                                    )
                                )
                            },
                            bottomBar = {
                                if (!useNavRail) {
                                    NavigationBar {
                                        MainNavTab.entries.forEach { tab ->
                                            val selected = currentTab == tab
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { currentTab = tab },
                                                icon = {
                                                    Icon(
                                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label
                                                    )
                                                },
                                                label = { Text(tab.label, maxLines = 1) },
                                                modifier = Modifier.testTag("nav_bar_${tab.name.lowercase()}")
                                            )
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { innerPadding ->
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (!syncError.isNullOrBlank()) {
                                    Surface(
                                        color = FlagHighBg,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = syncError!!,
                                                color = FlagHighRed,
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.weight(1f)
                                            )
                                            TextButton(onClick = { viewModel.dismissSyncError() }) {
                                                Text("Dismiss")
                                            }
                                        }
                                    }
                                }

                                Box(modifier = Modifier.widthIn(max = 960.dp).weight(1f).fillMaxWidth()) {
                                    when (currentTab) {
                                        MainNavTab.OVERVIEW -> DashboardScreen(
                                            settings = settings,
                                            kpis = kpis,
                                            orders = filteredOrdersByBranch,
                                            onNewRegistration = { currentTab = MainNavTab.REGISTER },
                                            onCollectSample = { id, status -> viewModel.updateOrderStatus(id, status) },
                                            onOpenResultEntry = { order -> subRoute = SubScreenRoute.ResultEntry(order.id) },
                                            onOpenReceipt = { order -> subRoute = SubScreenRoute.Receipt(order.id) },
                                            onOpenReport = { order -> subRoute = SubScreenRoute.ReportPreview(order.id) },
                                            onCollectDue = { id, amt, mode -> viewModel.collectDue(id, amt, mode) },
                                            onLoadDemoData = { viewModel.loadDemoData() },
                                            expenses = expenses,
                                            allTests = tests,
                                            allResults = results,
                                            onPrintVialLabels = { order ->
                                                PrintAndShareHelper.printVialBarcodeLabelsHtml(
                                                    context = context,
                                                    order = order,
                                                    tubes = viewModel.resolveTubesForOrder(order),
                                                    settings = settings
                                                )
                                            },
                                            onOpenHistory = { order -> subRoute = SubScreenRoute.PatientHistory(order.id) },
                                            currentRole = currentRole,
                                            availableBranches = availableBranches,
                                            selectedBranch = selectedBranchFilter,
                                            onSelectBranch = { viewModel.selectBranchFilter(it) },
                                            onSwitchLab = { showLabSwitcherDialog = true },
                                            totalLabCount = userLabs.size
                                        )

                                        MainNavTab.REGISTER -> RegistrationBillingScreen(
                                            settings = settings,
                                            doctors = doctors,
                                            tests = tests,
                                            onLookupMobile = { mob, cb -> viewModel.lookupPatientByMobile(mob, cb) },
                                            onAddDoctor = { viewModel.upsertDoctor(it) },
                                            onSubmitOrder = { name, age, gender, mobile, doc, center, colType, selTests, dType, dVal, paid, mode ->
                                                viewModel.registerOrder(
                                                    patientName = name,
                                                    age = age,
                                                    gender = gender,
                                                    mobile = mobile,
                                                    doctor = doc,
                                                    collectionCenter = center,
                                                    collectionType = colType,
                                                    selectedTestDefs = selTests,
                                                    discountType = dType,
                                                    discountValue = dVal,
                                                    amountPaid = paid,
                                                    paymentMode = mode,
                                                    onCreated = { created ->
                                                        subRoute = SubScreenRoute.Receipt(created.id)
                                                    }
                                                )
                                            },
                                            currentRole = currentRole,
                                            availableBranches = availableBranches,
                                            selectedBranchFilter = selectedBranchFilter,
                                            onSubmitCampOrder = { name, age, gender, mobile, doc, center, colType, selTests, dType, dVal, paid, mode ->
                                                viewModel.registerOrder(
                                                    patientName = name,
                                                    age = age,
                                                    gender = gender,
                                                    mobile = mobile,
                                                    doctor = doc,
                                                    collectionCenter = center,
                                                    collectionType = colType,
                                                    selectedTestDefs = selTests,
                                                    discountType = dType,
                                                    discountValue = dVal,
                                                    amountPaid = paid,
                                                    paymentMode = mode,
                                                    onCreated = { }
                                                )
                                            }
                                        )

                                        MainNavTab.SAMPLES -> SampleTrackingScreen(
                                            orders = filteredOrdersByBranch,
                                            resolveTubes = { viewModel.resolveTubesForOrder(it) },
                                            onUpdateStatus = { id, status -> viewModel.updateOrderStatus(id, status) },
                                            onOpenResultEntry = { order -> subRoute = SubScreenRoute.ResultEntry(order.id) },
                                            onOpenReport = { order -> subRoute = SubScreenRoute.ReportPreview(order.id) },
                                            onPrintVialLabels = { order ->
                                                PrintAndShareHelper.printVialBarcodeLabelsHtml(
                                                    context = context,
                                                    order = order,
                                                    tubes = viewModel.resolveTubesForOrder(order),
                                                    settings = settings
                                                )
                                            },
                                            settings = settings,
                                            onRejectSample = { id, reason -> viewModel.rejectSample(id, reason) },
                                            onMarkRecollected = { id -> viewModel.markSampleRecollected(id) },
                                            currentRole = currentRole
                                        )

                                        MainNavTab.DOCTORS -> DoctorReferralScreen(
                                            ledgers = doctorLedgers,
                                            settlements = settlements,
                                            onUpsertDoctor = { viewModel.upsertDoctor(it) },
                                            onDeleteDoctor = { viewModel.deleteDoctor(it) },
                                            onRecordSettlement = { docId, amt, note -> viewModel.recordDoctorSettlement(docId, amt, note) },
                                            orders = filteredOrdersByBranch,
                                            settings = settings,
                                            currentRole = currentRole
                                        )

                                        MainNavTab.LAB_OPS -> LabOpsScreen(
                                            tests = tests,
                                            inventory = inventory,
                                            expenses = expenses,
                                            cashbookSummary = cashbookSummary,
                                            onUpsertTest = { viewModel.upsertTest(it) },
                                            onDeleteTest = { viewModel.deleteTest(it) },
                                            onUpsertInventory = { viewModel.upsertInventoryItem(it) },
                                            onAdjustStock = { id, delta -> viewModel.adjustStock(id, delta) },
                                            onDeleteInventory = { viewModel.deleteInventoryItem(it) },
                                            onAddExpense = { t, c, a, m, n -> viewModel.addExpense(t, c, a, m, n) },
                                            onDeleteExpense = { viewModel.deleteExpense(it) },
                                            onOpenSettings = { subRoute = SubScreenRoute.SettingsBackup },
                                            onOpenStaffRoles = { subRoute = SubScreenRoute.StaffRoles },
                                            onInstallClinicalTemplates = { viewModel.installClinicalTemplates() },
                                            currentRole = currentRole
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 72.dp, start = 16.dp, end = 16.dp)
        )
    }

    if (showLabSwitcherDialog) {
        AlertDialog(
            onDismissRequest = { showLabSwitcherDialog = false },
            title = { Text("Multi-Lab Workspace Switcher") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Switch instantly between your independent Pathology Labs, or add/join another lab.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    userLabs.forEach { lab ->
                        val isSelected = lab.id == activeLabId
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showLabSwitcherDialog = false
                                    if (!isSelected) onQuickSelectLab(lab.id)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(lab.settings.labName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${lab.settings.effectiveBranches().size} branch(es) • ${lab.memberUids.size} staff",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isSelected) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Active Lab", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLabSwitcherDialog = false
                        onSwitchWorkspace()
                    }
                ) {
                    Text(
                        if (pendingInvitesCount > 0) "Create / Accept Invite ($pendingInvitesCount)"
                        else "+ New Lab / Invites"
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showLabSwitcherDialog = false }) { Text("Close") }
            }
        )
    }
}
