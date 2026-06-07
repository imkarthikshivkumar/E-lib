package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {
    @Query("SELECT * FROM books")
    fun getAllBooksFlow(): Flow<List<Book>>

    @Query("SELECT * FROM books WHERE id = :id")
    suspend fun getBookById(id: String): Book?

    @Query("SELECT * FROM books WHERE id = :id")
    fun getBookByIdFlow(id: String): Flow<Book?>

    @Query("SELECT * FROM books WHERE isBookmarked = 1")
    fun getBookmarkedBooksFlow(): Flow<List<Book>>

    @Query("SELECT * FROM books WHERE collectionCategory = :category")
    fun getBooksByCategoryFlow(category: String): Flow<List<Book>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooks(books: List<Book>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(book: Book)

    @Update
    suspend fun updateBook(book: Book)

    @Query("UPDATE books SET isBookmarked = :isBookmarked WHERE id = :id")
    suspend fun setBookmark(id: String, isBookmarked: Boolean)

    @Query("UPDATE books SET collectionCategory = :category WHERE id = :id")
    suspend fun setCollectionCategory(id: String, category: String)

    @Query("UPDATE books SET customShelvesString = :shelves WHERE id = :id")
    suspend fun setCustomShelves(id: String, shelves: String)

    @Query("DELETE FROM books WHERE sourceRepo = :sourceName")
    suspend fun deleteBooksBySource(sourceName: String)

    @Query("SELECT * FROM books WHERE sourceRepo = :sourceName")
    suspend fun getBooksBySource(sourceName: String): List<Book>
}

@Dao
interface ChapterDao {
    @Query("SELECT * FROM chapters WHERE bookId = :bookId ORDER BY number ASC")
    fun getChaptersForBookFlow(bookId: String): Flow<List<Chapter>>

    @Query("SELECT * FROM chapters WHERE bookId = :bookId ORDER BY number ASC")
    suspend fun getChaptersForBook(bookId: String): List<Chapter>

    @Query("SELECT * FROM chapters WHERE id = :chapterId")
    suspend fun getChapterById(chapterId: String): Chapter?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapters(chapters: List<Chapter>)

    @Update
    suspend fun updateChapter(chapter: Chapter)

    @Query("UPDATE chapters SET readProgress = :progress, lastReadTimestamp = :timestamp WHERE id = :chapterId")
    suspend fun updateProgress(chapterId: String, progress: Float, timestamp: Long)

    @Query("UPDATE chapters SET isDownloaded = :isDownloaded WHERE id = :chapterId")
    suspend fun updateDownloadStatus(chapterId: String, isDownloaded: Boolean)

    @Query("DELETE FROM chapters WHERE bookId = :bookId")
    suspend fun deleteChaptersByBook(bookId: String)
}

@Dao
interface HighlightDao {
    @Query("SELECT * FROM highlights WHERE bookId = :bookId ORDER BY timestamp DESC")
    fun getHighlightsForBookFlow(bookId: String): Flow<List<BookmarkHighlight>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHighlight(highlight: BookmarkHighlight)

    @Delete
    suspend fun deleteHighlight(highlight: BookmarkHighlight)

    @Query("DELETE FROM highlights WHERE id = :id")
    suspend fun deleteHighlightById(id: String)
}

@Dao
interface StatsDao {
    @Query("SELECT * FROM reading_stats ORDER BY dateString DESC")
    fun getAllStatsFlow(): Flow<List<ReadingStat>>

    @Query("SELECT * FROM reading_stats WHERE dateString = :dateLimit")
    suspend fun getStatForDate(dateLimit: String): ReadingStat?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStat(stat: ReadingStat)
}

@Dao
interface RepositoryDao {
    @Query("SELECT * FROM repositories")
    fun getAllRepositoriesFlow(): Flow<List<Repository>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRepositories(repos: List<Repository>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRepository(repo: Repository)

    @Query("DELETE FROM repositories WHERE id = :id")
    suspend fun deleteRepositoryById(id: String)

    @Query("UPDATE repositories SET isInstalled = :isInstalled WHERE id = :id")
    suspend fun updateInstallationStatus(id: String, isInstalled: Boolean)

    @Query("UPDATE repositories SET isHealthy = :isHealthy WHERE id = :id")
    suspend fun updateHealthState(id: String, isHealthy: Boolean)
}
