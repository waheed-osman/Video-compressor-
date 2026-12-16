package com.masar.organizer.ui

import android.os.Environment
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masar.organizer.core.ActionExecutor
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
import com.masar.organizer.core.PlannedAction
import com.masar.organizer.core.ScanProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class ScanState { IDLE, SCANNING, PAUSED, COMPLETED, CANCELLED }

class OrganizerViewModel : ViewModel() {

    private val externalRoot: File = Environment.getExternalStorageDirectory()
    private val trashFolder: File = File(externalRoot, ".MasarTrash")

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

    private val _manualOverrides = MutableStateFlow<Map<String, String>>(emptyMap())

    private var scanner: FileScanner? = null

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

    fun setFolderStructure(structure: FolderStructure) {
        _folderStructure.value = structure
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
        if (roots.isEmpty()) return

        val engine = FileScanner(_exclusions.value)
        scanner = engine
        _scanState.value = ScanState.SCANNING

        viewModelScope.launch {
            val found = withContext(Dispatchers.IO) {
                engine.scan(roots) { progress ->
                    _scanProgress.value = progress
                }
            }
            if (_scanState.value == ScanState.CANCELLED) return@launch

            _files.value = found
            val dups = withContext(Dispatchers.IO) {
                Deduplicator.findDuplicates(found, _keepRule.value, null, _manualOverrides.value)
            }
            _duplicates.value = dups

            val qReports = withContext(Dispatchers.IO) {
                found.filter { it.category == FileCategory.IMAGES }
                    .mapNotNull { ImageQualityAnalyzer.inspectAndroidImage(it) }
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
                Deduplicator.findDuplicates(currentFiles, _keepRule.value, null, _manualOverrides.value)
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
                val executedSourcePaths = newLogs.filter { it.status != "Failed" }.map { it.sourcePath }.toSet()
                _actions.value = _actions.value.filterNot { it.approved && it.sourcePath in executedSourcePaths }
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
}
