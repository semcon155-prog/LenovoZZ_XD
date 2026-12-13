package com.example.data.repository

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.core.i18n.AppLanguage
import com.example.data.local.CharacterEntity
import com.example.data.local.FolderEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.SavedPromptEntity
import com.example.data.local.SessionManager
import com.example.data.local.TagwatDatabase
import com.example.data.local.UserEntity
import com.example.data.security.PasswordHasher
import com.example.ui.theme.AppAppearance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

sealed class AuthResult {
    data class Success(val user: UserEntity) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

class AuthAndStorageRepository(
    private val context: Context,
    private val db: TagwatDatabase,
    private val sessionManager: SessionManager
) {
    private val userDao = db.userDao()
    private val folderDao = db.folderDao()
    private val projectDao = db.projectDao()
    private val promptDao = db.savedPromptDao()
    private val characterDao = db.characterDao()

    suspend fun hasRegisteredUsers(): Boolean = withContext(Dispatchers.IO) {
        userDao.getUserCount() > 0
    }

    suspend fun restoreSessionUser(): UserEntity? = withContext(Dispatchers.IO) {
        val userId = sessionManager.getRestorableUserId() ?: return@withContext null
        userDao.findById(userId)
    }

    fun observeUser(userId: String): Flow<UserEntity?> = userDao.observeUser(userId)

    fun observeLastUsername(): Flow<String?> = sessionManager.lastUsernameFlow

    suspend fun register(
        username: String,
        password: String,
        confirmPassword: String,
        persistentLogin: Boolean
    ): AuthResult = withContext(Dispatchers.IO) {
        val trimmed = username.trim()
        if (trimmed.length < 3) {
            return@withContext AuthResult.Error("Username must be at least 3 characters.")
        }
        if (!trimmed.matches(Regex("^[a-zA-Z0-9_.-]+$"))) {
            return@withContext AuthResult.Error("Username can only contain letters, numbers, '.', '-', or '_'.")
        }
        if (password.length < 6) {
            return@withContext AuthResult.Error("Password must be at least 6 characters.")
        }
        if (password != confirmPassword) {
            return@withContext AuthResult.Error("Passwords do not match.")
        }

        val existing = userDao.findByUsernameLower(trimmed.lowercase())
        if (existing != null) {
            return@withContext AuthResult.Error("This username is already taken. Please choose another.")
        }

        val hashed = PasswordHasher.hashPassword(password)
        val user = UserEntity(
            id = UUID.randomUUID().toString(),
            username = trimmed,
            usernameLower = trimmed.lowercase(),
            passwordHash = hashed.hashBase64,
            passwordSalt = hashed.saltBase64
        )
        userDao.insertUser(user)
        sessionManager.saveSession(user.id, user.username, persistentLogin)
        AuthResult.Success(user)
    }

    suspend fun login(
        username: String,
        password: String,
        persistentLogin: Boolean
    ): AuthResult = withContext(Dispatchers.IO) {
        val trimmed = username.trim()
        if (trimmed.isEmpty() || password.isEmpty()) {
            return@withContext AuthResult.Error("Incorrect username or password. Please try again.")
        }
        val user = userDao.findByUsernameLower(trimmed.lowercase())
            ?: return@withContext AuthResult.Error("Incorrect username or password. Please try again.")

        val valid = PasswordHasher.verifyPassword(password, user.passwordHash, user.passwordSalt)
        if (!valid) {
            return@withContext AuthResult.Error("Incorrect username or password. Please try again.")
        }

        sessionManager.saveSession(user.id, user.username, persistentLogin)
        AuthResult.Success(user)
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        sessionManager.clearSession()
    }

    suspend fun changePassword(
        userId: String,
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val user = userDao.findById(userId)
            ?: return@withContext Result.failure(IllegalStateException("Account not found."))
        if (!PasswordHasher.verifyPassword(currentPassword, user.passwordHash, user.passwordSalt)) {
            return@withContext Result.failure(IllegalArgumentException("Current password is incorrect."))
        }
        if (newPassword.length < 6) {
            return@withContext Result.failure(IllegalArgumentException("New password must be at least 6 characters."))
        }
        if (newPassword != confirmPassword) {
            return@withContext Result.failure(IllegalArgumentException("New passwords do not match."))
        }
        val hashed = PasswordHasher.hashPassword(newPassword)
        userDao.updateUser(
            user.copy(
                passwordHash = hashed.hashBase64,
                passwordSalt = hashed.saltBase64
            )
        )
        Result.success(Unit)
    }

    suspend fun updateLanguage(userId: String, language: AppLanguage) = withContext(Dispatchers.IO) {
        val user = userDao.findById(userId) ?: return@withContext
        userDao.updateUser(user.copy(languageCode = language.code))
    }

    suspend fun updateAppearance(userId: String, appearance: AppAppearance) = withContext(Dispatchers.IO) {
        val user = userDao.findById(userId) ?: return@withContext
        userDao.updateUser(user.copy(appearanceKey = appearance.key))
    }

    suspend fun deleteAccount(userId: String, password: String): Result<Unit> = withContext(Dispatchers.IO) {
        val user = userDao.findById(userId)
            ?: return@withContext Result.failure(IllegalStateException("Account not found."))
        if (!PasswordHasher.verifyPassword(password, user.passwordHash, user.passwordSalt)) {
            return@withContext Result.failure(IllegalArgumentException("Incorrect password."))
        }
        val userMediaDir = File(context.filesDir, "users/$userId")
        if (userMediaDir.exists()) {
            userMediaDir.deleteRecursively()
        }
        userDao.deleteUserById(userId)
        sessionManager.clearSession()
        Result.success(Unit)
    }

    // Folders
    fun observeFolders(userId: String): Flow<List<FolderEntity>> = folderDao.observeFolders(userId)

    suspend fun createFolder(userId: String, name: String): FolderEntity = withContext(Dispatchers.IO) {
        val folder = FolderEntity(
            id = UUID.randomUUID().toString(),
            userId = userId,
            name = name.trim()
        )
        folderDao.insertFolder(folder)
        folder
    }

    suspend fun deleteFolder(folderId: String, userId: String) = withContext(Dispatchers.IO) {
        folderDao.deleteFolder(folderId, userId)
    }

    // Projects
    fun observeProjects(userId: String): Flow<List<ProjectEntity>> = projectDao.observeProjects(userId)

    suspend fun saveProject(
        userId: String,
        title: String,
        type: String,
        summary: String,
        content: String,
        folderId: String? = null,
        mediaPath: String? = null,
        existingId: String? = null
    ): ProjectEntity = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val project = ProjectEntity(
            id = existingId ?: UUID.randomUUID().toString(),
            userId = userId,
            folderId = folderId,
            title = title.trim().ifEmpty { "Untitled $type" },
            type = type,
            summary = summary.take(220),
            content = content,
            mediaPath = mediaPath,
            createdAt = now,
            updatedAt = now
        )
        projectDao.upsertProject(project)
        project
    }

