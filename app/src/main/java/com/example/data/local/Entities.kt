package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class ProjectType(val label: String) {
    VIDEO("AI Video"),
    PROMPT("AI Prompt"),
    IMAGE("AI Image"),
    STORY("AI Story"),
    STORYBOARD("Scene Builder"),
    SCRIPT("AI Script"),
    CHARACTER("Character"),
    EDITING("Editing Plan"),
    YOUTUBE("YouTube Studio")
}

@Entity(
    tableName = "users",
    indices = [Index(value = ["usernameLower"], unique = true)]
)
data class UserEntity(
    @PrimaryKey val id: String,
    val username: String,
    val usernameLower: String,
    val passwordHash: String,
    val passwordSalt: String,
    val languageCode: String = "en",
    val appearanceKey: String = "obsidian",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "folders",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("userId")]
)
data class FolderEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "projects",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("userId"), Index("folderId")]
)
data class ProjectEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val folderId: String? = null,
    val title: String,
    val type: String,
    val summary: String,
    val content: String,
    val mediaPath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "saved_prompts",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("userId")]
)
data class SavedPromptEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val category: String,
    val promptText: String,
    val negativePrompt: String = "",
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "characters",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("userId")]
)
data class CharacterEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val ageRange: String,
    val hairstyle: String,
    val clothing: String,
    val appearance: String,
    val personality: String,
    val expressions: String,
    val bodyPosture: String,
    val accessories: String,
    val referencePrompt: String,
    val createdAt: Long = System.currentTimeMillis()
)
