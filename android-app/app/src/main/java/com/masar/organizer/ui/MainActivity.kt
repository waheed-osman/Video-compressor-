package com.masar.organizer.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.masar.organizer.core.Classifier
import com.masar.organizer.core.DeletionMode
import com.masar.organizer.core.FileCategory
import com.masar.organizer.core.KeepRule
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: OrganizerViewModel = viewModel()
            MasarAndroidApp(vm)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasarAndroidApp(vm: OrganizerViewModel) {
    val lang by vm.language.collectAsState()
    val darkTheme by vm.darkTheme.collectAsState()
    val strings = if (lang == AppLanguage.AR) Translations.ar else Translations.en
    val layoutDir = if (lang == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr

    var selectedTab by remember { mutableIntStateOf(0) }

    MasarTheme(darkTheme = darkTheme) {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = strings.appTitle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        actions = {
                            IconButton(onClick = { vm.toggleLanguage() }) {
                                Icon(Icons.Default.Language, contentDescription = "Language")
                            }
                            IconButton(onClick = { vm.toggleTheme() }) {
                                Icon(
                                    if (darkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    contentDescription = "Theme"
                                )
                            }
                        }
                    )
                },
                bottomBar = {
                    NavigationBar {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = { Icon(Icons.Default.Storage, contentDescription = null) },
                            label = { Text(strings.tabScan, maxLines = 1) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(Icons.Default.Folder, contentDescription = null) },
                            label = { Text(strings.tabCategories, maxLines = 1) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                            label = { Text(strings.tabDuplicates, maxLines = 1) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            icon = { Icon(Icons.Default.Image, contentDescription = null) },
                            label = { Text(strings.tabQuality, maxLines = 1) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 4,
                            onClick = { selectedTab = 4 },
                            icon = { Icon(Icons.Default.CheckCircle, contentDescription = null) },
                            label = { Text(strings.tabQueue, maxLines = 1) }
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    when (selectedTab) {
                        0 -> ScanScreen(vm, strings)
                        1 -> CategoriesScreen(vm, strings)
                        2 -> DuplicatesScreen(vm, strings)
                        3 -> QualityScreen(vm, strings)
                        4 -> ApprovalScreen(vm, strings)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScanScreen(vm: OrganizerViewModel, s: AppStrings) {
    val context = LocalContext.current
    val folders by vm.selectedFolders.collectAsState()
    val activeFolders by vm.activeFolders.collectAsState()
    val exclusions by vm.exclusions.collectAsState()
    val destRoot by vm.destinationRoot.collectAsState()
    val scanState by vm.scanState.collectAsState()
    val progress by vm.scanProgress.collectAsState()

    var newExclusion by remember { mutableStateOf("") }
    fun checkStorageAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    var hasAllFilesAccess by remember { mutableStateOf(checkStorageAccess()) }
    val lifecycleOwner = context as? LifecycleOwner
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasAllFilesAccess = checkStorageAccess()
            }
        }
        lifecycleOwner?.lifecycle?.addObserver(observer)
        onDispose { lifecycleOwner?.lifecycle?.removeObserver(observer) }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasAllFilesAccess = grants.values.all { it }
    }

    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            val docSegment = uri.lastPathSegment ?: return@rememberLauncherForActivityResult
            val parts = docSegment.split(":")
            if (parts.size == 2 && parts[0] == "primary") {
                val resolved = File(Environment.getExternalStorageDirectory(), parts[1]).path
                vm.addCustomFolder(resolved)
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (hasAllFilesAccess) s.permissionGranted else s.grantPermissionTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (!hasAllFilesAccess) {
                        Text(
                            text = s.grantPermissionDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                val appIntent = Intent(
                                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                                runCatching { context.startActivity(appIntent) }
                                    .onFailure {
                                        val fallback = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                                        runCatching { context.startActivity(fallback) }
                                    }
                            } else {
                                permLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.READ_EXTERNAL_STORAGE,
                                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                                    )
                                )
                            }
                        }) {
                            Text(s.grantPermissionBtn)
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.storageRoots, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = { folderPicker.launch(null) }) {
                    Text("+ ${s.addBtn}")
                }
            }
        }

        items(folders) { folder ->
            val checked = activeFolders.contains(folder)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                    .clickable { vm.toggleFolderSelection(folder) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = checked, onCheckedChange = { vm.toggleFolderSelection(folder) })
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = folder,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = destRoot,
                onValueChange = { vm.setDestinationRoot(it) },
                label = { Text(s.destinationLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Text(s.exclusionsTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newExclusion,
                    onValueChange = { newExclusion = it },
                    placeholder = { Text(s.addExclusionHint) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = {
                    vm.addExclusion(newExclusion)
                    newExclusion = ""
                }) {
                    Text(s.addBtn)
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                items(exclusions) { excl ->
                    FilterChip(
                        selected = true,
                        onClick = { vm.removeExclusion(excl) },
                        label = { Text(excl, maxLines = 1) },
                        trailingIcon = { Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(14.dp)) }
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { vm.startScan() },
                            enabled = scanState != ScanState.SCANNING && scanState != ScanState.PAUSED
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(s.startScan)
                        }
                        if (scanState == ScanState.SCANNING) {
                            OutlinedButton(onClick = { vm.pauseScan() }) {
                                Icon(Icons.Default.Pause, contentDescription = null)
                                Text(s.pauseScan)
                            }
                        } else if (scanState == ScanState.PAUSED) {
                            OutlinedButton(onClick = { vm.resumeScan() }) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Text(s.resumeScan)
                            }
                        }
                        if (scanState == ScanState.SCANNING || scanState == ScanState.PAUSED) {
                            OutlinedButton(onClick = { vm.cancelScan() }) {
                                Text(s.cancelScan)
                            }
                        }
                    }

                    if (scanState == ScanState.SCANNING) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    Text(
                        text = "${s.scannedLabel}: ${progress.scannedFiles} (${Classifier.formatBytes(progress.totalBytes)}) · " +
                            "${s.skippedLabel}: ${progress.excludedSkipped} · " +
                            "${s.elapsedLabel}: ${progress.elapsedMs / 1000}s",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace
                    )
                    if (progress.currentPath.isNotEmpty()) {
                        Text(
                            text = progress.currentPath,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoriesScreen(vm: OrganizerViewModel, s: AppStrings) {
    val files by vm.files.collectAsState()
    var filterCat by remember { mutableStateOf<FileCategory?>(null) }
    val filtered = remember(files, filterCat) {
        if (filterCat == null) files else files.filter { it.category == filterCat }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = filterCat == null,
                    onClick = { filterCat = null },
                    label = { Text("${files.size}") }
                )
            }
            items(FileCategory.entries) { cat ->
                val count = files.count { it.category == cat }
                FilterChip(
                    selected = filterCat == cat,
                    onClick = { filterCat = cat },
                    label = { Text("${s.categoryNames[cat]} ($count)") }
                )
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.id }) { file ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = file.name,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = Classifier.formatBytes(file.sizeBytes),
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Text(
                            text = "${s.categoryNames[file.category]} · ${file.path}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DuplicatesScreen(vm: OrganizerViewModel, s: AppStrings) {
    val groups by vm.duplicates.collectAsState()
    val keepRule by vm.keepRule.collectAsState()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(KeepRule.entries) { rule ->
                FilterChip(
                    selected = keepRule == rule,
                    onClick = { vm.setKeepRule(rule) },
                    label = { Text(rule.name) }
                )
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(groups, key = { it.sha256 }) { grp ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "SHA-256: ${grp.sha256.take(14)}... · ${Classifier.formatBytes(grp.sizeBytes)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${s.masterCopy}: ${grp.keptFile.path}",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        HorizontalDivider()
                        grp.candidates.forEach { cand ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${s.duplicateCandidate}: ${cand.path}",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                TextButton(onClick = { vm.overrideDuplicateMaster(grp.sha256, cand.id) }) {
                                    Text(s.keepThisCopy)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QualityScreen(vm: OrganizerViewModel, s: AppStrings) {
    val reports by vm.qualityReports.collectAsState()
    var flaggedOnly by remember { mutableStateOf(true) }
    val visible = remember(reports, flaggedOnly) {
        if (flaggedOnly) reports.filter { it.isFlagged } else reports
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = flaggedOnly,
                onClick = { flaggedOnly = true },
                label = { Text("${s.flaggedOnly} (${reports.count { it.isFlagged }})") }
            )
            FilterChip(
                selected = !flaggedOnly,
                onClick = { flaggedOnly = false },
                label = { Text("${s.allImages} (${reports.size})") }
            )
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(visible, key = { it.file.id }) { rep ->
                val bmp = remember(rep.file.path) {
                    runCatching {
                        val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                        BitmapFactory.decodeFile(rep.file.path, opts)
                    }.getOrNull()
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                ) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = rep.file.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(rep.file.name, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "${rep.width}x${rep.height} · ${s.sharpnessLabel}: ${rep.sharpnessScore} · ${Classifier.formatBytes(rep.file.sizeBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace
                            )
                            if (rep.reasons.isNotEmpty()) {
                                Text(
                                    text = rep.reasons.joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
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
private fun ApprovalScreen(vm: OrganizerViewModel, s: AppStrings) {
    val actions by vm.actions.collectAsState()
    val logs by vm.logs.collectAsState()
    val dryRun by vm.dryRun.collectAsState()
    val deletionMode by vm.deletionMode.collectAsState()

    var permanentConsent by remember { mutableStateOf(false) }
    var showConfirmModal by remember { mutableStateOf(false) }
    val approvedCount = actions.count { it.approved && !it.rejected }
    val approvedBytes = actions.filter { it.approved && !it.rejected }.sumOf { it.sizeBytes }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.zeroUnapprovedNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(s.dryRunLabel, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(checked = dryRun, onCheckedChange = { vm.setDryRun(it) })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = permanentConsent,
                            onCheckedChange = { checked ->
                                permanentConsent = checked
                                vm.setDeletionMode(if (checked) DeletionMode.PERMANENT else DeletionMode.TRASH_BIN)
                            }
                        )
                        Text(
                            text = if (deletionMode == DeletionMode.TRASH_BIN) s.trashDefaultLabel else s.permanentWarning,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { vm.setAllApproved(true) }) { Text(s.approveAll) }
                        OutlinedButton(onClick = { vm.setAllApproved(false) }) { Text(s.clearApprovals) }
                        Button(
                            onClick = { showConfirmModal = true },
                            enabled = approvedCount > 0
                        ) {
                            Text("${if (dryRun) s.simulateDryRun else s.executeApproved} ($approvedCount)")
                        }
                    }
                }
            }
        }

        if (actions.isEmpty()) {
            item {
                Text(s.emptyQueue, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(actions, key = { it.id }) { act ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                        .clickable { vm.toggleActionApproval(act.id) }
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = act.approved, onCheckedChange = { vm.toggleActionApproval(act.id) })
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${s.actionNames[act.actionType]} · ${Classifier.formatBytes(act.sizeBytes)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(act.sourcePath, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = act.targetPath ?: s.trashDefaultLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (logs.isNotEmpty()) {
            item {
                Text(s.logTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            items(logs, key = { it.id }) { entry ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${s.actionNames[entry.actionType]} · ${entry.status}", style = MaterialTheme.typography.labelMedium)
                            Text(entry.sourcePath, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (entry.reversible && !entry.rolledBack && !entry.dryRun) {
                            TextButton(onClick = { vm.rollbackLog(entry) }) {
                                Text(s.undoBtn)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showConfirmModal) {
        AlertDialog(
            onDismissRequest = { showConfirmModal = false },
            icon = { Icon(Icons.Default.Warning, contentDescription = null) },
            title = { Text(s.confirmTitle) },
            text = {
                Text(
                    "${if (dryRun) s.dryRunLabel else s.executeApproved}\n" +
                        "$approvedCount files · ${Classifier.formatBytes(approvedBytes)}"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmModal = false
                        vm.executeApproved()
                    },
                    colors = ButtonDefaults.buttonColors()
                ) {
                    Text(s.confirmBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmModal = false }) {
                    Text(s.cancelBtn)
                }
            }
        )
    }
}