    suspend fun renameProject(projectId: String, userId: String, newTitle: String) = withContext(Dispatchers.IO) {
        projectDao.renameProject(projectId, userId, newTitle.trim(), System.currentTimeMillis())
    }

    suspend fun moveProjectToFolder(projectId: String, userId: String, folderId: String?) = withContext(Dispatchers.IO) {
        projectDao.moveProjectToFolder(projectId, userId, folderId, System.currentTimeMillis())
    }

    suspend fun deleteProject(projectId: String, userId: String) = withContext(Dispatchers.IO) {
        projectDao.deleteProject(projectId, userId)
    }

    // Saved Prompts
    fun observeSavedPrompts(userId: String): Flow<List<SavedPromptEntity>> = promptDao.observePrompts(userId)

    suspend fun savePrompt(
        userId: String,
        title: String,
        category: String,
        promptText: String,
        negativePrompt: String = "",
        existingId: String? = null
    ): SavedPromptEntity = withContext(Dispatchers.IO) {
        val entity = SavedPromptEntity(
            id = existingId ?: UUID.randomUUID().toString(),
            userId = userId,
            title = title.trim().ifEmpty { "$category Prompt" },
            category = category,
            promptText = promptText,
            negativePrompt = negativePrompt
        )
        promptDao.upsertPrompt(entity)
        entity
    }

    suspend fun togglePromptFavorite(promptId: String, userId: String, isFavorite: Boolean) = withContext(Dispatchers.IO) {
        promptDao.setFavorite(promptId, userId, isFavorite)
    }

    suspend fun deletePrompt(promptId: String, userId: String) = withContext(Dispatchers.IO) {
        promptDao.deletePrompt(promptId, userId)
    }

    // Characters
    fun observeCharacters(userId: String): Flow<List<CharacterEntity>> = characterDao.observeCharacters(userId)

    suspend fun saveCharacter(character: CharacterEntity) = withContext(Dispatchers.IO) {
        characterDao.upsertCharacter(character)
    }

    suspend fun deleteCharacter(characterId: String, userId: String) = withContext(Dispatchers.IO) {
        characterDao.deleteCharacter(characterId, userId)
    }

    // Media File Storage (User-Isolated)
    suspend fun saveBitmapForUser(userId: String, bitmap: Bitmap, prefix: String = "img"): String = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "users/$userId/images").apply { mkdirs() }
        val file = File(dir, "${prefix}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        file.absolutePath
    }

    suspend fun exportBitmapToGallery(bitmap: Bitmap, title: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val filename = "${title.replace(Regex("[^a-zA-Z0-9_-]"), "_")}_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/TAGWAT_AI_SOFT")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Unable to create gallery entry.")
            resolver.openOutputStream(uri)?.use { stream ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                    throw IllegalStateException("Failed to write PNG bytes.")
                }
            } ?: throw IllegalStateException("Unable to open output stream.")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            "Saved to Pictures/TAGWAT_AI_SOFT/$filename"
        }
    }

    suspend fun exportVideoToGallery(localFile: File, title: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val filename = "${title.replace(Regex("[^a-zA-Z0-9_-]"), "_")}_${System.currentTimeMillis()}.mp4"
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, filename)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/TAGWAT_AI_SOFT")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Unable to create video entry.")
            resolver.openOutputStream(uri)?.use { out ->
                localFile.inputStream().use { input -> input.copyTo(out) }
            } ?: throw IllegalStateException("Unable to open video output stream.")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            "Saved to Movies/TAGWAT_AI_SOFT/$filename"
        }
    }
}
