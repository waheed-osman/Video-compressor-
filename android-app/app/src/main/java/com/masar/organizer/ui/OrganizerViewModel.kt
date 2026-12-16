package com.masar.organizer.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.masar.organizer.core.ActionExecutor
import com.masar.organizer.core.AppLockManager
import com.masar.organizer.core.Deduplicator
import com.masar.organizer.core.DefaultAndroidExclusions
import com.masar.organizer.core.DeletionMode
import com.masar.organizer.core.DuplicateGroup
import com.masar.organizer.core.ExecutionLogEntry
import com.masar.organizer.core.FileCategory
import com.masar.organizer.core.FileRecord
import com.masar.organizer.core.FileScanner
import com.masar.organizer.core.FolderStructure
import com.masar.organizer.core.ImageQualityAnalyzer
import com.masar.organizer.core.ImageQualityReport
import com.masar.organizer.core.KeepRule
import com.masar.organizer.core.MediaStoreScanner
import com.masar.organizer.core.PlannedAction
import com.masar.organizer.core.ScanProgress
import com.masar.organizer.core.VideoCompressionPreset
import com.masar.organizer.core.VideoCompressor
import com.masar.organizer.core.VideoQueueItem
import com.masar.organizer.core.VideoQueueStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

enum class ScanState { IDLE, SCANNING, PAUSED, COMPLETED, CANCELLED }

class OrganizerViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    @Suppress("DEPRECATION")
    private val externalRoot: File = Environment.getExternalStorageDirectory()
    private val trashFolder: File = File(externalRoot, ".MasarTrash")
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _language = MutableStateFlow(AppLanguage.AR)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _darkTheme = MutableStateFlow(true)
    val darkTheme: StateFlow<Boolean> = _darkTheme.asStateFlow()

    private val _selectedFolders = MutableStateFlow(
        listOf(
            File(externalRoot, "Download").path,
            File(externalRoot, "DCIM").path,
            File(externalRoot, "Pictures").path,
            File(externalRoot, "Documents").path,
            File(externalRoot, "Movies").path,
            File(externalRoot, "Music").path
        )
    )
    val selectedFolders: StateFlow<List<String>> = _selectedFolders.asStateFlow()

    private val _activeFolders = MutableStateFlow<Set<String>>(_selectedFolders.value.toSet())
    val activeFolders: StateFlow<Set<String>> = _activeFolders.asStateFlow()

    private val _exclusions = MutableStateFlow(DefaultAndroidExclusions.items)
    val exclusions: StateFlow<List<String>> = _exclusions.asStateFlow()

    private val _destinationRoot = MutableStateFlow(File(externalRoot, "MasarOrganized").path)
    val destinationRoot: StateFlow<String> = _destinationRoot.asStateFlow()

    private val _folderStructure = MutableStateFlow(FolderStructure.BY_CATEGORY)
    val folderStructure: StateFlow<FolderStructure> = _folderStructure.asStateFlow()

    private val _keepRule = MutableStateFlow(KeepRule.OLDEST)
    val keepRule: StateFlow<KeepRule> = _keepRule.asStateFlow()

    private val _dryRun = MutableStateFlow(true)
    val dryRun: StateFlow<Boolean> = _dryRun.asStateFlow()

    private val _deletionMode = MutableStateFlow(DeletionMode.TRASH_BIN)
    val deletionMode: StateFlow<DeletionMode> = _deletionMode.asStateFlow()

    private val _scanState = MutableStateFlow(ScanState.IDLE)
    val scanState: StateFlow<ScanState> = _scanState.asStateFlow()

    private val _scanProgress = MutableStateFlow(ScanProgress())
    val scanProgress: StateFlow<ScanProgress> = _scanProgress.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _files = MutableStateFlow<List<FileRecord>>(emptyList())
    val files: StateFlow<List<FileRecord>> = _files.asStateFlow()

    private val _duplicates = MutableStateFlow<List<DuplicateGroup>>(emptyList())
    val duplicates: StateFlow<List<DuplicateGroup>> = _duplicates.asStateFlow()

    private val _qualityReports = MutableStateFlow<List<ImageQualityReport>>(emptyList())
    val qualityReports: StateFlow<List<ImageQualityReport>> = _qualityReports.asStateFlow()

    private val _actions = MutableStateFlow<List<PlannedAction>>(emptyList())
    val actions: StateFlow<List<PlannedAction>> = _actions.asStateFlow()

    private val _logs = MutableStateFlow<List<ExecutionLogEntry>>(emptyList())
    val logs: StateFlow<List<ExecutionLogEntry>> = _logs.asStateFlow()

    // Batch Video Compression state (multi-video + full folder + thumbnails + original audio)
    private val _videoQueue = MutableStateFlow<List<VideoQueueItem>>(emptyList())
    val videoQueue: StateFlow<List<VideoQueueItem>> = _videoQueue.asStateFlow()

    private val _videoThumbnails = MutableStateFlow<Map<String, Bitmap>>(emptyMap())
    val videoThumbnails: StateFlow<Map<String, Bitmap>> = _videoThumbnails.asStateFlow()

    private val _compressionPreset = MutableStateFlow(VideoCompressionPreset.BALANCED_720P)
    val compressionPreset: StateFlow<VideoCompressionPreset> = _compressionPreset.asStateFlow()

    // Default ON: Always preserve original video audio unless explicitly disabled
    private val _keepOriginalAudio = MutableStateFlow(true)
    val keepOriginalAudio: StateFlow<Boolean> = _keepOriginalAudio.asStateFlow()

    // Default 2 simultaneous hardware compression workers (1..3)
    private val _maxConcurrentCompressions = MutableStateFlow(2)
    val maxConcurrentCompressions: StateFlow<Int> = _maxConcurrentCompressions.asStateFlow()

    private val _isBatchCompressing = MutableStateFlow(false)
    val isBatchCompressing: StateFlow<Boolean> = _isBatchCompressing.asStateFlow()

    private val activeCancelFns = ConcurrentHashMap<String, () -> Unit>()

    // PIN App Lock & Private Vault state
    private val _hasPin = MutableStateFlow(AppLockManager.hasPin(appContext))
    val hasPin: StateFlow<Boolean> = _hasPin.asStateFlow()

    private val _isLocked = MutableStateFlow(AppLockManager.isLockOnLaunch(appContext))
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _lockOnLaunch = MutableStateFlow(AppLockManager.isLockOnLaunch(appContext))
    val lockOnLaunch: StateFlow<Boolean> = _lockOnLaunch.asStateFlow()

    private val _lockOnDelete = MutableStateFlow(AppLockManager.isLockOnDelete(appContext))
    val lockOnDelete: StateFlow<Boolean> = _lockOnDelete.asStateFlow()

    private val _vaultFiles = MutableStateFlow<List<File>>(AppLockManager.listVaultFiles(appContext))
    val vaultFiles: StateFlow<List<File>> = _vaultFiles.asStateFlow()

    private val _manualOverrides = MutableStateFlow<Map<String, String>>(emptyMap())

    private var scanner: FileScanner? = null

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun toggleLanguage() {
        _language.value = if (_language.value == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
    }

    fun toggleTheme() {
        _darkTheme.value = !_darkTheme.value
    }

    fun toggleFolderSelection(path: String) {
        val current = _activeFolders.value.toMutableSet()
        if (current.contains(path)) current.remove(path) else current.add(path)
        _activeFolders.value = current
    }

    fun addCustomFolder(path: String) {
        val trimmed = path.trim()
        if (trimmed.isEmpty()) return
        if (!_selectedFolders.value.contains(trimmed)) {
            _selectedFolders.value = _selectedFolders.value + trimmed
        }
        _activeFolders.value = _activeFolders.value + trimmed
    }

    fun addExclusion(rule: String) {
        val trimmed = rule.trim()
        if (trimmed.isNotEmpty() && !_exclusions.value.contains(trimmed)) {
            _exclusions.value = _exclusions.value + trimmed
        }
    }

    fun removeExclusion(rule: String) {
        _exclusions.value = _exclusions.value - rule
    }

    fun setDestinationRoot(path: String) {
        _destinationRoot.value = path
    }

    fun setKeepRule(rule: KeepRule) {
        _keepRule.value = rule
        recomputeDuplicates()
    }

    fun overrideDuplicateMaster(sha256: String, fileId: String) {
        _manualOverrides.value = _manualOverrides.value + (sha256 to fileId)
        recomputeDuplicates()
    }

    fun setDryRun(enabled: Boolean) {
        _dryRun.value = enabled
    }

    fun setDeletionMode(mode: DeletionMode) {
        _deletionMode.value = mode
        _actions.value = _actions.value.map { it.copy(deletionMode = mode) }
    }

    fun startScan() {
        val roots = _activeFolders.value.map { File(it) }
        val engine = FileScanner(_exclusions.value)
        scanner = engine
        _scanState.value = ScanState.SCANNING
        _statusMessage.value = null

        viewModelScope.launch {
            val exclSet = _exclusions.value.map { it.lowercase() }.toSet()
            val directFiles = withContext(Dispatchers.IO) {
                if (roots.isNotEmpty()) {
                    engine.scan(roots) { progress ->
                        _scanProgress.value = progress
                    }
                } else emptyList()
            }

            if (_scanState.value == ScanState.CANCELLED) return@launch

            val mediaFiles = withContext(Dispatchers.IO) {
                MediaStoreScanner.queryMediaFiles(appContext, exclSet)
            }

            val mergedMap = LinkedHashMap<String, FileRecord>()
            directFiles.forEach { mergedMap[it.path] = it }
            mediaFiles.forEach { mergedMap.putIfAbsent(it.path, it) }
            val found = mergedMap.values.toList()

            _scanProgress.value = _scanProgress.value.copy(
                scannedFiles = found.size,
                totalBytes = found.sumOf { it.sizeBytes },
                currentPath = ""
            )

            _files.value = found
            val dups = withContext(Dispatchers.IO) {
                val exact = Deduplicator.findDuplicates(found, _keepRule.value, null, _manualOverrides.value)
                val exactIds = exact.flatMap { listOf(it.keptFile.id) + it.candidates.map { c -> c.id } }.toSet()
                val similar = Deduplicator.findSimilarGroups(found, exactIds, _keepRule.value, null, _manualOverrides.value)
                exact + similar
            }
            _duplicates.value = dups

            val qReports = withContext(Dispatchers.IO) {
                val imgReports = found.filter { it.category == FileCategory.IMAGES }
                    .take(150)
                    .mapNotNull { ImageQualityAnalyzer.inspectAndroidImage(it) }
                val vidReports = found.filter { it.category == FileCategory.VIDEOS }
                    .take(80)
                    .mapNotNull { ImageQualityAnalyzer.inspectAndroidVideo(it) }
                imgReports + vidReports
            }
            _qualityReports.value = qReports
            _actions.value = ActionExecutor.buildActionPlan(
                records = found,
                duplicates = dups,
                qualityReports = qReports,
                destinationRoot = _destinationRoot.value,
                structure = _folderStructure.value,
                deletionMode = _deletionMode.value
            )
            _scanState.value = ScanState.COMPLETED

            // Preload video thumbnails for discovered videos in background
            loadThumbnailsForScannedVideos(found.filter { it.category == FileCategory.VIDEOS }.take(80))

            if (found.isEmpty() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) {
                _statusMessage.value = if (_language.value == AppLanguage.AR) {
                    "لم يتم العثور على ملفات. فعّل صلاحية «الوصول لجميع الملفات» بالأعلى أولاً."
                } else {
                    "No files discovered yet. Grant All Files Access above first."
                }
            }
        }
    }

    private fun loadThumbnailsForScannedVideos(videos: List<FileRecord>) {
        if (videos.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            for (rec in videos) {
                val uri = Uri.fromFile(File(rec.path))
                val key = uri.toString()
                if (_videoThumbnails.value.containsKey(key)) continue
                val bmp = VideoCompressor.extractThumbnail(appContext, uri) ?: continue
                _videoThumbnails.value = _videoThumbnails.value + (key to bmp)
            }
        }
    }

    fun pauseScan() {
        scanner?.pause()
        _scanState.value = ScanState.PAUSED
    }

    fun resumeScan() {
        scanner?.resume()
        _scanState.value = ScanState.SCANNING
    }

    fun cancelScan() {
        scanner?.cancel()
        _scanState.value = ScanState.CANCELLED
    }

    private fun recomputeDuplicates() {
        val currentFiles = _files.value
        if (currentFiles.isEmpty()) return
        viewModelScope.launch {
            val dups = withContext(Dispatchers.IO) {
                val exact = Deduplicator.findDuplicates(currentFiles, _keepRule.value, null, _manualOverrides.value)
                val exactIds = exact.flatMap { listOf(it.keptFile.id) + it.candidates.map { c -> c.id } }.toSet()
                val similar = Deduplicator.findSimilarGroups(currentFiles, exactIds, _keepRule.value, null, _manualOverrides.value)
                exact + similar
            }
            _duplicates.value = dups
            rebuildPlan()
        }
    }

    fun rebuildPlan() {
        _actions.value = ActionExecutor.buildActionPlan(
            records = _files.value,
            duplicates = _duplicates.value,
            qualityReports = _qualityReports.value,
            destinationRoot = _destinationRoot.value,
            structure = _folderStructure.value,
            deletionMode = _deletionMode.value
        )
    }

    fun markActionApprovedByFile(fileId: String) {
        _actions.value = _actions.value.map { act ->
            if (act.id.endsWith(fileId)) act.copy(approved = true, rejected = false) else act
        }
    }

    fun toggleActionApproval(actionId: String) {
        _actions.value = _actions.value.map {
            if (it.id == actionId) it.copy(approved = !it.approved) else it
        }
    }

    fun setAllApproved(approved: Boolean) {
        _actions.value = _actions.value.map { it.copy(approved = approved) }
    }

    fun executeApproved() {
        val currentActions = _actions.value
        val isDryRun = _dryRun.value
        viewModelScope.launch {
            val newLogs = withContext(Dispatchers.IO) {
                ActionExecutor.execute(currentActions, trashFolder, dryRun = isDryRun)
            }
            _logs.value = newLogs + _logs.value
            if (!isDryRun) {
                val executedSourcePaths = newLogs.filter { !it.status.startsWith("Failed") }.map { it.sourcePath }.toSet()
                _actions.value = _actions.value.filterNot { it.approved && it.sourcePath in executedSourcePaths }
                _files.value = _files.value.filterNot { it.path in executedSourcePaths }
            }
        }
    }

    fun rollbackLog(entry: ExecutionLogEntry) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { ActionExecutor.rollback(entry) }
            if (ok) {
                _logs.value = _logs.value.map {
                    if (it.id == entry.id) it.copy(rolledBack = true, status = "Rolled Back") else it
                }
            }
        }
    }

    // --- Batch Multi-Video & Folder Compression ---

    fun setCompressionPreset(preset: VideoCompressionPreset) {
        _compressionPreset.value = preset
    }

    fun setKeepOriginalAudio(keep: Boolean) {
        _keepOriginalAudio.value = keep
    }

    fun setMaxConcurrentCompressions(count: Int) {
        _maxConcurrentCompressions.value = count.coerceIn(1, 3)
    }

    fun addVideoUrisToQueue(uris: List<Uri>, folderName: String? = null) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val existingUris = _videoQueue.value.map { it.uri.toString() }.toMutableSet()
            val addedItems = withContext(Dispatchers.IO) {
                uris.mapNotNull { uri ->
                    val uriStr = uri.toString()
                    if (!existingUris.add(uriStr)) return@mapNotNull null
                    val name = VideoCompressor.extractDisplayName(appContext, uri)
                    val probe = VideoCompressor.probeVideoMetadata(appContext, uri)
                    VideoQueueItem(
                        id = UUID.randomUUID().toString(),
                        uri = uri,
                        name = name,
                        folderName = folderName,
                        originalBytes = probe.sizeBytes,
                        durationMs = probe.durationMs,
                        width = probe.width,
                        height = probe.height
                    )
                }
            }
            if (addedItems.isNotEmpty()) {
                _videoQueue.value = _videoQueue.value + addedItems
                extractThumbnailsForItems(addedItems)
            }
        }
    }

    fun addFolderTreeToQueue(treeUri: Uri, autoStart: Boolean = false) {
        viewModelScope.launch {
            val (folderName, foundPairs) = withContext(Dispatchers.IO) {
                VideoCompressor.scanFolderTreeVideos(appContext, treeUri)
            }
            if (foundPairs.isEmpty()) return@launch
            val existingUris = _videoQueue.value.map { it.uri.toString() }.toMutableSet()
            val addedItems = withContext(Dispatchers.IO) {
                foundPairs.mapNotNull { (uri, name) ->
                    if (!existingUris.add(uri.toString())) return@mapNotNull null
                    val probe = VideoCompressor.probeVideoMetadata(appContext, uri)
                    VideoQueueItem(
                        id = UUID.randomUUID().toString(),
                        uri = uri,
                        name = name,
                        folderName = folderName,
                        originalBytes = probe.sizeBytes,
                        durationMs = probe.durationMs,
                        width = probe.width,
                        height = probe.height
                    )
                }
            }
            if (addedItems.isNotEmpty()) {
                _videoQueue.value = _videoQueue.value + addedItems
                extractThumbnailsForItems(addedItems)
                if (autoStart && !_isBatchCompressing.value) {
                    startBatchCompression()
                }
            }
        }
    }

    fun addScannedVideoToQueue(record: FileRecord) {
        addScannedVideosBatch(listOf(record), folderName = File(record.path).parentFile?.name)
    }

    fun addScannedFolderVideosToQueue(folderPath: String, records: List<FileRecord>, autoStart: Boolean = false) {
        val folderName = File(folderPath).name.ifBlank { null }
        addScannedVideosBatch(records, folderName = folderName, autoStart = autoStart)
    }

    fun addScannedVideosBatch(
        records: List<FileRecord>,
        folderName: String? = null,
        autoStart: Boolean = false
    ) {
        if (records.isEmpty()) return
        viewModelScope.launch {
            val existingUris = _videoQueue.value.map { it.uri.toString() }.toMutableSet()
            val addedItems = withContext(Dispatchers.IO) {
                records.mapNotNull { rec ->
                    val uri = Uri.fromFile(File(rec.path))
                    if (!existingUris.add(uri.toString())) return@mapNotNull null
                    val probe = VideoCompressor.probeVideoMetadata(appContext, uri)
                    VideoQueueItem(
                        id = UUID.randomUUID().toString(),
                        uri = uri,
                        name = rec.name,
                        folderName = folderName ?: File(rec.path).parentFile?.name,
                        originalBytes = if (probe.sizeBytes > 0L) probe.sizeBytes else rec.sizeBytes,
                        durationMs = probe.durationMs,
                        width = probe.width,
                        height = probe.height
                    )
                }
            }
            if (addedItems.isNotEmpty()) {
                _videoQueue.value = _videoQueue.value + addedItems
                extractThumbnailsForItems(addedItems)
                if (autoStart && !_isBatchCompressing.value) {
                    startBatchCompression()
                }
            }
        }
    }

    private fun extractThumbnailsForItems(items: List<VideoQueueItem>) {
        viewModelScope.launch(Dispatchers.IO) {
            for (item in items) {
                val key = item.uri.toString()
                if (_videoThumbnails.value.containsKey(key)) continue
                val bmp = VideoCompressor.extractThumbnail(appContext, item.uri) ?: continue
                _videoThumbnails.value = _videoThumbnails.value + (key to bmp)
            }
        }
    }

    fun removeQueueItem(itemId: String) {
        activeCancelFns.remove(itemId)?.invoke()
        _videoQueue.value = _videoQueue.value.filterNot { it.id == itemId }
        if (activeCancelFns.isEmpty() && _videoQueue.value.none { it.status == VideoQueueStatus.QUEUED }) {
            _isBatchCompressing.value = false
        }
    }

    fun clearCompletedQueue() {
        _videoQueue.value = _videoQueue.value.filterNot {
            it.status == VideoQueueStatus.COMPLETED ||
                it.status == VideoQueueStatus.FAILED ||
                it.status == VideoQueueStatus.CANCELLED
        }
    }

    fun startBatchCompression() {
        // Re-queue failed or cancelled items if user clicks Compress again
        _videoQueue.value = _videoQueue.value.map { item ->
            if (item.status == VideoQueueStatus.FAILED || item.status == VideoQueueStatus.CANCELLED) {
                item.copy(status = VideoQueueStatus.QUEUED, progressPct = 0, errorMessage = null)
            } else {
                item
            }
        }
        if (_videoQueue.value.none { it.status == VideoQueueStatus.QUEUED || it.status == VideoQueueStatus.COMPRESSING }) {
            return
        }
        _isBatchCompressing.value = true
        mainHandler.post { pumpBatchQueue() }
    }

    private fun pumpBatchQueue() {
        val limit = _maxConcurrentCompressions.value.coerceIn(1, 3)
        while (activeCancelFns.size < limit) {
            val next = _videoQueue.value.firstOrNull { it.status == VideoQueueStatus.QUEUED } ?: break
            updateQueueItem(next.id) {
                it.copy(status = VideoQueueStatus.COMPRESSING, progressPct = 0, errorMessage = null)
            }

            val cancelFn = VideoCompressor.compress(
                context = appContext,
                inputUri = next.uri,
                inputName = next.name,
                folderName = next.folderName,
                preset = _compressionPreset.value,
                keepOriginalAudio = _keepOriginalAudio.value,
                onProgress = { pct ->
                    updateQueueItem(next.id) { item ->
                        if (item.status == VideoQueueStatus.COMPRESSING) item.copy(progressPct = pct) else item
                    }
                },
                onSuccess = { res ->
                    activeCancelFns.remove(next.id)
                    updateQueueItem(next.id) { item ->
                        item.copy(
                            status = VideoQueueStatus.COMPLETED,
                            progressPct = 100,
                            result = res
                        )
                    }
                    mainHandler.post { pumpBatchQueue() }
                },
                onError = { err ->
                    activeCancelFns.remove(next.id)
                    updateQueueItem(next.id) { item ->
                        item.copy(
                            status = VideoQueueStatus.FAILED,
                            errorMessage = err
                        )
                    }
                    mainHandler.post { pumpBatchQueue() }
                }
            )
            activeCancelFns[next.id] = cancelFn
        }

        val stillPendingOrRunning = activeCancelFns.isNotEmpty() ||
            _videoQueue.value.any { it.status == VideoQueueStatus.QUEUED || it.status == VideoQueueStatus.COMPRESSING }
        if (!stillPendingOrRunning) {
            _isBatchCompressing.value = false
        }
    }

    private fun updateQueueItem(id: String, transform: (VideoQueueItem) -> VideoQueueItem) {
        _videoQueue.value = _videoQueue.value.map { if (it.id == id) transform(it) else it }
    }

    fun stopAllCompressions() {
        val cancels = activeCancelFns.values.toList()
        activeCancelFns.clear()
        cancels.forEach { it.invoke() }
        _videoQueue.value = _videoQueue.value.map {
            if (it.status == VideoQueueStatus.COMPRESSING || it.status == VideoQueueStatus.QUEUED) {
                it.copy(status = VideoQueueStatus.CANCELLED)
            } else it
        }
        _isBatchCompressing.value = false
    }

    // --- App PIN Lock & Private Vault ---

    fun savePin(pin: String): Boolean {
        val ok = AppLockManager.setPin(appContext, pin)
        _hasPin.value = AppLockManager.hasPin(appContext)
        return ok
    }

    fun disablePin() {
        AppLockManager.clearPin(appContext)
        _hasPin.value = false
        _lockOnLaunch.value = false
        _lockOnDelete.value = false
        _isLocked.value = false
    }

    fun unlockWithPin(pin: String): Boolean {
        val ok = AppLockManager.verifyPin(appContext, pin)
        if (ok) _isLocked.value = false
        return ok
    }

    fun verifyActionPin(pin: String): Boolean = AppLockManager.verifyPin(appContext, pin)

    fun lockNow() {
        if (_hasPin.value) _isLocked.value = true
    }

    fun toggleLockOnLaunch(enabled: Boolean) {
        AppLockManager.setLockOnLaunch(appContext, enabled)
        _lockOnLaunch.value = enabled
    }

    fun toggleLockOnDelete(enabled: Boolean) {
        AppLockManager.setLockOnDelete(appContext, enabled)
        _lockOnDelete.value = enabled
    }

    fun moveFileToVault(record: FileRecord): Boolean {
        val moved = AppLockManager.moveToVault(appContext, record.path) ?: return false
        _files.value = _files.value.filterNot { it.id == record.id }
        _vaultFiles.value = AppLockManager.listVaultFiles(appContext)
        return moved.exists()
    }

    fun restoreFromVault(vaultFile: File) {
        val restoreDir = File(externalRoot, "Download/MasarRestored")
        val restored = AppLockManager.restoreFromVault(vaultFile, restoreDir)
        if (restored != null) {
            _vaultFiles.value = AppLockManager.listVaultFiles(appContext)
        }
    }
}
