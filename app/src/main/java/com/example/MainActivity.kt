package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.firebase.InvitationAiService
import com.example.firebase.InvitationRepository
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutFromApp
import com.example.model.InvitationCategory
import com.example.model.TemplateCatalog
import com.example.model.TemplateFolder
import com.example.security.DPVault
import com.example.security.DeveloperProfileConfig
import com.example.ui.components.AiQuickCreateSheet
import com.example.ui.components.DeveloperProfileDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.InvitationWizardScreen
import com.example.ui.screens.PreviewExportScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.RecipientListsScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.UndanganKitaTheme
import com.example.viewmodel.InvitationViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // App Check MUST run before setContent, ViewModels, or Firebase operations
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        val vaultResult = runCatching { DPVault.loadAndVerify(this) }
        val profileConfig = vaultResult.getOrNull()
        val tamperError = vaultResult.exceptionOrNull()

        if (profileConfig == null) {
            val detail = tamperError?.message ?: "Aset terenkripsi tidak valid!"
            DPVault.triggerTamperCrash(this, detail)
            setContent {
                UndanganKitaTheme {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = androidx.compose.ui.Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "⚠️ Peringatan Keamanan 🖕",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = detail,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }
            return
        }

        setContent {
            UndanganKitaTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation(profileConfig = profileConfig)
                }
            }
        }
    }
}

private enum class MainTab(val label: String, val icon: ImageVector) {
    HOME("Beranda", Icons.Rounded.Home),
    TEMPLATES("Template", Icons.Rounded.Palette),
    RECIPIENTS("Penerima", Icons.Rounded.Groups),
    PROJECTS("Undangan", Icons.Rounded.FolderSpecial)
}

private sealed interface ActiveScreen {
    data class Tab(
        val tab: MainTab,
        val onlyFavoriteTemplates: Boolean = false,
        val initialFolder: TemplateFolder? = null,
        val preserveDraftOnTemplateSelect: Boolean = false
    ) : ActiveScreen
    data object Wizard : ActiveScreen
    data object Preview : ActiveScreen
}

