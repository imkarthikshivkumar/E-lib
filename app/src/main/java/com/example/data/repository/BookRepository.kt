package com.example.data.repository

import com.example.data.local.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class BookRepository(private val db: AppDatabase) {

    val booksFlow: Flow<List<Book>> = db.bookDao().getAllBooksFlow().flowOn(Dispatchers.IO)
    val bookmarkedBooksFlow: Flow<List<Book>> = db.bookDao().getBookmarkedBooksFlow().flowOn(Dispatchers.IO)
    val repositoriesFlow: Flow<List<Repository>> = db.repositoryDao().getAllRepositoriesFlow().flowOn(Dispatchers.IO)
    val allStatsFlow: Flow<List<ReadingStat>> = db.statsDao().getAllStatsFlow().flowOn(Dispatchers.IO)

    fun getBookDetailFlow(id: String): Flow<Book?> = db.bookDao().getBookByIdFlow(id).flowOn(Dispatchers.IO)
    fun getChaptersFlow(bookId: String): Flow<List<Chapter>> = db.chapterDao().getChaptersForBookFlow(bookId).flowOn(Dispatchers.IO)
    fun getHighlightsFlow(bookId: String): Flow<List<BookmarkHighlight>> = db.highlightDao().getHighlightsForBookFlow(bookId).flowOn(Dispatchers.IO)

    suspend fun getBook(id: String): Book? = withContext(Dispatchers.IO) {
        db.bookDao().getBookById(id)
    }

    suspend fun toggleBookmark(bookId: String) = withContext(Dispatchers.IO) {
        val book = db.bookDao().getBookById(bookId)
        if (book != null) {
            val updated = book.copy(isBookmarked = !book.isBookmarked)
            db.bookDao().insertBook(updated)
        }
    }

    suspend fun updateCollectionCategory(bookId: String, category: String) = withContext(Dispatchers.IO) {
        db.bookDao().setCollectionCategory(bookId, category)
    }

    suspend fun updateCustomShelves(bookId: String, shelves: String) = withContext(Dispatchers.IO) {
        db.bookDao().setCustomShelves(bookId, shelves)
    }

    suspend fun saveChapterProgress(chapterId: String, progress: Float) = withContext(Dispatchers.IO) {
        val timestamp = System.currentTimeMillis()
        db.chapterDao().updateProgress(chapterId, progress, timestamp)
        
        // Track stats for progress updates
        recordReadingTime(10) // Assume a chunk of active reading logged
    }

    suspend fun addHighlight(bookId: String, chapterId: String, selectedText: String, note: String, colorHex: String, customId: String? = null) = withContext(Dispatchers.IO) {
        val highlight = BookmarkHighlight(
            id = customId ?: java.util.UUID.randomUUID().toString(),
            bookId = bookId,
            chapterId = chapterId,
            text = selectedText,
            note = note,
            colorHex = colorHex,
            timestamp = System.currentTimeMillis()
        )
        db.highlightDao().insertHighlight(highlight)
    }

    suspend fun removeHighlight(id: String) = withContext(Dispatchers.IO) {
        db.highlightDao().deleteHighlightById(id)
    }

    suspend fun installRepository(id: String) = withContext(Dispatchers.IO) {
        db.repositoryDao().updateInstallationStatus(id, true)
    }

    suspend fun removeRepository(id: String) = withContext(Dispatchers.IO) {
        db.repositoryDao().updateInstallationStatus(id, false)
    }

    suspend fun downloadChapter(chapterId: String) = withContext(Dispatchers.IO) {
        db.chapterDao().updateDownloadStatus(chapterId, true)
    }

    suspend fun deleteDownloadedChapter(chapterId: String) = withContext(Dispatchers.IO) {
        db.chapterDao().updateDownloadStatus(chapterId, false)
    }

    suspend fun recordReadingTime(seconds: Long) = withContext(Dispatchers.IO) {
        val df = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val today = df.format(Date())
        val existing = db.statsDao().getStatForDate(today)
        if (existing != null) {
            db.statsDao().insertStat(
                existing.copy(
                    activeSeconds = existing.activeSeconds + seconds,
                    pagesRead = existing.pagesRead + (if (Math.random() < 0.3) 1 else 0)
                )
            )
        } else {
            db.statsDao().insertStat(
                ReadingStat(
                    dateString = today,
                    activeSeconds = seconds,
                    pagesRead = 1
                )
            )
        }
    }

    suspend fun simulateAIChatRecommendation(bookTitle: String): String = withContext(Dispatchers.Default) {
        // Advanced high-fidelity response representing E-LIB recommendation engine:
        return@withContext """
            Based on your interest in **$bookTitle**, E-LIB Recommender suggests exploring series that share key themes:
            
            1. **The Sovereign of Martial Arts**: Perfect if you enjoy strategic high-stakes encounters and deep eastern cultivation lore with detailed world-building.
            2. **Chrono-Triggered Alchemist**: A lighter, clever take on magical theory. Ideal if you appreciate unique mechanics combined with smart slice-of-life pacing.
            3. **Solo Boundless Necromancer**: Feeds the thrill of LitRPG systems and progression style combat, where every ability must be carefully analyzed.
            
            *AI Insight:* The narrative flow in $bookTitle balances strategic depth with rich character progression, much like these recommended titles!
        """.trimIndent()
    }

    suspend fun insertRepository(repo: Repository) = withContext(Dispatchers.IO) {
        db.repositoryDao().insertRepository(repo)
    }

    suspend fun updateRepositoryHealth(id: String, isHealthy: Boolean) = withContext(Dispatchers.IO) {
        db.repositoryDao().updateHealthState(id, isHealthy)
    }

    suspend fun deleteRepository(id: String, deleteMetadata: Boolean, deleteDownloads: Boolean) = withContext(Dispatchers.IO) {
        val repos = db.repositoryDao().getAllRepositoriesFlow().first()
        val repo = repos.firstOrNull { it.id == id }
        if (repo != null) {
            db.repositoryDao().deleteRepositoryById(id)
            if (deleteMetadata) {
                val booksInRepo = db.bookDao().getBooksBySource(repo.name)
                db.bookDao().deleteBooksBySource(repo.name)
                if (deleteDownloads) {
                    for (book in booksInRepo) {
                        db.chapterDao().deleteChaptersByBook(book.id)
                    }
                }
            }
        }
    }

    suspend fun insertBooks(books: List<Book>) = withContext(Dispatchers.IO) {
        db.bookDao().insertBooks(books)
    }

    suspend fun insertChapters(chapters: List<Chapter>) = withContext(Dispatchers.IO) {
        db.chapterDao().insertChapters(chapters)
    }

    suspend fun prepopulateIfNeeded() = withContext(Dispatchers.IO) {
        val existingRepos = db.repositoryDao().getAllRepositoriesFlow().first()
        if (existingRepos.isNotEmpty()) return@withContext // Already pre-populated

        // 1. Repositories setup with initial real platforms
        val repos = listOf(
            Repository(
                id = "readnovelfull-com",
                name = "ReadNovelFull",
                version = "1.0.0",
                iconUrl = "ic_launcher",
                isInstalled = true,
                type = "Novel",
                baseUrl = "https://readnovelfull.com",
                titlesIndexed = 2,
                lastUpdated = "10 mins ago",
                isHealthy = true,
                coverSelector = ".book img",
                titleSelector = "h3.title",
                chapterSelector = ".chapter-list"
            ),
            Repository(
                id = "novelcool-com",
                name = "NovelCool",
                version = "1.0.0",
                iconUrl = "ic_launcher",
                isInstalled = true,
                type = "Mixed",
                baseUrl = "https://novelcool.com",
                titlesIndexed = 2,
                lastUpdated = "1 hour ago",
                isHealthy = true,
                coverSelector = ".book-item img",
                titleSelector = ".book-info h1",
                chapterSelector = ".chapter-item-list"
            ),
            Repository(
                id = "manhuaus-com",
                name = "ManhuaUS",
                version = "1.0.0",
                iconUrl = "ic_launcher",
                isInstalled = true,
                type = "Manga",
                baseUrl = "https://manhuaus.com",
                titlesIndexed = 3,
                lastUpdated = "Just now",
                isHealthy = true,
                coverSelector = ".manga-cover img",
                titleSelector = ".post-title h1",
                chapterSelector = ".wp-manga-chapter"
            )
        )
        db.repositoryDao().insertRepositories(repos)

        // 2. Books Setup mapping to specific sources
        val demoBooks = listOf(
            Book(
                id = "novel-swordmaster",
                title = "The Cosmic Swordmaster",
                author = "Zhang Wei",
                artist = "Lin Studio",
                coverUrl = "swordmaster",
                genreListString = "Action, Fantasy, Cultivation, Sci-Fi",
                description = "A fallen immortal cultivation emperor is reborn inside a cybernetic grid universe where ancient qi arts are treated as illegal hacks. Equipped with a digitized immortal sword soul, he must hack his way up the futuristic corporate hierarchy to reclaim his celestial throne.",
                isManga = false,
                status = "Ongoing",
                sourceRepo = "ReadNovelFull",
                rating = 4.88,
                alternativeTitles = "Cyber-Immortal Rebirth, Digital Sword Sovereign",
                isBookmarked = true,
                collectionCategory = "Reading",
                customShelvesString = "Action, Fantasy"
            ),
            Book(
                id = "novel-necromancer",
                title = "Solo Boundless Necromancer",
                author = "Min-Ji Kang",
                artist = "K-Studio",
                coverUrl = "necromancer",
                genreListString = "Action, LitRPG, Grimdark, Dark Fantasy",
                description = "When dark portals erupted on Earth, Han Jin was granted the unique hunter path of a 'Devourer.' Unlike standard hunters, Jin can literally absorb the souls of defeated mythological bosses, constructing local skeletal legions and absorbing forbidden skills to ascend a terrifying 100-floor spire.",
                isManga = false,
                status = "Ongoing",
                sourceRepo = "ReadNovelFull",
                rating = 4.79,
                alternativeTitles = "Boundless Sovereign, Solo Devourer",
                isBookmarked = true,
                collectionCategory = "Reading",
                customShelvesString = "Re-read"
            ),
            Book(
                id = "novel-alchemist",
                title = "Chrono-Triggered Alchemist",
                author = "Keisuke Sato",
                artist = "Miki Yuu",
                coverUrl = "alchemist",
                genreListString = "Isekai, Magic, Slice of Life, Comedy",
                description = "Keisuke is transmigrated into a Victorian-fantasy world as an average alchemist's apprentice. His only perk? A relic pocket watch that lets him freeze time, but ONLY inside his guild workshop. Watch him brew high-tier custom speed potions and outwit greedy nobles with time-paused craftsmanship!",
                isManga = false,
                status = "Completed",
                sourceRepo = "NovelCool",
                rating = 4.56,
                alternativeTitles = "Relic of Guild Master, Sandglass Master",
                isBookmarked = false,
                collectionCategory = "",
                customShelvesString = "Romance, Slice of Life"
            ),
            Book(
                id = "manga-cherryblossom",
                title = "Under the Cherry Blossom",
                author = "Aoi Haruka",
                artist = "Aoi Haruka",
                coverUrl = "cherryblossom",
                genreListString = "Romance, Shoujo, Drama, Historical",
                description = "Amid Kyoto's historical Meiji Restoration era, two star-crossed childhood friends meet again. One is a high-ranking crimson crest guard, and the other is a mysterious Shrine Maiden who guards a magical cherry tree that only blossoms when a major secret is told. A historical romance of whispers.",
                isManga = true,
                status = "Completed",
                sourceRepo = "NovelCool",
                rating = 4.67,
                alternativeTitles = "Sakura Secrets, Whispers under Kyoto Bloom",
                isBookmarked = false,
                collectionCategory = "",
                customShelvesString = "Romance"
            ),
            Book(
                id = "manga-windrider",
                title = "Wind Rider",
                author = "Takahashi Jun",
                artist = "Ito Takeshi",
                coverUrl = "windrider",
                genreListString = "Sports, Shounen, Drama, Webtoon",
                description = "After an unfortunate accident ends his elite street motorcycle drag racing career, Minoru is invited by a quirky high school girl to join the uphill cycling tournament. Armed with flawless aerodynamic senses developed at 200 mph, he shifts his pedals to conquer the mountain climbs.",
                isManga = true,
                status = "Ongoing",
                sourceRepo = "ManhuaUS",
                rating = 4.91,
                alternativeTitles = "Cycle Drift, Wind Breaker Redux",
                isBookmarked = true,
                collectionCategory = "Favorites",
                customShelvesString = "Action, Re-read"
            ),
            Book(
                id = "manga-martialarts",
                title = "The Sovereign of Martial Arts",
                author = "Li Wei",
                artist = "Shenzhou Art Group",
                coverUrl = "martialarts",
                genreListString = "Cultivation, Martial Arts, Rebirth, Xianxia",
                description = "Expelled from his sect due to a crippled dantian, Yang Chen finds a legendary dragon cauldron buried deep within the forbidden mountain of bones. Able to purify raw pill dust into supreme nine-grade spiritual elixirs, his path of ruthless revenge and absolute martial excellence begins.",
                isManga = true,
                status = "Ongoing",
                sourceRepo = "ManhuaUS",
                rating = 4.72,
                alternativeTitles = "Shenzhou Martial Lord, Cauldron Emperor",
                isBookmarked = false,
                collectionCategory = "Planned",
                customShelvesString = "Fantasy"
            ),
            Book(
                id = "manga-sololeveling",
                title = "Solo Leveling: Arise",
                author = "Chugong",
                artist = "DUBU",
                coverUrl = "sololeveling",
                genreListString = "Action, Fantasy, System, Adventure",
                description = "In a world where hunters must battle deadly monsters to protect mankind, Sung Jinwoo, the weakest hunter of all, is chosen by a mysterious program called 'The System' and given the unique capability to level up infinitely.",
                isManga = true,
                status = "Ongoing",
                sourceRepo = "ManhuaUS",
                rating = 4.95,
                alternativeTitles = "Na Honjama Level Up, Only I Level Up",
                isBookmarked = true,
                collectionCategory = "Reading",
                customShelvesString = "Action, System"
            )
        )
        db.bookDao().insertBooks(demoBooks)

        // 3. Populate Chapters
        val chapters = mutableListOf<Chapter>()
        
        // Novel 1: Swordmaster chapters
        chapters.add(Chapter(
            id = "ch-sword-1",
            bookId = "novel-swordmaster",
            title = "Chapter 1: Rebooting the Immortal Engine",
            number = 1.0,
            releaseDate = "June 1, 2026",
            content = """
                The hum of neon signs vibrated through the rain-soaked pavement of District 9. In the shadow of the sprawling Giga-Tower, Lu Chen sat huddled in a narrow alleyway, his metallic prosthetic arm sparking with blue residual currents.
                
                His biological eyes were closed, but his cybernetic neural interface was flooded with code. Back in the Celestial Domain, he had been the peerless Sword Sovereign, ruling over ten thousand immortal planets. But a ruthless betrayal by the Three Heavenly Emperors had shattered his divine soul, casting him down into this synthetic digital realm.
                
                "Immortal core status: 0.1% loaded," a mechanic voice chimed inside his skull. "Ancient Qi circulation detected as unverified malicious execution script. Quarantining sector..."
                
                Lu Chen sneered under his hood. "A quarantine? You dare restrict the breathing script of the Heaven-Defying Sword?"
                
                With a deliberate breath, he bypassed the secondary system firewalls. He took a long drag of the recycled air, smelling the pungent ozone and copper. In this world, they called Qi "ambient thermal data fluctuations." But to Lu Chen, those fluctuations were simply a familiar spiritual script waiting to be rewritten.
                
                He raised his organic hand. Thin grids of brilliant orange light began to trace along his fingertips, defying the cold rain. Over in the dark corners of the grid, a security drone whirred to life, its red laser lenses locking onto his location.
                
                "Warning: Unauthorized Qi cultivation code execution detected in Grid 09. Dispatching corporate enforcers..."
                
                "Let them come," Lu Chen whispered, his cybernetic eye flashing crimson. "A sword is best tempered in the fires of corporate greed."
            """.trimIndent(),
            isDownloaded = true,
            readProgress = 0.5f,
            lastReadTimestamp = System.currentTimeMillis() - 86400000
        ))
        
        chapters.add(Chapter(
            id = "ch-sword-2",
            bookId = "novel-swordmaster",
            title = "Chapter 2: Overclocking the Dantian Grid",
            number = 2.0,
            releaseDate = "June 3, 2026",
            content = """
                The corporate enforcers arrived with the silence of ghosts, their active-camo suits warping the neon reflections of the alleyway. Three of them, equipped with mono-molecular vibro-blades and heavy magnetic shields.
                
                Lu Chen remained seated, his hands resting lightly on his knees. In his mind, his destroyed spiritual dantian was being modeled as an overclocked quantum processor. He had mapped the twelve standard acupuncture meridians to the high-conductivity copper pathways of his cybernetic spine.
                
                "Subject identified. Lu Chen. Code level: Trash-tier vagrant. Execute termination order."
                
                The leading enforcer lunged forward, the vibro-blade humming with a high-frequency whistle that split the falling rain.
                
                Lu Chen's cybernetic eye computed the blade's velocity: 45 meters per second. In his past life, compared to the lightning flashes of celestial flying swords, this was slower than a crawling snail.
                
                "My body is flesh, but my soul is the Sovereign Steel," he chanted mentally.
                
                He thrust out two fingers, squeezing them directly onto the flat of the glowing vibro-blade. The impact sent a heavy sonic shockwave through his copper joints, but his grip was iron.
                
                *Clang!*
                
                The enforcer's optical HUD flashed wild warning colors. "Warning: Structural integrity of blade compromised by 90%! High-voltage bio-electric current backflowing!"
                
                "Bypassing your motherboard's defensive arrays is child's play," Lu Chen smiled coldly. With a sudden jerk, he channeled his cyber-cultivated Qi directly through the hilt, cooking the enforcer's neural link in a microsecond.
                
                The soldier collapsed with a dull thud.
                
                "One down," Lu Chen muttered as he stood up, the rain washing the corporate oil off his hands. "Your hardware is expensive, but your spiritual cultivation is lacking."
            """.trimIndent(),
            isDownloaded = true,
            readProgress = 0f
        ))

        // Novel 2: Chrono Alchemist chapters
        chapters.add(Chapter(
            id = "ch-alc-1",
            bookId = "novel-alchemist",
            title = "Chapter 1: The Hourglass Workshop",
            number = 1.0,
            releaseDate = "May 20, 2026",
            content = """
                "Just clean the brass beakers, Keisuke," Master Alaric had said before heading to the tavern. "And do NOT touch the blue glass cabinet."
                
                Keisuke Sato, currently nineteen and still coming to terms with being reborn as a medieval orphan in a flat-cap and suspenders, sighed and picked up his polishing rag. The Alchemists' Guild of Oakhaven smelled eternal of sulfur, boiled cabbage, and damp floorboards.
                
                As he scrubbed the copper alembic, his hand brushed against the tarnished pocket watch hanging from his chest. It was the only item he had brought with him from the modern world.
                
                Suddenly, a massive boom erupted from the street outside. A runaway carriage loaded with cargo was careening directly toward the shop front!
                
                Keisuke panicked. His hand clenched tightly onto the pocket watch.
                
                *Tick-clack.*
                
                A profound, suffocating silence fell over the workshop. The sound of rain on the window vanished. Droplets of water suspended themselves in mid-air right outside the broken doorframe. The runaway horses stood frozen on two hind legs, their wooden carriage tilted at a terrifying 45-degree angle.
                
                "Wait... what?" Keisuke blinked, walking up to the door. He tried to step outside onto the street, but an invisible, marshmallow-like barrier pushed him back.
                
                He looked around the room. Everything inside the workshop was perfectly responsive. He picked up a beaker; it moved. He stirred a cauldron; the liquid swirled.
                
                He checked the pocket watch. The clock hand was vibrating furiously.
                
                "Time freeze? But only inside my workshop?!"
                
                A slow, mischievous smirk crept onto his face. If time was frozen, he could take all the time in the world to brew! Master Alaric was always complaining about how Keisuke's potion distillation was too slow. Now, he had infinite hours to stir the perfect speed-enhancing draft!
            """.trimIndent(),
            isDownloaded = false,
            readProgress = 0.9f
        ))

        // Novel 3: Necromancer Chapters
        chapters.add(Chapter(
            id = "ch-necr-1",
            bookId = "novel-necromancer",
            title = "Chapter 1: Devouring the Boss",
            number = 1.0,
            releaseDate = "June 2, 2026",
            content = """
                [Dungeon Alert: You have entered the Level 15 Crypt of the Iron Lich.]
                [Class Ability 'Soul Devour' is active. Defeated monster souls will join your grid.]
                
                Jin tightened his grip on his iron shield. Around him, the stone dungeon chamber was littered with skeletal debris and glowing toxic fungi.
                
                "Guh... a mere E-rank hunter wants my soul?" The Iron Lich laughed, its hollow eye sockets burning with green spectral flames. It raised a staff of bone, directing five giant iron spikes directly toward Jin's heart.
                
                Jin focused his mana. In the E-lib LitRPG interface, his stats were balanced heavily toward agility. He lunged sideways, the heavy iron spikes embedding themselves into the stone wall behind him with deafening explosions.
                
                He slid under the Lich's floating cloak. His short-sword, coated in sacred silver holy water, slashed upward!
                
                *Screeech!*
                
                The Lich screamed as its skeletal core cracked. Before it could summon an undead wall, Jin activated his ultimate: "Sovereign Grip!"
                
                A giant, spectral hand of absolute darkness erupted from Jin's shadow, clenching around the Lich's skull.
                
                [Target HP is below 10%. Activating Devour...]
                [Error: Lich soul is resisting! High-density demonic feedback detected!]
                
                Jin spit out a mouthful of blood, his teeth gritted. "Absorb... EVERYTHING!"
                
                With a final roar, he yanked the green soul out of the Lich. The bones collapsed into hollow ash, and a stream of brilliant jade spiritual particles rushed into Jin's chest.
                
                [Devour Success!]
                [You have acquired Class Skill: 'Iron Bone Guard' (Rank D)]
                [You have acquired Lich Minion: 'Skeletal Scribe' (Level 12)]
                
                "Now," Jin panted, leaning against the altar as his broken ribs began to knit together under the green energy glow. "Let's see who is the boss of this dungeon."
            """.trimIndent(),
            isDownloaded = true,
            readProgress = 0f
        ))

        // Manga 1: Wind Rider Chapters (Webtoon vertical columns image urls)
        chapters.add(Chapter(
            id = "ch-wind-1",
            bookId = "manga-windrider",
            title = "Chapter 1: The Fast and the Pedaled",
            number = 1.0,
            releaseDate = "June 4, 2026",
            content = "https://picsum.photos/seed/wind_p1/600/1000|https://picsum.photos/seed/wind_p2/600/1000|https://picsum.photos/seed/wind_p3/600/1000|https://picsum.photos/seed/wind_p4/600/1000",
            isDownloaded = true,
            readProgress = 0.2f
        ))

        // Manga 2: Cherry Blossom
        chapters.add(Chapter(
            id = "ch-cherry-1",
            bookId = "manga-cherryblossom",
            title = "Chapter 1: Crimson Crest and Sacred Whispers",
            number = 1.0,
            releaseDate = "May 10, 2026",
            content = "https://picsum.photos/seed/cherry_p1/600/900|https://picsum.photos/seed/cherry_p2/600/900|https://picsum.photos/seed/cherry_p3/600/900",
            isDownloaded = false,
            readProgress = 0f
        ))

        // Manga 3: Sovereign of Martial Arts
        chapters.add(Chapter(
            id = "ch-ma-1",
            bookId = "manga-martialarts",
            title = "Chapter 1: The Dragon cauldron rises",
            number = 1.0,
            releaseDate = "June 5, 2026",
            content = "https://picsum.photos/seed/ma_p1/600/900|https://picsum.photos/seed/ma_p2/600/900|https://picsum.photos/seed/ma_p3/600/900|https://picsum.photos/seed/ma_p4/600/900",
            isDownloaded = false,
            readProgress = 0f
        ))

        // Manga 4: Solo Leveling chapters
        chapters.add(Chapter(
            id = "ch-sololeveling-1",
            bookId = "manga-sololeveling",
            title = "Chapter 1: The Weakest Hunter of All Mankind",
            number = 1.0,
            releaseDate = "June 6, 2026",
            content = "https://picsum.photos/seed/sl_p1/600/1000|https://picsum.photos/seed/sl_p2/600/1000|https://picsum.photos/seed/sl_p3/600/1000|https://picsum.photos/seed/sl_p4/600/1000",
            isDownloaded = true,
            readProgress = 1.0f
        ))

        chapters.add(Chapter(
            id = "ch-sololeveling-142",
            bookId = "manga-sololeveling",
            title = "Chapter 142: Shadow Soldiers, Rise!",
            number = 142.0,
            releaseDate = "June 7, 2026",
            content = "https://picsum.photos/seed/sl_142_p1/600/1000|https://picsum.photos/seed/sl_142_p2/600/1000|https://picsum.photos/seed/sl_142_p3/600/1000",
            isDownloaded = true,
            readProgress = 0.0f
        ))

        db.chapterDao().insertChapters(chapters)

        // 4. Prepopulate Stats
        val stats = listOf(
            ReadingStat("2026-06-03", 2400L, 12, 1),
            ReadingStat("2026-06-04", 1800L, 8, 0),
            ReadingStat("2026-06-05", 3100L, 15, 0),
            ReadingStat("2026-06-06", 4200L, 22, 1)
        )
        for (st in stats) {
            db.statsDao().insertStat(st)
        }
    }

    suspend fun ensureFrogPrinceSeeded() = withContext(Dispatchers.IO) {
        val existingBook = db.bookDao().getBookById("novel-frogprince")
        if (existingBook == null) {
            val frogBook = Book(
                id = "novel-frogprince",
                title = "The Frog-Prince",
                author = "Brothers Grimm",
                artist = "Traditional Art",
                coverUrl = "frogprince",
                genreListString = "Classic, Fairy Tale, Magic",
                description = "The classic fairy tale of a young princess whose golden ball falls into a deep spring. A friendly frog retrieves it in exchange for her friendship and a place at her golden plate and bed.",
                isManga = false,
                status = "Completed",
                sourceRepo = "ReadNovelFull",
                rating = 4.90,
                alternativeTitles = "The Frog Prince, Iron Henry",
                isBookmarked = true,
                collectionCategory = "Reading",
                customShelvesString = "Classics"
            )
            db.bookDao().insertBook(frogBook)

            val frogChapters = listOf(
                Chapter(
                    id = "ch-frog-1",
                    bookId = "novel-frogprince",
                    title = "Chapter 1: The Golden Ball",
                    number = 1.0,
                    releaseDate = "June 7, 2026",
                    content = """
                        One fine evening a young princess put on her bonnet and clogs, and went out to take a walk by herself in a wood; and when she came to a cool spring of water, that rose in the midst of it, she sat herself down to rest a while. Now she had a golden ball in her hand, which was her favourite plaything; and she was always tossing it up into the air, and catching it again as it fell. After a time she threw it up so high that she missed catching it as it fell; and the ball bounded away, and rolled along upon the ground, till at last it fell down into the spring. The princess looked into the spring after her ball, but it was very deep, so deep that she could not see the bottom of it. Then she began to bewail her loss, and said, 'Alas! if I could only get my ball again, I would give all my fine clothes and jewels, and everything that I have in the world.'

                        Whilst she was speaking, a frog put its head out of the water, and said, 'Princess, why do you weep so bitterly?' 'Alas!' said she, 'what can you do for me, you nasty frog? My golden ball has fallen into the spring.' The frog said, 'I want not your pearls, and jewels, and fine clothes; but if you will love me, and let me live with you, and eat from your golden plate, and sleep upon your bed, I will bring you your ball again.' 'What nonsense,' thought the princess, 'this silly frog is talking! He can never get out of the spring to associate with me, though he may be able to find my ball; however, I will tell him he shall have what he wants.' So she said to the frog, 'Well, if you will bring me my ball, I will love you, and do all you ask.'

                        Then the frog put his head under the water, and dived down; and after a while he rose again with the ball in his mouth, and threw it on the edge of the spring.
                    """.trimIndent(),
                    isDownloaded = true,
                    readProgress = 0f
                ),
                Chapter(
                    id = "ch-frog-2",
                    bookId = "novel-frogprince",
                    title = "Chapter 2: The Promise Kept",
                    number = 2.0,
                    releaseDate = "June 7, 2026",
                    content = """
                        As soon as the princess saw her plaything, she ran to pick it up, and was so overjoyed to have it in her hand again, that she never thought of the frog, but ran home with it as fast as she could. The frog called after her, 'Stay, princess, and take me with you as you said,' but she did not stop to hear a word.

                        The next day, just as the princess had sat down to dinner, she heard a strange noise—tap, tap-tap, tap—coming up the marble staircase: and then there was a gentle knock at the door, and a voice cried, 'Open the door, my princess dear, Open the door to thy true love here!' She ran to the door and opened it, and there she saw the frog, whom she had quite forgotten. At this sight she was sadly frightened, and shutting the door as fast as she could came back to her seat, looking quite pale and trembling.

                        The king, her father, seeing that something had frightened her, asked her what was the matter. 'There is a nasty frog,' said she, 'at the door, who lifted my golden ball for me out of the spring this morning on my promising that he should live with me; and now he is come to the door, and wants me to let him in.' While she was speaking the frog knocked again at the door, and cried:

                        'Open the door, my princess dear, Open the door to thy true love here! And mind the words that thou and I said, By the fountain cool, in the greenwood shade.'

                        Then the king said to the princess, 'As you have made a promise you must keep it; so go and let him in.' She did as she was bid, and the frog hopped into the room, and then straight on to the table where they were dining.
                    """.trimIndent(),
                    isDownloaded = true,
                    readProgress = 0f
                )
            )
            db.chapterDao().insertChapters(frogChapters)
        }
    }
}
