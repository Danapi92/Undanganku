package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.firebase.AiCompletedInvitationResult
import com.example.firebase.AiGeneratedInvitationCopy
import com.example.firebase.AiRecipientAssistResult
import com.example.firebase.InvitationAiService
import com.example.firebase.InvitationRepository
import com.example.model.InvitationCategory
import com.example.model.InvitationLanguage
import com.example.model.InvitationProject
import com.example.model.InvitationTemplate
import com.example.model.PaperSize
import com.example.model.RecipientList
import com.example.model.RecipientMode
import com.example.model.TemplateCatalog
import com.example.model.TemplateFolder
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiCopyUiState {
    data object Idle : AiCopyUiState
    data object Generating : AiCopyUiState
    data class Success(val result: AiGeneratedInvitationCopy) : AiCopyUiState
    data class Error(val message: String) : AiCopyUiState
}

sealed interface AiAssistUiState {
    data object Idle : AiAssistUiState
    data object Processing : AiAssistUiState
    data class Success(val result: AiCompletedInvitationResult) : AiAssistUiState
    data class Error(val message: String) : AiAssistUiState
}

sealed interface AiRecipientUiState {
    data object Idle : AiRecipientUiState
    data object Processing : AiRecipientUiState
    data class Success(val result: AiRecipientAssistResult) : AiRecipientUiState
    data class Error(val message: String) : AiRecipientUiState
}

