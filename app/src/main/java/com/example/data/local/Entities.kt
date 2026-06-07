package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "books")
data class Book(
    @PrimaryKey val id: String,
    val title: String,
    val coverUrl: String,
    val author: String,
    val artist: String,
    val genreListString: String, // Comma separated e.g. "Action, Fantasy"
    val description: String,
    val isManga: Boolean,
    val status: String, // e.g., "Ongoing", "Completed"
    val sourceRepo: String, // e.g., "E-Lib Core"
    val rating: Double,
    val isBookmarked: Boolean = false,
    val collectionCategory: String = "", // e.g., "Reading", "Completed", "Planned", "Dropped", "Favorites"
    val customShelvesString: String = "", // Comma separated custom shelves e.g. "Fantasy, Romance"
    val alternativeTitles: String = ""
)

@Entity(tableName = "chapters")
data class Chapter(
    @PrimaryKey val id: String,
    val bookId: String,
    val title: String,
    val number: Double,
    val releaseDate: String,
    val content: String, // Markdown/Text for novels, or raw image URLs list split by "|" for manga
    val isDownloaded: Boolean = false,
    val readProgress: Float = 0f, // 0f to 1f
    val lastReadTimestamp: Long = 0L
)

@Entity(tableName = "highlights")
data class BookmarkHighlight(
    @PrimaryKey val id: String,
    val bookId: String,
    val chapterId: String,
    val text: String,
    val note: String = "",
    val colorHex: String = "FFFF00", // Default glowing yellow highlight
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "reading_stats")
data class ReadingStat(
    @PrimaryKey val dateString: String, // format YYYY-MM-DD
    val activeSeconds: Long = 0L,
    val pagesRead: Int = 0,
    val booksCompletedCount: Int = 0
)

@Entity(tableName = "repositories")
data class Repository(
    @PrimaryKey val id: String,
    val name: String,
    val version: String,
    val iconUrl: String,
    val isInstalled: Boolean = true,
    val type: String, // e.g., "Novel", "Manga", "Mixed"
    val baseUrl: String = "",
    val titlesIndexed: Int = 0,
    val lastUpdated: String = "Just now",
    val isHealthy: Boolean = true,
    val coverSelector: String = "",
    val titleSelector: String = "",
    val chapterSelector: String = ""
)
