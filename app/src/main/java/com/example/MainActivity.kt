package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.CategoryBudget
import com.example.data.EntryType
import com.example.data.LedgerCategory
import com.example.data.LedgerRepository
import com.example.data.LedgerTransaction
import com.example.data.SavingsGoal
import com.example.data.ThemeModeOption
import com.example.data.formatMoney
import com.example.data.formatShortTime
import com.example.ui.ClearLedgerViewModel
import com.example.ui.LedgerSnapshot
import com.example.ui.UiState
import com.example.ui.components.AddTransactionSheet
import com.example.ui.components.BudgetSheet
import com.example.ui.components.ContributeGoalSheet
import com.example.ui.components.CreateAccountSheet
import com.example.ui.components.CreateBillSheet
import com.example.ui.components.CreateGoalSheet
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.LandingScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.PlanScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.WalletsScreen
import com.example.ui.theme.ClearLedgerTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    OVERVIEW("Overview", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_overview"),
    ACTIVITY("Activity", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_activity"),
    WALLETS("Wallets", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_wallets"),
    PLAN("Plan", Icons.Rounded.EventNote, Icons.Outlined.EventNote, "nav_plan"),
    PROFILE("Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ClearLedgerRoot()
        }
    }
}

@Composable
private fun ClearLedgerRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    var showLoginScreen by remember { mutableStateOf(false) }

    if (user == null) {
        ClearLedgerTheme(darkTheme = false) {
            AnimatedContent(
                targetState = showLoginScreen,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "pre_auth_flow",
            ) { showLogin ->
                if (showLogin) {
                    AuthScreen(
                        onAuthSuccess = {
                            currentUser = Firebase.auth.currentUser
                            showLoginScreen = false
                        },
                        onBackToHome = { showLoginScreen = false },
                    )
                } else {
                    LandingScreen(
                        onOpenLogin = { showLoginScreen = true },
                        onAutoSignInSuccess = { currentUser = Firebase.auth.currentUser },
                    )
                }
            }
        }
    } else {
        key(user.uid) {
            val viewModel: ClearLedgerViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        ClearLedgerViewModel(
                            repository = LedgerRepository(db),
                            currentUserId = user.uid,
                            userDisplayName = user.displayName ?: user.email?.substringBefore("@") ?: "Planner",
                            userEmail = user.email.orEmpty(),
                        )
                    }
                },
            )
            AuthenticatedLedgerShell(viewModel = viewModel)
        }
    }
}