class InvitationViewModel(
    private val repository: InvitationRepository,
    private val aiService: InvitationAiService,
    private val currentUserId: String
) : ViewModel() {

    val invitationsState: StateFlow<UiState<List<InvitationProject>>> =
        repository.observeInvitations(currentUserId)
            .map<List<InvitationProject>, UiState<List<InvitationProject>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing invitations", rootError)
                emit(UiState.Error(rootError.message ?: "Gagal memuat daftar undangan."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val recipientListsState: StateFlow<UiState<List<RecipientList>>> =
        repository.observeRecipientLists(currentUserId)
            .map<List<RecipientList>, UiState<List<RecipientList>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing recipient lists", rootError)
                emit(UiState.Error(rootError.message ?: "Gagal memuat daftar penerima."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val favoriteIdsState: StateFlow<Set<String>> =
        repository.observeFavoriteTemplateIds(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing favorites", firestoreError ?: error)
                emit(emptySet())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptySet()
            )

    private val _draftProject = MutableStateFlow(
        TemplateCatalog.buildDefaultProject(InvitationCategory.TAHLIL, "Tahlil 100 Hari")
    )
    val draftProject: StateFlow<InvitationProject> = _draftProject.asStateFlow()

    private val _aiState = MutableStateFlow<AiCopyUiState>(AiCopyUiState.Idle)
    val aiState: StateFlow<AiCopyUiState> = _aiState.asStateFlow()

    private val _aiAssistState = MutableStateFlow<AiAssistUiState>(AiAssistUiState.Idle)
    val aiAssistState: StateFlow<AiAssistUiState> = _aiAssistState.asStateFlow()

    private val _aiRecipientState = MutableStateFlow<AiRecipientUiState>(AiRecipientUiState.Idle)
    val aiRecipientState: StateFlow<AiRecipientUiState> = _aiRecipientState.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _previewRecipientIndex = MutableStateFlow(0)
    val previewRecipientIndex: StateFlow<Int> = _previewRecipientIndex.asStateFlow()

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun resetAiState() {
        _aiState.value = AiCopyUiState.Idle
        _aiAssistState.value = AiAssistUiState.Idle
        _aiRecipientState.value = AiRecipientUiState.Idle
    }

    fun startNewProject(
        category: InvitationCategory,
        subCategory: String = category.subCategories.first(),
        template: InvitationTemplate = TemplateCatalog.defaultTemplateForCategory(category)
    ) {
        _draftProject.value = TemplateCatalog.buildDefaultProject(
            category = category,
            subCategory = subCategory,
            template = template,
            language = InvitationLanguage.fromId(_draftProject.value.language)
        )
        _previewRecipientIndex.value = 0
        _aiState.value = AiCopyUiState.Idle
    }

    fun openProject(project: InvitationProject) {
        _draftProject.value = project
        _previewRecipientIndex.value = 0
        _aiState.value = AiCopyUiState.Idle
    }

    fun updateDraft(transform: (InvitationProject) -> InvitationProject) {
        _draftProject.update(transform)
    }

    fun applyTemplate(template: InvitationTemplate) {
        _draftProject.update { current ->
            val currentFolder = InvitationCategory.fromId(current.categoryId).folder()
            if (currentFolder != template.folder) {
                val targetCat = template.recommendedCategories.firstOrNull() ?: InvitationCategory.TAHLIL
                TemplateCatalog.buildDefaultProject(
                    category = targetCat,
                    subCategory = targetCat.subCategories.first(),
                    template = template,
                    language = InvitationLanguage.fromId(current.language)
                ).copy(id = current.id)
            } else {
                current.copy(
                    templateId = template.id,
                    bgColorHex = template.bgColorHex,
                    accentColorHex = template.accentColorHex,
                    fontStyle = template.fontStyle.id,
                    ornamentStyle = template.ornamentStyle.id,
                    frameStyle = template.frameStyle.id
                )
            }
        }
    }

    fun switchLanguage(language: InvitationLanguage) {
        _draftProject.update { current ->
            val category = InvitationCategory.fromId(current.categoryId)
            val newBody = TemplateCatalog.defaultBodyText(
                category, current.subCategory, current.honoredPersonName, current.binBinti, language
            )
            val newPrayer = TemplateCatalog.defaultPrayerText(category, language, current.subCategory)
            val prefix = when {
                category == InvitationCategory.DESA && language == InvitationLanguage.JV -> "Katur Dhumateng"
                category == InvitationCategory.DESA -> "Kepada Yth."
                category == InvitationCategory.PERNIKAHAN && language == InvitationLanguage.JV -> "Katur Dhumateng\nBapak/Ibu/Sederek"
                category == InvitationCategory.PERNIKAHAN -> "Kepada Yth,\nBapak/Saudara"
                language == InvitationLanguage.JV -> "Katur Dhumateng\nBapak/Ibu/Sederek :"
                else -> "Kepada yang Terhormat\nBapak/Ibu/Saudara/i :"
            }
            val suffix = if (language == InvitationLanguage.JV) "Wonten Ing Dalem" else "Di Tempat"
            val updatedNotes = if (category == InvitationCategory.PERNIKAHAN) {
                if (language == InvitationLanguage.JV) {
                    "Nyuwun pangapunten menawi wonten kalepatan anggenipun nyerat asma saha gelar"
                } else {
                    "Mohon maaf apabila ada kesalahan dalam penulisan nama & gelar"
                }
            } else current.additionalNotes
            current.copy(
                language = language.id,
                recipientPrefix = prefix,
                recipientSuffix = suffix,
                bodyText = newBody,
                prayerText = newPrayer,
                additionalNotes = updatedNotes
            )
        }
    }

    fun setPaperSize(size: PaperSize) {
        _draftProject.update {
            it.copy(
                paperSize = size.id,
                customWidthMm = if (size == PaperSize.CUSTOM) it.customWidthMm else size.widthMm,
                customHeightMm = if (size == PaperSize.CUSTOM) it.customHeightMm else size.heightMm
            )
        }
    }

    fun setPreviewRecipientIndex(index: Int) {
        val list = _draftProject.value.batchRecipients
        if (list.isEmpty()) {
            _previewRecipientIndex.value = 0
        } else {
            _previewRecipientIndex.value = index.coerceIn(0, list.lastIndex)
        }
    }

    fun applyRecipientListToDraft(list: RecipientList) {
        _draftProject.update {
            it.copy(
                recipientMode = RecipientMode.BATCH.id,
                batchRecipients = list.recipients.take(200),
                recipientName = list.recipients.firstOrNull() ?: it.recipientName
            )
        }
        _previewRecipientIndex.value = 0
        _statusMessage.value = "${list.recipients.size} nama penerima diterapkan untuk undangan massal."
    }

    fun generateAiInvitationCopy(applyRecommendedTemplate: Boolean = false) {
        val snapshot = _draftProject.value
        viewModelScope.launch {
            _aiState.value = AiCopyUiState.Generating
            try {
                val result = aiService.generateInvitationCopy(snapshot)
                _draftProject.update { current ->
                    val updated = current.copy(
                        openingGreeting = result.openingGreeting,
                        bodyText = result.bodyText,
                        prayerText = result.prayerText,
                        closingText = result.closingText
                    )
                    if (applyRecommendedTemplate) {
                        val tmpl = TemplateCatalog.findById(result.recommendedTemplateId)
                        updated.copy(
                            templateId = tmpl.id,
                            bgColorHex = tmpl.bgColorHex,
                            accentColorHex = tmpl.accentColorHex,
                            fontStyle = tmpl.fontStyle.id,
                            ornamentStyle = tmpl.ornamentStyle.id,
                            frameStyle = tmpl.frameStyle.id
                        )
                    } else updated
                }
                _aiState.value = AiCopyUiState.Success(result)
                _statusMessage.value = "Teks undangan otomatis AI berhasil disusun!"
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out", e)
                _aiState.value = AiCopyUiState.Error("Waktu tunggu AI habis. Silakan coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed", e)
                _aiState.value = AiCopyUiState.Error(e.localizedMessage ?: "Gagal menyusun teks undangan AI.")
            }
        }
    }

    fun completeDraftWithAi(
        instruction: String,
        applyRecommendedTemplate: Boolean = false,
        onDone: ((AiCompletedInvitationResult) -> Unit)? = null
    ) {
        val snapshot = _draftProject.value
        viewModelScope.launch {
            _aiAssistState.value = AiAssistUiState.Processing
            try {
                val result = aiService.completeMissingParts(snapshot, instruction)
                _draftProject.update { current ->
                    mergeCompletedResult(
                        base = current,
                        result = result,
                        applyRecommendedTemplate = applyRecommendedTemplate
                    )
                }
                _aiAssistState.value = AiAssistUiState.Success(result)
                _statusMessage.value = result.addedSummary
                onDone?.invoke(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI completion timed out", e)
                _aiAssistState.value = AiAssistUiState.Error("Waktu tunggu AI habis. Silakan coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI completion failed", e)
                _aiAssistState.value = AiAssistUiState.Error(
                    e.localizedMessage ?: "Gagal melengkapi kekurangan undangan dengan AI."
                )
            }
        }
    }

    fun createInvitationFromPrompt(
        userPrompt: String,
        preferredFolder: TemplateFolder? = null,
        onCreated: () -> Unit = {}
    ) {
        val cleanPrompt = userPrompt.trim()
        if (cleanPrompt.isEmpty()) {
            _aiAssistState.value = AiAssistUiState.Error("Ketik dulu jenis atau detail undangan yang ingin dibuat AI.")
            return
        }
        val currentLang = InvitationLanguage.fromId(_draftProject.value.language)
        viewModelScope.launch {
            _aiAssistState.value = AiAssistUiState.Processing
            try {
                val result = aiService.createFromNaturalPrompt(
                    userPrompt = cleanPrompt,
                    preferredLanguage = currentLang,
                    preferredFolder = preferredFolder
                )
                val resolvedCategory = InvitationCategory.fromId(result.categoryId)
                val tmpl = TemplateCatalog.findById(result.recommendedTemplateId)
                val freshBase = TemplateCatalog.buildDefaultProject(
                    category = resolvedCategory,
                    subCategory = result.subCategory,
                    template = tmpl,
                    language = currentLang
                )
                _draftProject.value = mergeCompletedResult(
                    base = freshBase,
                    result = result,
                    applyRecommendedTemplate = true
                )
                _previewRecipientIndex.value = 0
                _aiAssistState.value = AiAssistUiState.Success(result)
                _statusMessage.value = result.addedSummary
                onCreated()
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI quick create timed out", e)
                _aiAssistState.value = AiAssistUiState.Error("Waktu tunggu AI habis. Silakan coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI quick create failed", e)
                _aiAssistState.value = AiAssistUiState.Error(
                    e.localizedMessage ?: "Gagal membuat undangan otomatis dengan AI."
                )
            }
        }
    }

    fun assistRecipientNames(
        instructionOrRawNames: String,
        existingNames: List<String>,
        onResult: (AiRecipientAssistResult) -> Unit
    ) {
        val clean = instructionOrRawNames.trim()
        if (clean.isEmpty() && existingNames.isEmpty()) {
            _aiRecipientState.value = AiRecipientUiState.Error("Masukkan nama tamu atau instruksi untuk AI terlebih dahulu.")
            return
        }
        val effectiveInput = clean.ifEmpty { "Rapikan sapaan Bapak/Ibu dan huruf kapital daftar tamu ini." }
        viewModelScope.launch {
            _aiRecipientState.value = AiRecipientUiState.Processing
            try {
                val res = aiService.assistRecipientList(effectiveInput, existingNames)
                _aiRecipientState.value = AiRecipientUiState.Success(res)
                _statusMessage.value = res.summary
                onResult(res)
            } catch (e: TimeoutCancellationException) {
                _aiRecipientState.value = AiRecipientUiState.Error("Waktu tunggu AI habis. Silakan coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiRecipientState.value = AiRecipientUiState.Error(
                    e.localizedMessage ?: "Gagal menyusun daftar tamu dengan AI."
                )
            }
        }
    }

    fun saveCurrentProject(onSaved: ((String) -> Unit)? = null) {
        val current = _draftProject.value
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveInvitation(current)
            _isSaving.value = false
            result.onSuccess { savedId ->
                _draftProject.update { it.copy(id = savedId) }
                _statusMessage.value = "Desain undangan berhasil disimpan."
                onSaved?.invoke(savedId)
            }.onFailure { err ->
                _statusMessage.value = "Gagal menyimpan: ${err.localizedMessage ?: "Terjadi kesalahan"}"
            }
        }
    }

    fun duplicateProject(project: InvitationProject) {
        viewModelScope.launch {
            repository.duplicateInvitation(project)
                .onSuccess { _statusMessage.value = "Undangan berhasil diduplikasi." }
                .onFailure { _statusMessage.value = "Gagal menduplikasi: ${it.localizedMessage}" }
        }
    }

    fun deleteProject(invitationId: String) {
        viewModelScope.launch {
            repository.deleteInvitation(invitationId)
                .onSuccess { _statusMessage.value = "Proyek undangan dihapus." }
                .onFailure { _statusMessage.value = "Gagal menghapus: ${it.localizedMessage}" }
        }
    }

    fun recordExport(format: String) {
        val current = _draftProject.value
        val nextCount = current.exportCount + 1
        _draftProject.update { it.copy(exportCount = nextCount, lastExportFormat = format) }
        if (current.id.isNotBlank()) {
            viewModelScope.launch {
                repository.recordExportHistory(current.id, format, nextCount)
            }
        }
    }

    fun saveRecipientList(list: RecipientList, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveRecipientList(list)
                .onSuccess {
                    _statusMessage.value = "Daftar penerima '${list.name}' disimpan."
                    onDone()
                }
                .onFailure { _statusMessage.value = "Gagal menyimpan daftar: ${it.localizedMessage}" }
        }
    }

    fun deleteRecipientList(listId: String) {
        viewModelScope.launch {
            repository.deleteRecipientList(listId)
                .onSuccess { _statusMessage.value = "Daftar penerima dihapus." }
                .onFailure { _statusMessage.value = "Gagal menghapus daftar: ${it.localizedMessage}" }
        }
    }

    fun toggleFavoriteTemplate(templateId: String) {
        val currentlyFav = favoriteIdsState.value.contains(templateId)
        viewModelScope.launch {
            repository.toggleFavoriteTemplate(templateId, currentlyFav)
                .onFailure { _statusMessage.value = "Gagal mengubah favorit: ${it.localizedMessage}" }
        }
    }

    companion object {
        private const val TAG = "InvitationVM"

        fun mergeCompletedResult(
            base: InvitationProject,
            result: AiCompletedInvitationResult,
            applyRecommendedTemplate: Boolean
        ): InvitationProject {
            val newCategory = InvitationCategory.fromId(result.categoryId)
            val oldFolder = InvitationCategory.fromId(base.categoryId).folder()
            val switchedFolder = oldFolder != newCategory.folder()
            val shouldApplyTemplate = applyRecommendedTemplate || switchedFolder

            val targetTemplate = TemplateCatalog.findById(result.recommendedTemplateId)
            val lang = InvitationLanguage.fromId(base.language)
            val seededDefaults = if (switchedFolder) {
                TemplateCatalog.buildDefaultProject(
                    category = newCategory,
                    subCategory = result.subCategory,
                    template = targetTemplate,
                    language = lang
                )
            } else {
                base
            }

            val merged = seededDefaults.copy(
                id = base.id,
                userId = base.userId,
                categoryId = newCategory.id,
                subCategory = result.subCategory,
                title = result.title,
                honoredPersonName = result.honoredPersonName,
                binBinti = result.binBinti,
                hostFamilyName = result.hostFamilyName,
                eventDateText = result.eventDateText,
                eventTimeText = result.eventTimeText,
                eventAgendaText = result.eventAgendaText.ifBlank { base.eventAgendaText },
                venueName = result.venueName,
                venueAddress = result.venueAddress,
                openingGreeting = result.openingGreeting,
                bodyText = result.bodyText,
                prayerText = result.prayerText,
                closingText = result.closingText,
                additionalNotes = result.additionalNotes
            )

            return if (shouldApplyTemplate) {
                merged.copy(
                    templateId = targetTemplate.id,
                    bgColorHex = targetTemplate.bgColorHex,
                    accentColorHex = targetTemplate.accentColorHex,
                    fontStyle = targetTemplate.fontStyle.id,
                    ornamentStyle = targetTemplate.ornamentStyle.id,
                    frameStyle = targetTemplate.frameStyle.id
                )
            } else {
                merged
            }
        }
    }
}
