package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT COUNT(*) FROM users")
    suspend fun getUserCount(): Int

    @Query("SELECT * FROM users WHERE usernameLower = :usernameLower LIMIT 1")
    suspend fun findByUsernameLower(usernameLower: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun findById(userId: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    fun observeUser(userId: String): Flow<UserEntity?>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity)

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("DELETE FROM users WHERE id = :userId")
    suspend fun deleteUserById(userId: String)
}

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders WHERE userId = :userId ORDER BY name ASC")
    fun observeFolders(userId: String): Flow<List<FolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity)

    @Query("DELETE FROM folders WHERE id = :folderId AND userId = :userId")
    suspend fun deleteFolder(folderId: String, userId: String)
}

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects WHERE userId = :userId ORDER BY updatedAt DESC")
    fun observeProjects(userId: String): Flow<List<ProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: ProjectEntity)

    @Query("UPDATE projects SET title = :title, updatedAt = :updatedAt WHERE id = :projectId AND userId = :userId")
    suspend fun renameProject(projectId: String, userId: String, title: String, updatedAt: Long)

    @Query("UPDATE projects SET folderId = :folderId, updatedAt = :updatedAt WHERE id = :projectId AND userId = :userId")
    suspend fun moveProjectToFolder(projectId: String, userId: String, folderId: String?, updatedAt: Long)

    @Query("DELETE FROM projects WHERE id = :projectId AND userId = :userId")
    suspend fun deleteProject(projectId: String, userId: String)
}

@Dao
interface SavedPromptDao {
    @Query("SELECT * FROM saved_prompts WHERE userId = :userId ORDER BY isFavorite DESC, createdAt DESC")
    fun observePrompts(userId: String): Flow<List<SavedPromptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrompt(prompt: SavedPromptEntity)

    @Query("UPDATE saved_prompts SET isFavorite = :isFavorite WHERE id = :promptId AND userId = :userId")
    suspend fun setFavorite(promptId: String, userId: String, isFavorite: Boolean)

    @Query("DELETE FROM saved_prompts WHERE id = :promptId AND userId = :userId")
    suspend fun deletePrompt(promptId: String, userId: String)
}

@Dao
interface CharacterDao {
    @Query("SELECT * FROM characters WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeCharacters(userId: String): Flow<List<CharacterEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCharacter(character: CharacterEntity)

    @Query("DELETE FROM characters WHERE id = :characterId AND userId = :userId")
    suspend fun deleteCharacter(characterId: String, userId: String)
}