@Composable
private fun AuthenticatedLedgerShell(viewModel: ClearLedgerViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentTab by remember { mutableStateOf(AppDestination.OVERVIEW) }
    var txSheetConfig by remember { mutableStateOf<Pair<EntryType, String?>?>(null) }
    var showCreateAccountSheet by remember { mutableStateOf(false) }
    var showBudgetSheet by remember { mutableStateOf(false) }
    var editingBudget by remember { mutableStateOf<CategoryBudget?>(null) }
    var showCreateGoalSheet by remember { mutableStateOf(false) }
    var contributingGoal by remember { mutableStateOf<SavingsGoal?>(null) }
    var showCreateBillSheet by remember { mutableStateOf(false) }
    var inspectingTx by remember { mutableStateOf<LedgerTransaction?>(null) }

    val snapshot = (uiState as? UiState.Success)?.data
    val themeMode = ThemeModeOption.fromCode(snapshot?.profile?.themeMode ?: "SYSTEM")
    val useDark = when (themeMode) {
        ThemeModeOption.SYSTEM -> isSystemInDarkTheme()
        ThemeModeOption.LIGHT -> false
        ThemeModeOption.DARK -> true
    }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessage()
    }

    if (currentTab != AppDestination.OVERVIEW) {
        BackHandler { currentTab = AppDestination.OVERVIEW }
    }

    ClearLedgerTheme(darkTheme = useDark) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                floatingActionButton = {
                    if (snapshot != null && (currentTab == AppDestination.OVERVIEW || currentTab == AppDestination.ACTIVITY)) {
                        FloatingActionButton(
                            onClick = { txSheetConfig = EntryType.EXPENSE to null },
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.testTag("fab_add_entry"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add entry")
                        }
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar {
                            AppDestination.entries.forEach { dest ->
                                val selected = currentTab == dest
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = dest },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag(dest.testTag),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        NavigationRail {
                            Spacer(modifier = Modifier.height(12.dp))
                            AppDestination.entries.forEach { dest ->
                                val selected = currentTab == dest
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = dest },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag(dest.testTag),
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (val state = uiState) {
                            is UiState.Loading -> {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(34.dp))
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Loading your ledger...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            is UiState.Error -> {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = "Unable to sync ledger",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    TextButton(
                                        onClick = { signOutUser(credentialManager, scope) },
                                    ) { Text("Sign Out & Retry") }
                                }
                            }
                            is UiState.Success -> {
                                val data: LedgerSnapshot = state.data
                                val currency = data.profile?.currencyCode ?: "USD"
                                val hidden = data.profile?.hideBalances ?: false
                                when (currentTab) {
                                    AppDestination.OVERVIEW -> OverviewScreen(
                                        snapshot = data,
                                        userName = data.profile?.displayName ?: viewModel.userDisplayName,
                                        currencyCode = currency,
                                        hideBalances = hidden,
                                        onToggleHideBalances = { viewModel.toggleHideBalances(hidden) },
                                        onOpenAddEntry = { type, srcId -> txSheetConfig = type to srcId },
                                        onOpenNewGoal = { showCreateGoalSheet = true },
                                        onOpenAddBill = { showCreateBillSheet = true },
                                        onOpenActivityTab = { currentTab = AppDestination.ACTIVITY },
                                        onOpenWalletsTab = { currentTab = AppDestination.WALLETS },
                                        onTransactionClick = { inspectingTx = it },
                                    )
                                    AppDestination.ACTIVITY -> ActivityScreen(
                                        snapshot = data,
                                        currencyCode = currency,
                                        hideBalances = hidden,
                                        onAddEntry = { txSheetConfig = EntryType.EXPENSE to null },
                                        onTransactionClick = { inspectingTx = it },
                                    )
                                    AppDestination.WALLETS -> WalletsScreen(
                                        snapshot = data,
                                        currencyCode = currency,
                                        hideBalances = hidden,
                                        onCreateAccount = { showCreateAccountSheet = true },
                                        onMoveFunds = { txSheetConfig = EntryType.TRANSFER to null },
                                        onTogglePaused = { viewModel.toggleAccountPaused(it) },
                                        onDeleteAccount = { viewModel.deleteAccount(it) },
                                        onAddBudget = {
                                            editingBudget = null
                                            showBudgetSheet = true
                                        },
                                        onEditBudget = {
                                            editingBudget = it
                                            showBudgetSheet = true
                                        },
                                        onDeleteBudget = { viewModel.deleteBudget(it) },
                                    )
                                    AppDestination.PLAN -> PlanScreen(
                                        snapshot = data,
                                        currencyCode = currency,
                                        hideBalances = hidden,
                                        onCreateGoal = { showCreateGoalSheet = true },
                                        onContributeGoal = { contributingGoal = it },
                                        onDeleteGoal = { viewModel.deleteGoal(it) },
                                        onCreateBill = { showCreateBillSheet = true },
                                        onToggleBillPaid = { bill, paid ->
                                            val defaultAcct = data.accounts.firstOrNull { !it.paused }
                                            viewModel.toggleBillPaid(bill, paid, defaultAcct)
                                        },
                                        onDeleteBill = { viewModel.deleteBill(it) },
                                    )
                                    AppDestination.PROFILE -> ProfileScreen(
                                        displayName = data.profile?.displayName ?: viewModel.userDisplayName,
                                        email = viewModel.userEmail,
                                        profile = data.profile,
                                        onUpdateCurrency = { viewModel.updateCurrency(it) },
                                        onUpdateTheme = { viewModel.updateThemeMode(it) },
                                        onToggleHideBalances = { viewModel.toggleHideBalances(hidden) },
                                        onRestoreSampleData = { viewModel.restoreSampleData() },
                                        onClearAllData = { viewModel.clearAllData() },
                                        onSignOut = { signOutUser(credentialManager, scope) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Modal Sheets
            val currentSnapshot = snapshot
            val activeTxSheet = txSheetConfig
            if (activeTxSheet != null && currentSnapshot != null) {
                AddTransactionSheet(
                    accounts = currentSnapshot.accounts,
                    initialType = activeTxSheet.first,
                    initialSourceId = activeTxSheet.second,
                    onDismiss = { txSheetConfig = null },
                    onSubmit = { src, dst, title, cat, type, amountCents, note ->
                        viewModel.recordTransaction(src, dst, title, cat, type, amountCents, note)
                    },
                )
            }

            if (showCreateAccountSheet) {
                CreateAccountSheet(
                    onDismiss = { showCreateAccountSheet = false },
                    onSubmit = { name, kind, bal, lim, hex ->
                        viewModel.createAccount(name, kind, bal, lim, hex)
                    },
                )
            }

            if (showBudgetSheet) {
                val b = editingBudget
                BudgetSheet(
                    initialCategory = b?.let { LedgerCategory.fromCode(it.category) } ?: LedgerCategory.FOOD,
                    initialLimitCents = b?.limitCents,
                    existingBudgetId = b?.id,
                    onDismiss = {
                        showBudgetSheet = false
                        editingBudget = null
                    },
                    onSubmit = { cat, lim, existingId ->
                        viewModel.upsertBudget(cat, lim, existingId)
                    },
                )
            }

            if (showCreateGoalSheet) {
                CreateGoalSheet(
                    onDismiss = { showCreateGoalSheet = false },
                    onSubmit = { name, target, saved, dateLabel, icon ->
                        viewModel.createGoal(name, target, saved, dateLabel, icon)
                    },
                )
            }

            val goalToFund = contributingGoal
            if (goalToFund != null) {
                ContributeGoalSheet(
                    goal = goalToFund,
                    onDismiss = { contributingGoal = null },
                    onContribute = { delta -> viewModel.contributeToGoal(goalToFund, delta) },
                )
            }

            if (showCreateBillSheet) {
                CreateBillSheet(
                    onDismiss = { showCreateBillSheet = false },
                    onSubmit = { name, amount, due, cat, note ->
                        viewModel.createBill(name, amount, due, cat, note)
                    },
                )
            }

            val detailTx = inspectingTx
            if (detailTx != null && currentSnapshot != null) {
                val currency = currentSnapshot.profile?.currencyCode ?: "USD"
                val hidden = currentSnapshot.profile?.hideBalances ?: false
                AlertDialog(
                    onDismissRequest = { inspectingTx = null },
                    title = { Text(detailTx.title) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = formatMoney(detailTx.amountCents, currency, hidden),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text("Type: ${EntryType.fromCode(detailTx.txType).label}")
                            Text("Category: ${LedgerCategory.fromCode(detailTx.category).label}")
                            Text(
                                if (!detailTx.toAccountName.isNullOrBlank()) {
                                    "Move: ${detailTx.accountName} → ${detailTx.toAccountName}"
                                } else {
                                    "Account: ${detailTx.accountName}"
                                }
                            )
                            Text("Date: ${formatShortTime(detailTx.entryDateEpochMs)}")
                            if (detailTx.note.isNotBlank()) {
                                Text("Note: ${detailTx.note}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                viewModel.deleteTransaction(detailTx, currentSnapshot.accounts)
                                inspectingTx = null
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Delete")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { inspectingTx = null }) { Text("Close") }
                    },
                )
            }
        }
    }
}
