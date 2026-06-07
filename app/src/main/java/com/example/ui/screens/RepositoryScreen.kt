package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.Repository
import com.example.ui.theme.ElectricBlueAccent
import com.example.ui.theme.WarmOrangeAccent
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun RepositoryScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val repositories by viewModel.repositories.collectAsState()
    val isAnalyzerOpen by viewModel.isAnalyzerOpen.collectAsState()
    val analyzerStep by viewModel.analyzerStep.collectAsState()
    val analyzerStatusText by viewModel.analyzerStatusText.collectAsState()
    val generatedConnectorJson by viewModel.generatedConnectorJson.collectAsState()
    val scanIntervalMap by viewModel.scanIntervalMap.collectAsState()
    val repairingRepoId by viewModel.repairingRepoId.collectAsState()

    var websiteUrlInput by remember { mutableStateOf("") }
    var selectedRepoForConfig by remember { mutableStateOf<Repository?>(null) }
    var isDeleteDialogConfirmOpen by remember { mutableStateOf<Repository?>(null) }

    // Delete options checkboxes
    var deleteMetadata by remember { mutableStateOf(true) }
    var deleteCache by remember { mutableStateOf(true) }
    var deleteDownloads by remember { mutableStateOf(true) }

    val coroutineScope = rememberCoroutineScope()

    var isImportDialogOpen by remember { mutableStateOf(false) }
    var importFormatChoice by remember { mutableStateOf("Mihon") }
    var importInputText by remember { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .testTag("repository_screen_column")
        ) {
            // Screen Header
            item {
                Column(modifier = Modifier.padding(top = 24.dp, bottom = 12.dp)) {
                    Text(
                        text = "Smart Source Creator",
                        style = MaterialTheme.typography.headlineMedium,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Connect websites. Extract CSS selectors automatically. Unified content cross-repository scraping centers.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        lineHeight = 20.sp
                    )
                }
            }

            // 1. Large "+ Add Source" Premium Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                        .testTag("add_source_hero_card")
                        .clickable { viewModel.openAnalyzer() },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                    ),
                    border = borderStrokeForProfessionalHighlight(MaterialTheme.colorScheme.primary)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add Source button label",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Add Source",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Paste any website URL. Smart Engine analyzes layout & compiles crawlers on-the-fly.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                                lineHeight = 16.sp
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.ArrowForwardIos,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // 2. Import External Source Card (Mihon / LNReader Support)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .testTag("import_external_source_card")
                        .clickable { isImportDialogOpen = true },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f)
                    ),
                    border = borderStrokeForProfessionalHighlight(MaterialTheme.colorScheme.secondary)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondary,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.SystemUpdateAlt,
                                    contentDescription = "Import External Source button label",
                                    tint = MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Import Compat Source",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Register Mihon JSON Extensions or LNReader schema structures instantly.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f),
                                lineHeight = 16.sp
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.ArrowForwardIos,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Section: Configured Scraping Registries
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = ElectricBlueAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Configured Connectors (${repositories.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = "Auto Scan: On",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (repositories.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                        ),
                        border = borderStrokeForProfessionalHighlight(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "Zero Connected Web Sources",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Click '+ Add Source' above to connect an external web novel/manga repository instantly.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(repositories, key = { it.id }) { repo ->
                    val interval = scanIntervalMap[repo.id] ?: "Daily"
                    val isScanning = repairingRepoId == repo.id

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .testTag("repo_item_${repo.id}")
                            .clickable { selectedRepoForConfig = repo },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (!repo.isHealthy) MaterialTheme.colorScheme.error.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            // Top headers row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Circular Logo representor
                                    Surface(
                                        color = if (!repo.isHealthy) {
                                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
                                        } else {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = when (repo.type) {
                                                    "Novel" -> Icons.Default.MenuBook
                                                    "Manga" -> Icons.Default.AutoStories
                                                    else -> Icons.Default.Extension
                                                },
                                                contentDescription = null,
                                                tint = if (!repo.isHealthy) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = repo.name,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = "v${repo.version}",
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = repo.baseUrl,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Interactive Quick-configs Settings symbol
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = { selectedRepoForConfig = repo },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Settings,
                                            contentDescription = "Source Settings icon",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Badges Flow Row
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // 1. Type
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = repo.type.uppercase(),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }

                                // 2. Titles Indexed Count
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "${repo.titlesIndexed} TITLES CRAWLED",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }

                                // 3. Last scan time
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "LAST CRAWL: ${repo.lastUpdated.uppercase()}",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }

                                // 4. Auto intervals setting
                                Surface(
                                    color = MaterialTheme.colorScheme.neutralContainerAlternative(),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "${interval.uppercase()}",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Continuous Audit scraper health notification alert banner
                            if (!repo.isHealthy) {
                                Card(
                                    shape = RoundedCornerShape(8.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.25f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Warning,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = "Source Needs Repair",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onErrorContainer
                                                )
                                                Text(
                                                    text = "Website structure changed! Scrapers blocked.",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                                                )
                                            }
                                        }

                                        if (isScanning) {
                                            CircularProgressIndicator(
                                                color = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Button(
                                                onClick = { viewModel.repairRepositorySelector(repo.id) },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.error
                                                ),
                                                shape = RoundedCornerShape(4.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                modifier = Modifier.height(26.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Build,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onError,
                                                        modifier = Modifier.size(10.dp)
                                                    )
                                                    Text(
                                                        text = "AI Repair",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onError
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                // Healthy status line
                                Row(
                                    modifier = Modifier.padding(start = 2.dp, top = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF2E7D32),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Healthy. Schema verified & fully synced.",
                                        fontSize = 11.sp,
                                        color = Color(0xFF2E7D32),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(48.dp))
            }
        }

        // --- BOTTOM SHEET DIALOGS & OVERLAYS ---

        if (isImportDialogOpen) {
            AlertDialog(
                onDismissRequest = { isImportDialogOpen = false },
                modifier = Modifier.testTag("import_source_dialog"),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SystemUpdateAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "Import Compat Extension",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Import Mihon extension repositories or LNReader JSON definitions. You can paste a direct raw Schema JSON payload or enter a source extension URL.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Format selector
                        Text("TARGET COMPATIBILITY SCHEMA", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf("Mihon", "LNReader", "CustomWeb").forEach { fmt ->
                                val isSelected = importFormatChoice == fmt
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant)
                                        .border(
                                            1.dp,
                                            if (isSelected) Color.Transparent else MaterialTheme.colorScheme.outline,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { importFormatChoice = fmt }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = fmt,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Payload textbox
                        OutlinedTextField(
                            value = importInputText,
                            onValueChange = { importInputText = it },
                            placeholder = {
                                Text(
                                    text = if (importFormatChoice == "Mihon") {
                                        "Paste extension JSON or source URL..."
                                    } else {
                                        "Paste selectors JSON or LNReader URL..."
                                    },
                                    fontSize = 12.sp
                                )
                            },
                            label = { Text("Schema JSON / Repository URL") },
                            modifier = Modifier.fillMaxWidth().height(140.dp)
                        )

                        // Helper examples
                        Text("Tested Compat Examples:", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        val mEx = """{"id":"mihon-mangadex", "name":"MangaDex Extension", "baseUrl":"https://mangadex.org"}"""
                        val lEx = """{"id":"ln-readlightnovel", "name":"ReadLightNovel Ext", "selectors":{"novelCover":".cover", "novelName":"h1", "chapters":"li.chap"}}"""

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.clickable {
                                importInputText = if (importFormatChoice == "Mihon") mEx else lEx
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = "Use Dynamic Template Example",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        // Response indicator logs
                        val statusText by viewModel.analyzerStatusText.collectAsState()
                        if (statusText.isNotEmpty()) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = statusText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.importExternalRepository(importFormatChoice, importInputText)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Text("Import & Index")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            isImportDialogOpen = false
                            importInputText = ""
                        }
                    ) {
                        Text("Close")
                    }
                }
            )
        }

        // 1. ADD SOURCE / ANALYSIS ENGINE MODAL OVERLAY
        if (isAnalyzerOpen) {
            AlertDialog(
                onDismissRequest = {
                    if (analyzerStep == 0 || analyzerStep == 7) {
                        viewModel.closeAnalyzer()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(),
                shape = RoundedCornerShape(16.dp),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Add New Smart Source",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (analyzerStep == 0) {
                            Text(
                                text = "Paste any Web Novel or Manga URL. The system will handshake, review elements, find CSS schema matching rules, and deploy a custom native pipeline connector overlay.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedTextField(
                                value = websiteUrlInput,
                                onValueChange = { websiteUrlInput = it },
                                placeholder = { Text("https://example.com") },
                                label = { Text("Website Root URL") },
                                leadingIcon = { Icon(Icons.Default.Link, contentDescription = null) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("analyzer_url_input"),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp)
                            )

                            // Supported examples helper list
                            Text(
                                text = "Click to paste tested platforms library:",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            listOf("readnovelfull.com", "novelcool.com", "manhuaus.com").forEach { item ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { websiteUrlInput = "https://$item" }
                                        .border(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                            RoundedCornerShape(6.dp)
                                        )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowForward,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "https://$item",
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        } else {
                            // Smart analysis step loading progress checklist visualizer
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Analyzing Site Structure...",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                LinearProgressIndicator(
                                    progress = when (analyzerStep) {
                                        7 -> 1.0f
                                        else -> (analyzerStep.toFloat() / 7f)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(4.dp))
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                // Status text log trace
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = Color.Black
                                    ),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "$ $analyzerStatusText",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        color = Color(0xFF00FF00),
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                // Steps visualizer checkmarks list
                                val steps = listOf(
                                    "Validate website URL format" to 1,
                                    "Fetch server root index payload" to 2,
                                    "Detect taxonomy (Novel/Manga)" to 3,
                                    "Auto extract design selectors" to 4,
                                    "Compile JSON schema connector" to 5,
                                    "Schedule background database index" to 6,
                                    "Register & mount visual home card" to 7
                                )

                                steps.forEach { (title, step) ->
                                    val checked = analyzerStep > step || analyzerStep == 7
                                    val current = analyzerStep == step

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (checked) Icons.Default.CheckCircle else if (current) Icons.Default.HourglassEmpty else Icons.Default.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = if (checked) Color(0xFF2E7D32) else if (current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = title,
                                            fontSize = 11.sp,
                                            fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                                            color = if (checked) Color(0xFF2E7D32) else if (current) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                if (analyzerStep >= 5 && generatedConnectorJson.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Generated Connector Script Schema:",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier.fillMaxWidth().heightIn(max = 120.dp)
                                    ) {
                                        Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                                            Text(
                                                text = generatedConnectorJson,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 9.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    if (analyzerStep == 0) {
                        Button(
                            onClick = {
                                if (websiteUrlInput.isNotEmpty()) {
                                    viewModel.analyzeAndCreateSource(websiteUrlInput)
                                }
                            },
                            modifier = Modifier.testTag("submit_analyze_url_button")
                        ) {
                            Text("Analyze Website")
                        }
                    } else if (analyzerStep == 7) {
                        Button(
                            onClick = {
                                viewModel.closeAnalyzer()
                                websiteUrlInput = ""
                            },
                            modifier = Modifier.testTag("complete_analyzer_button")
                        ) {
                            Text("Join Library Grid")
                        }
                    }
                },
                dismissButton = {
                    if (analyzerStep == 0 || analyzerStep == 7) {
                        TextButton(
                            onClick = {
                                viewModel.closeAnalyzer()
                                websiteUrlInput = ""
                            }
                        ) {
                            Text("Cancel")
                        }
                    }
                }
            )
        }

        // 2. DETAILED OPTIONS BOTTOM DRAWER/CONFIG DIALOG
        selectedRepoForConfig?.let { repo ->
            var expandedScanInterval by remember { mutableStateOf(false) }
            val currentInterval = scanIntervalMap[repo.id] ?: "Daily"
            val isHealthy = repo.isHealthy
            val isRepairingState = repairingRepoId == repo.id

            AlertDialog(
                onDismissRequest = { selectedRepoForConfig = null },
                shape = RoundedCornerShape(16.dp),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${repo.name} Connector Settings",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Source Info Block
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Domain URL:", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(repo.baseUrl, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                }
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Cover element tag:", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(repo.coverSelector.ifEmpty { "N/A" }, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                }
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Title heading tag:", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(repo.titleSelector.ifEmpty { "N/A" }, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                }
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("Chapter anchor tag:", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(repo.chapterSelector.ifEmpty { "N/A" }, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }

                        // Config 1: Auto Scan Interval Dropdown
                        Column {
                            Text(
                                "Crawler Audit Frequency",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box {
                                OutlinedButton(
                                    onClick = { expandedScanInterval = true },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Syncs Periodically: $currentInterval", fontSize = 12.sp)
                                        Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                                    }
                                }

                                DropdownMenu(
                                    expanded = expandedScanInterval,
                                    onDismissRequest = { expandedScanInterval = false }
                                ) {
                                    listOf("30 minutes", "1 hour", "Daily").forEach { option ->
                                        DropdownMenuItem(
                                            text = { Text(option) },
                                            onClick = {
                                                viewModel.setScanIntervalForRepo(repo.id, option)
                                                expandedScanInterval = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Config 2: Manual Crawl trigger
                        Button(
                            onClick = {
                                viewModel.triggerRepositoryScan(repo.id)
                            },
                            enabled = !isRepairingState,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isRepairingState) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Text("Crawl & Scan Now", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Divider()

                        // Config 3: Break Simulator Trigger to show AI Self-healing powers!
                        if (isHealthy) {
                            OutlinedButton(
                                onClick = {
                                    // Scramble rules to show failure
                                    coroutineScope.launch {
                                        val brokenRepo = repo.copy(
                                            isHealthy = false,
                                            coverSelector = ".junk-scrambled img",
                                            titleSelector = "h9.scrambled-none",
                                            lastUpdated = "Structure Changed (Error)"
                                        )
                                        viewModel.repository.insertRepository(brokenRepo)
                                        selectedRepoForConfig = null
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = colorSchemeForFailureSimulation(),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.BugReport, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Simulate Site Structure Failure", fontSize = 11.sp)
                                }
                            }
                        } else {
                            // If currently unhealthy inside details also, offer repair button!
                            Button(
                                onClick = {
                                    viewModel.repairRepositorySelector(repo.id)
                                    selectedRepoForConfig = null
                                },
                                enabled = !isRepairingState,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (isRepairingState) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                    Text("Trigger AI Selector Self-Repair", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Divider()

                        // Red Delete Button
                        Button(
                            onClick = {
                                isDeleteDialogConfirmOpen = repo
                                selectedRepoForConfig = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.onErrorContainer,
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Delete Source...", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { selectedRepoForConfig = null }) {
                        Text("Save & Close")
                    }
                }
            )
        }

        // 3. SECURE CHECKLIST REGISTRY DELETE DIALOG
        isDeleteDialogConfirmOpen?.let { repo ->
            AlertDialog(
                onDismissRequest = { isDeleteDialogConfirmOpen = null },
                modifier = Modifier.testTag("delete_source_confirm_dialog"),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "Delete ${repo.name}?",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Are you absolutely sure you want to remove the source '${repo.name}'? All synced layouts and queries will be deleted. Check indices you wish to purge:",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // 1. Metadata check
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { deleteMetadata = !deleteMetadata }
                                .padding(vertical = 4.dp)
                        ) {
                            Checkbox(
                                checked = deleteMetadata,
                                onCheckedChange = { deleteMetadata = it },
                                modifier = Modifier.testTag("remove_metadata_checkbox")
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Remove Metadata", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("Deletes index lists, and crawled titles on home grids.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        // 2. Cache check
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { deleteCache = !deleteCache }
                                .padding(vertical = 4.dp)
                        ) {
                            Checkbox(
                                checked = deleteCache,
                                onCheckedChange = { deleteCache = it },
                                modifier = Modifier.testTag("remove_cache_checkbox")
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Remove Cache", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("Deletes scanned webpage DOM models, tags, and local cover paths.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        // 3. Downloads check
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { deleteDownloads = !deleteDownloads }
                                .padding(vertical = 4.dp)
                        ) {
                            Checkbox(
                                checked = deleteDownloads,
                                onCheckedChange = { deleteDownloads = it },
                                modifier = Modifier.testTag("remove_downloads_checkbox")
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Remove Downloads", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("Deletes read coordinates, saved pages, and offline logs.", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteSourceRepository(
                                repoId = repo.id,
                                removeMetadata = deleteMetadata,
                                removeCache = deleteCache,
                                removeDownloads = deleteDownloads
                            )
                            isDeleteDialogConfirmOpen = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.testTag("confirm_delete_button")
                    ) {
                        Text("Delete Source")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { isDeleteDialogConfirmOpen = null }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
private fun borderStrokeForProfessionalHighlight(color: Color): BorderStroke {
    return BorderStroke(
        width = 1.dp,
        color = color.copy(alpha = 0.4f)
    )
}

@Composable
private fun colorSchemeForFailureSimulation(): ButtonColors {
    return ButtonDefaults.outlinedButtonColors(
        contentColor = MaterialTheme.colorScheme.error
    )
}

@Composable
private fun ColorScheme.neutralContainerAlternative(): Color {
    return this.surfaceVariant.copy(alpha = 0.5f)
}