@Composable
fun AppNavigation(
    profileConfig: DeveloperProfileConfig,
    auth: FirebaseAuth = Firebase.auth
) {
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    var showStartupDialog by remember { mutableStateOf(true) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedMainShell(
                currentUserId = uid,
                userName = user.displayName ?: "Pengguna",
                onOpenDeveloperDialog = { showStartupDialog = true }
            )
        }
    }

    if (showStartupDialog) {
        DeveloperProfileDialog(
            config = profileConfig,
            onDismiss = { showStartupDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedMainShell(
    currentUserId: String,
    userName: String,
    onOpenDeveloperDialog: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: InvitationViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                InvitationViewModel(
                    repository = InvitationRepository(db),
                    aiService = InvitationAiService(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val invitationsState by viewModel.invitationsState.collectAsStateWithLifecycle()
    val recipientListsState by viewModel.recipientListsState.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIdsState.collectAsStateWithLifecycle()
    val draftProject by viewModel.draftProject.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val aiAssistState by viewModel.aiAssistState.collectAsStateWithLifecycle()
    val aiRecipientState by viewModel.aiRecipientState.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val previewRecipientIndex by viewModel.previewRecipientIndex.collectAsStateWithLifecycle()

    var activeScreen by remember { mutableStateOf<ActiveScreen>(ActiveScreen.Tab(MainTab.HOME)) }
    var aiQuickCreatePrompt by remember { mutableStateOf<String?>(null) }
    var aiQuickCreateFolder by remember { mutableStateOf<TemplateFolder?>(null) }
    var openWizardAiInitially by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    when (val screen = activeScreen) {
        ActiveScreen.Wizard -> {
            InvitationWizardScreen(
                project = draftProject,
                aiState = aiState,
                aiAssistState = aiAssistState,
                initialOpenAiMissingSheet = openWizardAiInitially,
                isSaving = isSaving,
                snackbarHostState = snackbarHostState,
                recipientListsState = recipientListsState,
                onUpdateProject = viewModel::updateDraft,
                onSwitchLanguage = viewModel::switchLanguage,
                onSetPaperSize = viewModel::setPaperSize,
                onApplyTemplate = viewModel::applyTemplate,
                onGenerateAiCopy = viewModel::generateAiInvitationCopy,
                onCompleteMissingWithAi = { instruction, applyTemplate, onDone ->
                    viewModel.completeDraftWithAi(instruction, applyTemplate) {
                        openWizardAiInitially = false
                        onDone()
                    }
                },
                onApplyRecipientList = viewModel::applyRecipientListToDraft,
                onSaveProject = { viewModel.saveCurrentProject() },
                onOpenPreview = {
                    openWizardAiInitially = false
                    activeScreen = ActiveScreen.Preview
                },
                onOpenAllTemplates = {
                    val currentFolder = InvitationCategory.fromId(draftProject.categoryId).folder()
                    activeScreen = ActiveScreen.Tab(
                        tab = MainTab.TEMPLATES,
                        initialFolder = currentFolder,
                        preserveDraftOnTemplateSelect = true
                    )
                },
                onBack = {
                    openWizardAiInitially = false
                    activeScreen = ActiveScreen.Tab(MainTab.HOME)
                }
            )
        }

        ActiveScreen.Preview -> {
            PreviewExportScreen(
                project = draftProject,
                previewRecipientIndex = previewRecipientIndex,
                isSaving = isSaving,
                aiAssistState = aiAssistState,
                snackbarHostState = snackbarHostState,
                onRecipientIndexChange = viewModel::setPreviewRecipientIndex,
                onEditInvitation = { activeScreen = ActiveScreen.Wizard },
                onChangeTemplate = {
                    val currentFolder = InvitationCategory.fromId(draftProject.categoryId).folder()
                    activeScreen = ActiveScreen.Tab(
                        tab = MainTab.TEMPLATES,
                        initialFolder = currentFolder,
                        preserveDraftOnTemplateSelect = true
                    )
                },
                onSaveDesign = { viewModel.saveCurrentProject() },
                onCompleteMissingWithAi = { instruction, applyTemplate, onDone ->
                    viewModel.completeDraftWithAi(instruction, applyTemplate) {
                        onDone()
                    }
                },
                onRecordExport = viewModel::recordExport,
                onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                onBack = { activeScreen = ActiveScreen.Wizard }
            )
        }

        is ActiveScreen.Tab -> {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        CenterAlignedTopAppBar(
                            title = {
                                Text(
                                    text = "UNDANGAN KITA AI",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ChampagneGold
                                )
                            },
                            actions = {
                                IconButton(
                                    onClick = onOpenDeveloperDialog,
                                    modifier = Modifier.testTag("open_qris_dialog_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.QrCode2,
                                        contentDescription = "Profil & Dana Seikhlasnya (QRIS)",
                                        tint = ChampagneGold
                                    )
                                }
                                IconButton(
                                    onClick = { signOutFromApp(credentialManager, scope) },
                                    modifier = Modifier.testTag("sign_out_button")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Logout,
                                        contentDescription = "Keluar ($userName)"
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background
                            )
                        )
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                MainTab.entries.forEach { tab ->
                                    NavigationBarItem(
                                        selected = screen.tab == tab,
                                        onClick = { activeScreen = ActiveScreen.Tab(tab) },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail {
                                MainTab.entries.forEach { tab ->
                                    NavigationRailItem(
                                        selected = screen.tab == tab,
                                        onClick = { activeScreen = ActiveScreen.Tab(tab) },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label) }
                                    )
                                }
                            }
                        }

                        when (screen.tab) {
                            MainTab.HOME -> DashboardScreen(
                                invitationsState = invitationsState,
                                favoriteIds = favoriteIds,
                                onCreateInvitation = { cat, sub, tmpl ->
                                    openWizardAiInitially = false
                                    if (tmpl != null) viewModel.startNewProject(cat, sub, tmpl)
                                    else viewModel.startNewProject(cat, sub)
                                    activeScreen = ActiveScreen.Wizard
                                },
                                onOpenAiQuickCreate = { initialPrompt ->
                                    viewModel.resetAiState()
                                    aiQuickCreateFolder = null
                                    aiQuickCreatePrompt = initialPrompt
                                },
                                onOpenAllCategories = { activeScreen = ActiveScreen.Tab(MainTab.TEMPLATES) },
                                onOpenTemplates = { onlyFav, folder ->
                                    activeScreen = ActiveScreen.Tab(
                                        tab = MainTab.TEMPLATES,
                                        onlyFavoriteTemplates = onlyFav,
                                        initialFolder = folder
                                    )
                                },
                                onOpenRecipients = { activeScreen = ActiveScreen.Tab(MainTab.RECIPIENTS) },
                                onOpenProjects = { activeScreen = ActiveScreen.Tab(MainTab.PROJECTS) },
                                onEditProject = { proj ->
                                    openWizardAiInitially = false
                                    viewModel.openProject(proj)
                                    activeScreen = ActiveScreen.Wizard
                                },
                                onToggleFavorite = viewModel::toggleFavoriteTemplate
                            )

                            MainTab.TEMPLATES -> TemplatesScreen(
                                favoriteIds = favoriteIds,
                                initialOnlyFavorites = screen.onlyFavoriteTemplates,
                                initialFolder = screen.initialFolder,
                                onToggleFavorite = viewModel::toggleFavoriteTemplate,
                                onSelectTemplate = { template ->
                                    openWizardAiInitially = false
                                    if (screen.preserveDraftOnTemplateSelect) {
                                        viewModel.applyTemplate(template)
                                    } else {
                                        val cat = template.recommendedCategories.firstOrNull() ?: InvitationCategory.TAHLIL
                                        viewModel.startNewProject(cat, cat.subCategories.first(), template)
                                    }
                                    activeScreen = ActiveScreen.Wizard
                                },
                                onOpenAiTemplatePicker = { folder ->
                                    viewModel.resetAiState()
                                    aiQuickCreateFolder = folder
                                    aiQuickCreatePrompt = ""
                                }
                            )

                            MainTab.RECIPIENTS -> RecipientListsScreen(
                                listsState = recipientListsState,
                                aiRecipientState = aiRecipientState,
                                onAssistRecipients = viewModel::assistRecipientNames,
                                onSaveList = viewModel::saveRecipientList,
                                onDeleteList = viewModel::deleteRecipientList,
                                onApplyToCurrentInvitation = { list ->
                                    viewModel.applyRecipientListToDraft(list)
                                    activeScreen = ActiveScreen.Preview
                                },
                                onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                            )

                            MainTab.PROJECTS -> ProjectsScreen(
                                invitationsState = invitationsState,
                                onEditProject = { proj ->
                                    openWizardAiInitially = false
                                    viewModel.openProject(proj)
                                    activeScreen = ActiveScreen.Wizard
                                },
                                onPreviewProject = { proj ->
                                    openWizardAiInitially = false
                                    viewModel.openProject(proj)
                                    activeScreen = ActiveScreen.Preview
                                },
                                onDuplicateProject = viewModel::duplicateProject,
                                onDeleteProject = viewModel::deleteProject,
                                onCreateFirst = {
                                    openWizardAiInitially = false
                                    viewModel.startNewProject(InvitationCategory.TAHLIL, "Tahlil 100 Hari")
                                    activeScreen = ActiveScreen.Wizard
                                },
                                onCreateWithAi = {
                                    viewModel.resetAiState()
                                    aiQuickCreateFolder = null
                                    aiQuickCreatePrompt = ""
                                },
                                onEnhanceProjectWithAi = { proj ->
                                    viewModel.resetAiState()
                                    viewModel.openProject(proj)
                                    openWizardAiInitially = true
                                    activeScreen = ActiveScreen.Wizard
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    val pendingPrompt = aiQuickCreatePrompt
    if (pendingPrompt != null) {
        val targetFolder = aiQuickCreateFolder
        AiQuickCreateSheet(
            title = if (targetFolder != null) {
                "AI Pilihkan Desain (${targetFolder.shortLabel})"
            } else {
                "Buat Undangan Otomatis dengan AI"
            },
            initialPrompt = pendingPrompt,
            aiAssistState = aiAssistState,
            onSubmit = { prompt ->
                viewModel.createInvitationFromPrompt(
                    userPrompt = prompt,
                    preferredFolder = targetFolder
                ) {
                    aiQuickCreatePrompt = null
                    aiQuickCreateFolder = null
                    openWizardAiInitially = false
                    activeScreen = ActiveScreen.Wizard
                }
            },
            onDismiss = {
                aiQuickCreatePrompt = null
                aiQuickCreateFolder = null
            }
        )
    }
}
