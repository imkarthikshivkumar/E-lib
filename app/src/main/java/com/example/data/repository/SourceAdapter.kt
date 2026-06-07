package com.example.data.repository

import com.example.data.local.Book
import com.example.data.local.Chapter
import com.example.data.local.Repository
import org.json.JSONObject
import java.util.UUID

interface SourceAdapter {
    fun parseSource(jsonStr: String): Repository
    fun getImportedBooks(repoId: String, repoName: String): List<Book>
    fun getImportedChapters(bookId: String): List<Chapter>
}

class MihonAdapter : SourceAdapter {
    override fun parseSource(jsonStr: String): Repository {
        val json = JSONObject(jsonStr)
        val name = json.optString("name", "Mihon Extension Source")
        val id = json.optString("id", "mihon-" + UUID.randomUUID().toString().take(6))
        val baseUrl = json.optString("baseUrl", "https://mihon-source.org")
        val version = json.optString("version", "1.0.0")
        
        return Repository(
            id = id,
            name = name,
            version = version,
            iconUrl = "ic_launcher",
            isInstalled = true,
            type = "Manga", // Mihon is primarily Manga
            baseUrl = baseUrl,
            titlesIndexed = 3,
            lastUpdated = "Just imported",
            isHealthy = true,
            coverSelector = json.optString("coverSelector", ".manga-cover img"),
            titleSelector = json.optString("titleSelector", "h1.manga-title"),
            chapterSelector = json.optString("chapterSelector", ".chapter-row-link")
        )
    }

    override fun getImportedBooks(repoId: String, repoName: String): List<Book> {
        val idSuffix = repoId.take(5)
        return listOf(
            Book(
                id = "manga-mihon-chronicles-$idSuffix",
                title = "Chronicles of Mihon Guild ($repoName)",
                coverUrl = "manga-dragonball", // fallback asset cover key
                author = "Takahiro Sato",
                artist = "Sato Art",
                genreListString = "Action, Shonen, Adventure",
                description = "An imported legendary manga adventure direct from Tachiyomi-Mihon indexing APIs in real-time sandboxed environments.",
                isManga = true,
                status = "Ongoing",
                sourceRepo = repoName,
                rating = 4.88
            ),
            Book(
                id = "manga-mihon-isekai-$idSuffix",
                title = "Isekai Scraper Sandbox ($repoName)",
                coverUrl = "manga-tokyoghoul",
                author = "Code Weaver",
                artist = "Digital Pen",
                genreListString = "Fantasy, Comedy, Isekai",
                description = "Reborn as a background indexer crawler helper thread! Will our hero bypass the Cloudflare firewall without getting blocked?",
                isManga = true,
                status = "Completed",
                sourceRepo = repoName,
                rating = 4.75
            )
        )
    }

    override fun getImportedChapters(bookId: String): List<Chapter> {
        return listOf(
            Chapter(
                id = "${bookId}-c1",
                bookId = bookId,
                title = "Chapter 1: Scraping Beyond Boundaries",
                number = 1.0,
                releaseDate = "Today",
                content = "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe|https://images.unsplash.com/photo-1579783902614-a3fb3927b6a5"
            ),
            Chapter(
                id = "${bookId}-c2",
                bookId = bookId,
                title = "Chapter 2: The Core Selector Core",
                number = 2.0,
                releaseDate = "Yesterday",
                content = "https://images.unsplash.com/photo-1541701494587-cb58502866ab|https://images.unsplash.com/photo-1501854140801-50d01698950b"
            )
        )
    }
}

class LNReaderAdapter : SourceAdapter {
    override fun parseSource(jsonStr: String): Repository {
        val json = JSONObject(jsonStr)
        val name = json.optString("name", "LNReader Custom Source")
        val id = json.optString("id", "lnreader-" + UUID.randomUUID().toString().take(6))
        val baseUrl = json.optString("baseUrl", "https://lnreader-source.org")
        val version = json.optString("version", "1.1.0")
        
        // LNReader nested selectors support
        val selectorsVal = json.optJSONObject("selectors")
        val coverSel = selectorsVal?.optString("novelCover", ".novel-cover") ?: ".novel-cover"
        val titleSel = selectorsVal?.optString("novelName", ".novel-title") ?: ".novel-title"
        val chapterSel = selectorsVal?.optString("chapters", ".chapters") ?: ".chapters"

        return Repository(
            id = id,
            name = name,
            version = version,
            iconUrl = "ic_launcher",
            isInstalled = true,
            type = "Novel", // LNReader is novels
            baseUrl = baseUrl,
            titlesIndexed = 2,
            lastUpdated = "Just imported",
            isHealthy = true,
            coverSelector = coverSel,
            titleSelector = titleSel,
            chapterSelector = chapterSel
        )
    }

