package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.i18n.AppLanguage
import com.example.data.local.CharacterEntity
import com.example.data.local.FolderEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.SavedPromptEntity
import com.example.data.local.SessionManager
import com.example.data.local.TagwatDatabase
import com.example.data.local.UserEntity
import com.example.data.repository.AuthAndStorageRepository
import com.example.data.repository.AuthResult
import com.example.ui.theme.AppAppearance
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

sealed interface SessionState {
    data object Initializing : SessionState
    data class Unauthenticated(val showRegisterFirst: Boolean, val lastUsername: String?) : SessionState
    data class Authenticated(val user: UserEntity) : SessionState
}

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val db = TagwatDatabase.getInstance(application)
    private val sessionManager = SessionManager(application)
    val repository = AuthAndStorageRepository(application, db, sessionManager)

    private val _sessionState = MutableStateFlow<SessionState>(SessionState.Initializing)
    val sessionState: StateFlow<SessionState> = _sessionState.asStateFlow()

    private val _authLoading = MutableStateFlow(false)
    val authLoading: StateFlow<Boolean> = _authLoading.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val activeUserId = MutableStateFlow<String?>(null)

    val currentUser: StateFlow<UserEntity?> = activeUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(null) else repository.observeUser(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val projects: StateFlow<List<ProjectEntity>> = activeUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repository.observeProjects(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folders: StateFlow<List<FolderEntity>> = activeUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repository.observeFolders(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedPrompts: StateFlow<List<SavedPromptEntity>> = activeUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repository.observeSavedPrompts(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val characters: StateFlow<List<CharacterEntity>> = activeUserId
        .flatMapLatest { uid -> if (uid == null) flowOf(emptyList()) else repository.observeCharacters(uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        initializeSession()
    }

    private fun initializeSession() {
        viewModelScope.launch {
            delay(1100L) // Brief branded launch screen reveal
            val restored = repository.restoreSessionUser()
            if (restored != null) {
                activeUserId.value = restored.id
                _sessionState.value = SessionState.Authenticated(restored)
            } else {
                val hasUsers = repository.hasRegisteredUsers()
                var lastUsername: String? = null
                repository.observeLastUsername().collect { uname ->
                    lastUsername = uname
                    _sessionState.value = SessionState.Unauthenticated(
                        showRegisterFirst = !hasUsers,
                        lastUsername = lastUsername
                    )
                    return@collect
                }
            }
        }
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun showBanner(message: String) {
        _statusBanner.value = message
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun register(
        username: String,
        password: String,
        confirmPassword: String,
        persistentLogin: Boolean
    ) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            try {
                when (val result = repository.register(username, password, confirmPassword, persistentLogin)) {
                    is AuthResult.Success -> {
                        activeUserId.value = result.user.id
                        _sessionState.value = SessionState.Authenticated(result.user)
                    }
                    is AuthResult.Error -> {
                        _authError.value = result.message
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _authError.value = e.localizedMessage ?: "Registration failed."
            } finally {
                _authLoading.value = false
            }
        }
    }

    fun login(username: String, password: String, persistentLogin: Boolean) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            try {
                when (val result = repository.login(username, password, persistentLogin)) {
                    is AuthResult.Success -> {
                        activeUserId.value = result.user.id
                        _sessionState.value = SessionState.Authenticated(result.user)
                    }
                    is AuthResult.Error -> {
                        _authError.value = result.message
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _authError.value = e.localizedMessage ?: "Login failed."
            } finally {
                _authLoading.value = false
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            val uname = currentUser.value?.username
            repository.logout()
            activeUserId.value = null
            _authError.value = null
            _sessionState.value = SessionState.Unauthenticated(
                showRegisterFirst = false,
                lastUsername = uname
            )
        }
    }

    fun changePassword(
        currentPass: String,
        newPass: String,
        confirmPass: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            val res = repository.changePassword(uid, currentPass, newPass, confirmPass)
            onResult(res)
        }
    }

    fun deleteAccount(password: String, onResult: (Result<Unit>) -> Unit) {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            val res = repository.deleteAccount(uid, password)
            if (res.isSuccess) {
                activeUserId.value = null
                val hasUsers = repository.hasRegisteredUsers()
                _sessionState.value = SessionState.Unauthenticated(
                    showRegisterFirst = !hasUsers,
                    lastUsername = null
                )
            }
            onResult(res)
        }
    }

    fun updateLanguage(language: AppLanguage) {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            repository.updateLanguage(uid, language)
        }
    }

    fun updateAppearance(appearance: AppAppearance) {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            repository.updateAppearance(uid, appearance)
        }
    }

    // Project & Library Operations
    fun saveProject(
        title: String,
        type: String,
        summary: String,
        content: String,
        folderId: String? = null,
        mediaPath: String? = null,
        onSaved: (() -> Unit)? = null
    ) {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            repository.saveProject(uid, title, type, summary, content, folderId, mediaPath)
            _statusBanner.value = "Project saved to My Projects"
            onSaved?.invoke()
        }
    }

    fun renameProject(projectId: String, newTitle: String) {
        val uid = activeUserId.value ?: return
        if (newTitle.isBlank()) return
        viewModelScope.launch {
            repository.renameProject(projectId, uid, newTitle)
        }
    }

    fun moveProjectToFolder(projectId: String, folderId: String?) {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            repository.moveProjectToFolder(projectId, uid, folderId)
        }
    }

    fun deleteProject(projectId: String) {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            repository.deleteProject(projectId, uid)
        }
    }

    fun createFolder(name: String) {
        val uid = activeUserId.value ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createFolder(uid, name)
        }
    }

    fun deleteFolder(folderId: String) {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            repository.deleteFolder(folderId, uid)
        }
    }

    fun savePrompt(
        title: String,
        category: String,
        promptText: String,
        negativePrompt: String = "",
        existingId: String? = null
    ) {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            repository.savePrompt(uid, title, category, promptText, negativePrompt, existingId)
            _statusBanner.value = "Prompt saved to Saved Prompts"
        }
    }

    fun togglePromptFavorite(promptId: String, isFavorite: Boolean) {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            repository.togglePromptFavorite(promptId, uid, isFavorite)
        }
    }

    fun deletePrompt(promptId: String) {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            repository.deletePrompt(promptId, uid)
        }
    }

    fun saveCharacter(
        name: String,
        ageRange: String,
        hairstyle: String,
        clothing: String,
        appearance: String,
        personality: String,
        expressions: String,
        bodyPosture: String,
        accessories: String,
        referencePrompt: String,
        existingId: String? = null
    ) {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            repository.saveCharacter(
                CharacterEntity(
                    id = existingId ?: UUID.randomUUID().toString(),
                    userId = uid,
                    name = name.trim(),
                    ageRange = ageRange.trim(),
                    hairstyle = hairstyle.trim(),
                    clothing = clothing.trim(),
                    appearance = appearance.trim(),
                    personality = personality.trim(),
                    expressions = expressions.trim(),
                    bodyPosture = bodyPosture.trim(),
                    accessories = accessories.trim(),
                    referencePrompt = referencePrompt.trim()
                )
            )
            _statusBanner.value = "Character saved"
        }
    }

    fun deleteCharacter(characterId: String) {
        val uid = activeUserId.value ?: return
        viewModelScope.launch {
            repository.deleteCharacter(characterId, uid)
        }
    }

    suspend fun saveImageForUser(bitmap: Bitmap, prefix: String = "img"): String? {
        val uid = activeUserId.value ?: return null
        return repository.saveBitmapForUser(uid, bitmap, prefix)
    }

    fun exportImageToGallery(bitmap: Bitmap, title: String) {
        viewModelScope.launch {
            val res = repository.exportBitmapToGallery(bitmap, title)
            _statusBanner.value = res.fold(
                onSuccess = { it },
                onFailure = { "Export failed: ${it.localizedMessage}" }
            )
        }
    }

    fun exportVideoToGallery(file: File, title: String) {
        viewModelScope.launch {
            val res = repository.exportVideoToGallery(file, title)
            _statusBanner.value = res.fold(
                onSuccess = { it },
                onFailure = { "Video export failed: ${it.localizedMessage}" }
            )
        }
    }
}