    override fun getImportedBooks(repoId: String, repoName: String): List<Book> {
        val idSuffix = repoId.take(5)
        return listOf(
            Book(
                id = "novel-ln-monarch-$idSuffix",
                title = "Rise of the Code Sovereign ($repoName)",
                coverUrl = "novel-swordmaster",
                author = "Syntax Lord",
                artist = "",
                genreListString = "LitRPG, Cultivation, Sci-Fi",
                description = "A premium Light Novel imported from the LNReader JSON source indexer. Follow the journey of an AI system building compiler sandboxes.",
                isManga = false,
                status = "Ongoing",
                sourceRepo = repoName,
                rating = 4.93
            ),
            Book(
                id = "novel-ln-scroll-$idSuffix",
                title = "Infinite Scroll Master ($repoName)",
                coverUrl = "novel-desolatetemple",
                author = "Viewport Architect",
                artist = "",
                genreListString = "Fantasy, Comedy, Adventure",
                description = "He who controls the bottom boundary scroll delta controls the entire universe of recommendations.",
                isManga = false,
                status = "Ongoing",
                sourceRepo = repoName,
                rating = 4.68
            )
        )
    }

    override fun getImportedChapters(bookId: String): List<Chapter> {
        return listOf(
            Chapter(
                id = "${bookId}-c1",
                bookId = bookId,
                title = "Chapter 1: Main Thread Initializations",
                number = 1.0,
                releaseDate = "Today",
                content = "Under the endless expanse of the compiling sky, our architect initialized the primary state. Standard key-value buffers gleamed in the dim twilight of virtual machines.\n\n\"The Home Feed is updating!\" cried the apprentices. But the critical context remained fully isolated."
            ),
            Chapter(
                id = "${bookId}-c2",
                bookId = bookId,
                title = "Chapter 2: Strict Sandbox Boundaries",
                number = 2.0,
                releaseDate = "Today",
                content = "No suggesting algorithms or distraction grids could bypass the walls of the Kindle-style active viewport. He opened his mind, looking directly at the clean scroll of pure typography prose flowing without noise."
            )
        )
    }
}

class CustomWebAdapter : SourceAdapter {
    override fun parseSource(jsonStr: String): Repository {
        val json = JSONObject(jsonStr)
        val name = json.optString("name", "Custom Web Connector")
        val id = json.optString("id", "custom-" + UUID.randomUUID().toString().take(6))
        
        return Repository(
            id = id,
            name = name,
            version = "1.0.0",
            iconUrl = "ic_launcher",
            isInstalled = true,
            type = "Mixed",
            baseUrl = json.optString("baseUrl", "https://custom-web.com"),
            titlesIndexed = 1,
            lastUpdated = "Ready",
            isHealthy = true,
            coverSelector = json.optString("coverSelector", "img.cover"),
            titleSelector = json.optString("titleSelector", "h1.title"),
            chapterSelector = json.optString("chapterSelector", "li.chapter")
        )
    }

    override fun getImportedBooks(repoId: String, repoName: String): List<Book> {
        return listOf(
            Book(
                id = "mixed-custom-web-${repoId.take(5)}",
                title = "The Sandboxed Scraper Saga ($repoName)",
                coverUrl = "novel-shadowmonarch",
                author = "Custom Master",
                artist = "Artistic Soul",
                genreListString = "Cyberpunk, Mystery",
                description = "Scraped directly under custom sandboxes and rate limits to simulate complete safety and anti-Cloudflare countermeasures.",
                isManga = false,
                sourceRepo = repoName,
                status = "Ongoing",
                rating = 4.82
            )
        )
    }

    override fun getImportedChapters(bookId: String): List<Chapter> {
        return listOf(
            Chapter(
                id = "${bookId}-c1",
                bookId = bookId,
                title = "Chapter 1: The Raw Socket Guild",
                number = 1.0,
                releaseDate = "Today",
                content = "We built sockets directly in binary streams. The rate limiting was set to three requests per millisecond, yet no selectors failed under the digital sun."
            )
        )
    }
}

// Sandbox rate limiter and analyzer safety class
object ScrapingSafetyEngine {
    private val hostRequests = mutableMapOf<String, Long>() // Host -> Timestamp
    
    // Rate limits requests to 1 request every 2000ms per host
    fun checkRateLimit(host: String): Boolean {
        val now = System.currentTimeMillis()
        val last = hostRequests[host] ?: 0L
        if (now - last < 2000L) {
            return false // Blocked by rate limiting
        }
        hostRequests[host] = now
        return true
    }
    
    // Safety sandbox executor that catches exceptions and reports selector failure
    fun <T> executeScrapingSandbox(block: () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
