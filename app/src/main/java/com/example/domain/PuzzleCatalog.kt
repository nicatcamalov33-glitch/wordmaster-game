package com.example.domain

/**
 * Curated catalogs for Word Detective, Word Master crosswords (every crossing verified),
 * achievements, and monetization-ready storefront preview items.
 */
object PuzzleCatalog {

    const val PACK_STANDARD = "standard"

    val allDetectivePuzzles: List<DetectivePuzzle> = listOf(
        // --- STANDARD PACK (Free, 20 escalating levels) ---
        DetectivePuzzle("det_01", 1, "SPARK", PACK_STANDARD, DetectiveDifficulty.NOVICE,
            "A tiny bright particle thrown off by fire or electricity.", "Energy & Light", "Flash / Ember"),
        DetectivePuzzle("det_02", 2, "CORAL", PACK_STANDARD, DetectiveDifficulty.NOVICE,
            "Vibrant stony reef structure built by tiny sea organisms.", "Ocean Life", "Reef polyp"),
        DetectivePuzzle("det_03", 3, "COMET", PACK_STANDARD, DetectiveDifficulty.NOVICE,
            "An icy space traveler that grows a glowing tail near the sun.", "Astronomy", "Shooting body"),
        DetectivePuzzle("det_04", 4, "PRISM", PACK_STANDARD, DetectiveDifficulty.NOVICE,
            "A transparent geometric block that splits white light into rainbows.", "Optics", "Refracting glass"),
        DetectivePuzzle("det_05", 5, "AMBER", PACK_STANDARD, DetectiveDifficulty.NOVICE,
            "Golden fossilized tree resin sometimes preserving ancient insects.", "Geology", "Warm honey gem"),
        DetectivePuzzle("det_06", 6, "LANTERN", PACK_STANDARD, DetectiveDifficulty.SCHOLAR,
            "A portable lamp encased in glass to shield its flame from wind.", "Exploration", "Beacon / Lamp"),
        DetectivePuzzle("det_07", 7, "COMPASS", PACK_STANDARD, DetectiveDifficulty.SCHOLAR,
            "A magnetic instrument whose needle guides navigators north.", "Navigation", "Wayfinder"),
        DetectivePuzzle("det_08", 8, "HORIZON", PACK_STANDARD, DetectiveDifficulty.SCHOLAR,
            "The distant line where the earth's surface appears to meet the sky.", "Geography", "Skyline / Rim"),
        DetectivePuzzle("det_09", 9, "GLACIER", PACK_STANDARD, DetectiveDifficulty.SCHOLAR,
            "A massive slow-moving river of compacted ice carving mountain valleys.", "Earth Science", "Ice sheet"),
        DetectivePuzzle("det_10", 10, "MIRAGE", PACK_STANDARD, DetectiveDifficulty.SCHOLAR,
            "An optical illusion of shimmering water caused by heated desert air.", "Optics", "Illusion / Phantom"),
        DetectivePuzzle("det_11", 11, "ECLIPSE", PACK_STANDARD, DetectiveDifficulty.MASTER,
            "A celestial event where one astronomical body casts its shadow over another.", "Astronomy", "Occultation"),
        DetectivePuzzle("det_12", 12, "CIPHER", PACK_STANDARD, DetectiveDifficulty.MASTER,
            "A secret method of transforming readable text into coded symbols.", "Cryptography", "Secret code"),
        DetectivePuzzle("det_13", 13, "CATALYST", PACK_STANDARD, DetectiveDifficulty.MASTER,
            "Something that accelerates a chemical reaction or sparks rapid change.", "Chemistry", "Accelerator"),
        DetectivePuzzle("det_14", 14, "CITADEL", PACK_STANDARD, DetectiveDifficulty.MASTER,
            "A commanding fortress built on high ground to protect a city.", "Architecture", "Stronghold"),
        DetectivePuzzle("det_15", 15, "ALCHEMY", PACK_STANDARD, DetectiveDifficulty.MASTER,
            "A medieval precursor to chemistry famous for attempting to turn lead into gold.", "History", "Transmutation"),
        DetectivePuzzle("det_16", 16, "SOLSTICE", PACK_STANDARD, DetectiveDifficulty.GRANDMASTER,
            "Either of the two days each year when the sun reaches its highest or lowest arc.", "Astronomy", "Seasonal peak"),
        DetectivePuzzle("det_17", 17, "PARADOX", PACK_STANDARD, DetectiveDifficulty.GRANDMASTER,
            "A seemingly self-contradictory statement that reveals a deeper truth.", "Logic & Philosophy", "Irony / Enigma"),
        DetectivePuzzle("det_18", 18, "LABYRINTH", PACK_STANDARD, DetectiveDifficulty.GRANDMASTER,
            "An intricate network of winding passages designed to perplex travelers.", "Mythology", "Complex maze"),
        DetectivePuzzle("det_19", 19, "OBSIDIAN", PACK_STANDARD, DetectiveDifficulty.GRANDMASTER,
            "Razor-sharp, jet-black volcanic glass formed from rapidly cooled lava.", "Geology", "Volcanic glass"),
        DetectivePuzzle("det_20", 20, "EQUINOX", PACK_STANDARD, DetectiveDifficulty.GRANDMASTER,
            "The moment when day and night share nearly equal length across Earth.", "Astronomy", "Equal night"),

        // --- PREMIUM PACK: LITERARY CLASSICS ---
        DetectivePuzzle("lit_01", 1, "SONNET", StoreSkus.PACK_LITERARY, DetectiveDifficulty.SCHOLAR,
            "A classic fourteen-line poetic form governed by a strict rhyme scheme.", "Poetry", "Lyric poem"),
        DetectivePuzzle("lit_02", 2, "ODYSSEY", StoreSkus.PACK_LITERARY, DetectiveDifficulty.SCHOLAR,
            "A long, wandering epic voyage packed with trials and discoveries.", "Epic Fiction", "Grand journey"),
        DetectivePuzzle("lit_03", 3, "PROLOGUE", StoreSkus.PACK_LITERARY, DetectiveDifficulty.MASTER,
            "An introductory scene or chapter setting context before a story opens.", "Story Structure", "Prelude"),
        DetectivePuzzle("lit_04", 4, "METAPHOR", StoreSkus.PACK_LITERARY, DetectiveDifficulty.MASTER,
            "A figure of speech describing one thing as if it were literally another.", "Rhetoric", "Symbolic image"),
        DetectivePuzzle("lit_05", 5, "ALLEGORY", StoreSkus.PACK_LITERARY, DetectiveDifficulty.GRANDMASTER,
            "A narrative whose characters and events symbolize hidden moral truths.", "Literary Device", "Extended fable"),
        DetectivePuzzle("lit_06", 6, "ELEGY", StoreSkus.PACK_LITERARY, DetectiveDifficulty.MASTER,
            "A mournful, reflective poem written to honor someone who has passed.", "Poetry", "Lament"),
        DetectivePuzzle("lit_07", 7, "MEMOIR", StoreSkus.PACK_LITERARY, DetectiveDifficulty.NOVICE,
            "A personal historical account crafted from the author's own memories.", "Nonfiction", "Chronicle"),
        DetectivePuzzle("lit_08", 8, "SATIRE", StoreSkus.PACK_LITERARY, DetectiveDifficulty.SCHOLAR,
            "Sharp humor and irony deployed to critique folly or society.", "Genre", "Witty critique"),

        // --- PREMIUM PACK: RARE LEXICON ---
        DetectivePuzzle("rare_01", 1, "ZEPHYR", StoreSkus.PACK_RARE_LEXICON, DetectiveDifficulty.MASTER,
            "A soft, gentle breeze blowing from the west.", "Rare Nature", "Mild wind"),
        DetectivePuzzle("rare_02", 2, "HALCYON", StoreSkus.PACK_RARE_LEXICON, DetectiveDifficulty.GRANDMASTER,
            "Denoting a golden period of time that was idyllically peaceful and happy.", "Classical", "Serene / Tranquil"),
        DetectivePuzzle("rare_03", 3, "CHIMERA", StoreSkus.PACK_RARE_LEXICON, DetectiveDifficulty.MASTER,
            "A mythical hybrid creature, or a dazzling yet impossible dream.", "Mythology", "Illusion / Hybrid"),
        DetectivePuzzle("rare_04", 4, "AZIMUTH", StoreSkus.PACK_RARE_LEXICON, DetectiveDifficulty.GRANDMASTER,
            "A horizontal compass angle measured clockwise from true north.", "Astrophysics", "Bearing angle"),
        DetectivePuzzle("rare_05", 5, "ETHEREAL", StoreSkus.PACK_RARE_LEXICON, DetectiveDifficulty.GRANDMASTER,
            "Extremely delicate, airy, and luminous — too light for this world.", "Aesthetics", "Celestial"),
        DetectivePuzzle("rare_06", 6, "NADIR", StoreSkus.PACK_RARE_LEXICON, DetectiveDifficulty.MASTER,
            "The lowest point on the celestial sphere, or the bottom of fortune.", "Astronomy", "Lowest point"),
        DetectivePuzzle("rare_07", 7, "LUMINARY", StoreSkus.PACK_RARE_LEXICON, DetectiveDifficulty.GRANDMASTER,
            "A celestial body giving light, or a person who inspires a whole field.", "Vocabulary", "Guiding star"),
        DetectivePuzzle("rare_08", 8, "AEGIS", StoreSkus.PACK_RARE_LEXICON, DetectiveDifficulty.MASTER,
            "Mythic shield symbolizing protection, backing, or authoritative support.", "Mythology", "Patronage / Shield")
    )

    val allCrosswordPuzzles: List<CrosswordPuzzle> = listOf(
        // --- EASY 5x5 ---
        CrosswordPuzzle(
            id = "cw_easy_1",
            title = "Solar Pulse",
            packId = PACK_STANDARD,
            difficulty = CrosswordDifficulty.EASY,
            rows = 5,
            cols = 5,
            words = listOf(
                CrosswordWord(1, "SPARS", "Practices boxing moves or ship masts", 0, 0, CrosswordDirection.ACROSS),
                CrosswordWord(1, "STAGE", "Elevated platform for live performers", 0, 0, CrosswordDirection.DOWN),
                CrosswordWord(2, "AGENT", "Representative or undercover operative", 0, 2, CrosswordDirection.DOWN),
                CrosswordWord(3, "SATIN", "Smooth, glossy woven fabric", 0, 4, CrosswordDirection.DOWN),
                CrosswordWord(4, "ALERT", "Quick to notice danger; wide awake", 2, 0, CrosswordDirection.ACROSS),
                CrosswordWord(5, "EATEN", "Consumed completely at dinner", 4, 0, CrosswordDirection.ACROSS)
            )
        ),
        CrosswordPuzzle(
            id = "cw_easy_2",
            title = "Ocean Crest",
            packId = PACK_STANDARD,
            difficulty = CrosswordDifficulty.EASY,
            rows = 5,
            cols = 5,
            words = listOf(
                CrosswordWord(1, "CREST", "Foaming top ridge of an ocean wave", 0, 0, CrosswordDirection.ACROSS),
                CrosswordWord(1, "CORAL", "Colorful reef-building marine skeleton", 0, 0, CrosswordDirection.DOWN),
                CrosswordWord(2, "EVENT", "Scheduled happening or tournament match", 0, 2, CrosswordDirection.DOWN),
                CrosswordWord(3, "TASTE", "Sense flavor or personal aesthetic flair", 0, 4, CrosswordDirection.DOWN),
                CrosswordWord(4, "REEDS", "Tall slender grasses along marshes", 2, 0, CrosswordDirection.ACROSS),
                CrosswordWord(5, "LATHE", "Spinning workshop tool for shaping wood", 4, 0, CrosswordDirection.ACROSS)
            )
        ),
        CrosswordPuzzle(
            id = "cw_easy_3",
            title = "Ember Stage",
            packId = PACK_STANDARD,
            difficulty = CrosswordDifficulty.EASY,
            rows = 5,
            cols = 5,
            words = listOf(
                CrosswordWord(1, "FLAME", "Dancing glowing tongue of fire", 0, 0, CrosswordDirection.ACROSS),
                CrosswordWord(1, "FROST", "Crystalline dew frozen overnight", 0, 0, CrosswordDirection.DOWN),
                CrosswordWord(2, "ALERT", "Notification ping or watchful state", 0, 2, CrosswordDirection.DOWN),
                CrosswordWord(3, "ELATE", "Fill with triumphant joy", 0, 4, CrosswordDirection.DOWN),
                CrosswordWord(4, "OPERA", "Grand drama performed in classical song", 2, 0, CrosswordDirection.ACROSS),
                CrosswordWord(5, "TITLE", "Name of a book or championship belt", 4, 0, CrosswordDirection.ACROSS)
            )
        ),

        // --- MEDIUM 7x7 ---
        CrosswordPuzzle(
            id = "cw_med_1",
            title = "Lantern Studio",
            packId = PACK_STANDARD,
            difficulty = CrosswordDifficulty.MEDIUM,
            rows = 7,
            cols = 7,
            words = listOf(
                CrosswordWord(1, "LANTERN", "Glass-shielded portable lamp", 0, 0, CrosswordDirection.ACROSS),
                CrosswordWord(1, "LAVA", "Molten rock erupting from a crater", 0, 0, CrosswordDirection.DOWN),
                CrosswordWord(2, "NEAT", "Tidy, crisp, and well organized", 0, 2, CrosswordDirection.DOWN),
                CrosswordWord(3, "EARS", "Organs tuned to catch every melody", 0, 4, CrosswordDirection.DOWN),
                CrosswordWord(4, "NETS", "Woven mesh used by tennis or fishers", 0, 6, CrosswordDirection.DOWN),
                CrosswordWord(5, "ARTISTS", "Painters, sculptors, and creators", 3, 0, CrosswordDirection.ACROSS),
                CrosswordWord(6, "ROSE", "Fragrant thorny crimson bloom", 3, 1, CrosswordDirection.DOWN),
                CrosswordWord(7, "IDEA", "Sudden spark of inspiration", 3, 3, CrosswordDirection.DOWN),
                CrosswordWord(8, "TORN", "Ripped apart or split between choices", 3, 5, CrosswordDirection.DOWN),
                CrosswordWord(9, "REMAINS", "What endures after everything passes", 6, 0, CrosswordDirection.ACROSS)
            )
        ),
        CrosswordPuzzle(
            id = "cw_med_2",
            title = "Amber Horizon",
            packId = PACK_STANDARD,
            difficulty = CrosswordDifficulty.MEDIUM,
            rows = 7,
            cols = 7,
            words = listOf(
                CrosswordWord(1, "CHAPTER", "Numbered division of a novel", 0, 0, CrosswordDirection.ACROSS),
                CrosswordWord(1, "CAPS", "Bottle lids or uppercase letters", 0, 0, CrosswordDirection.DOWN),
                CrosswordWord(2, "AJAR", "Door left slightly open", 0, 2, CrosswordDirection.DOWN),
                CrosswordWord(3, "TUBA", "Largest deep-voiced brass instrument", 0, 4, CrosswordDirection.DOWN),
                CrosswordWord(4, "RAYS", "Slender beams of morning sunlight", 0, 6, CrosswordDirection.DOWN),
                CrosswordWord(5, "STREAMS", "Narrow flowing mountain brooks", 3, 0, CrosswordDirection.ACROSS),
                CrosswordWord(6, "TUNA", "Fast-swimming ocean game fish", 3, 1, CrosswordDirection.DOWN),
                CrosswordWord(7, "EAST", "Direction of every sunrise", 3, 3, CrosswordDirection.DOWN),
                CrosswordWord(8, "MOOR", "High open heather-covered land", 3, 5, CrosswordDirection.DOWN),
                CrosswordWord(9, "LANTERN", "Guiding light carried on night trails", 6, 0, CrosswordDirection.ACROSS)
            )
        ),
        CrosswordPuzzle(
            id = "cw_med_3",
            title = "Crystal Vault",
            packId = PACK_STANDARD,
            difficulty = CrosswordDifficulty.MEDIUM,
            rows = 7,
            cols = 7,
            words = listOf(
                CrosswordWord(1, "CRYSTAL", "Faceted mineral with symmetric faces", 0, 0, CrosswordDirection.ACROSS),
                CrosswordWord(1, "CRAG", "Steep rugged cliff rock face", 0, 0, CrosswordDirection.DOWN),
                CrosswordWord(2, "YEAR", "Full orbital trip around the sun", 0, 2, CrosswordDirection.DOWN),
                CrosswordWord(3, "TIDE", "Ocean rise and fall driven by the moon", 0, 4, CrosswordDirection.DOWN),
                CrosswordWord(4, "LENS", "Curved glass focusing a camera beam", 0, 6, CrosswordDirection.DOWN),
                CrosswordWord(5, "GARDENS", "Cultivated sanctuaries of bloom", 3, 0, CrosswordDirection.ACROSS),
                CrosswordWord(6, "AURA", "Distinctive glowing atmosphere", 3, 1, CrosswordDirection.DOWN),
                CrosswordWord(7, "DAWN", "First pale blush of morning light", 3, 3, CrosswordDirection.DOWN),
                CrosswordWord(8, "NODE", "Connection junction in a network", 3, 5, CrosswordDirection.DOWN),
                CrosswordWord(9, "PAINTER", "Artist working with brush and palette", 6, 0, CrosswordDirection.ACROSS)
            )
        ),

        // --- HARD 9x9 ---
        CrosswordPuzzle(
            id = "cw_hard_1",
            title = "Grand Citadel",
            packId = PACK_STANDARD,
            difficulty = CrosswordDifficulty.HARD,
            rows = 9,
            cols = 9,
            words = listOf(
                CrosswordWord(1, "DISCOVERY", "Breakthrough finding of something new", 0, 0, CrosswordDirection.ACROSS),
                CrosswordWord(1, "DRIFT", "Float slowly along a current", 0, 0, CrosswordDirection.DOWN),
                CrosswordWord(2, "SCUBA", "Underwater breathing gear acronym", 0, 2, CrosswordDirection.DOWN),
                CrosswordWord(3, "OLIVE", "Mediterranean tree yielding green oil", 0, 4, CrosswordDirection.DOWN),
                CrosswordWord(4, "EAGLE", "Majestic high-soaring bird of prey", 0, 6, CrosswordDirection.DOWN),
                CrosswordWord(5, "YARDS", "Units of three feet each", 0, 8, CrosswordDirection.DOWN),
                CrosswordWord(6, "TRAVELERS", "Voyagers exploring distant lands", 4, 0, CrosswordDirection.ACROSS),
                CrosswordWord(7, "RIVER", "Wide natural waterway to the sea", 4, 1, CrosswordDirection.DOWN),
                CrosswordWord(8, "VOUCH", "Guarantee or speak up for integrity", 4, 3, CrosswordDirection.DOWN),
                CrosswordWord(9, "LIGHT", "Fastest traveler in the universe", 4, 5, CrosswordDirection.DOWN),
                CrosswordWord(10, "RELIC", "Artifact surviving from ancient times", 4, 7, CrosswordDirection.DOWN),
                CrosswordWord(11, "ARCHITECT", "Master designer of buildings", 8, 0, CrosswordDirection.ACROSS)
            )
        ),
        CrosswordPuzzle(
            id = "cw_hard_2",
            title = "Starlight Overture",
            packId = PACK_STANDARD,
            difficulty = CrosswordDifficulty.HARD,
            rows = 9,
            cols = 9,
            words = listOf(
                CrosswordWord(1, "ADVENTURE", "Bold exciting expedition into the unknown", 0, 0, CrosswordDirection.ACROSS),
                CrosswordWord(1, "ATLAS", "Bound collection of world maps", 0, 0, CrosswordDirection.DOWN),
                CrosswordWord(2, "VISTA", "Sweeping panoramic scenic view", 0, 2, CrosswordDirection.DOWN),
                CrosswordWord(3, "NOVEL", "Long fictional book or brand-new idea", 0, 4, CrosswordDirection.DOWN),
                CrosswordWord(4, "USING", "Putting a tool or skill to work", 0, 6, CrosswordDirection.DOWN),
                CrosswordWord(5, "EVENT", "Major occasion on a calendar", 0, 8, CrosswordDirection.DOWN),
                CrosswordWord(6, "STARLIGHT", "Soft glow from distant suns at night", 4, 0, CrosswordDirection.ACROSS),
                CrosswordWord(7, "TIGER", "Striped apex feline of Asia", 4, 1, CrosswordDirection.DOWN),
                CrosswordWord(8, "REACH", "Extend an arm to grasp a goal", 4, 3, CrosswordDirection.DOWN),
                CrosswordWord(9, "IDEAS", "Creative concepts in a brainstorm", 4, 5, CrosswordDirection.DOWN),
                CrosswordWord(10, "HONOR", "High respect and noble integrity", 4, 7, CrosswordDirection.DOWN),
                CrosswordWord(11, "ORCHESTRA", "Full symphonic ensemble of musicians", 8, 0, CrosswordDirection.ACROSS)
            )
        ),

        // --- PREMIUM PACK: SCI-FI & TECH CROSSWORDS ---
        CrosswordPuzzle(
            id = "cw_scifi_1",
            title = "Orbit Core",
            packId = StoreSkus.PACK_SCIFI_CROSSWORD,
            difficulty = CrosswordDifficulty.EASY,
            rows = 5,
            cols = 5,
            words = listOf(
                CrosswordWord(1, "SHOAL", "Shallow sandbank or school of fish", 0, 0, CrosswordDirection.ACROSS),
                CrosswordWord(1, "SOLAR", "Powered by radiation from the sun", 0, 0, CrosswordDirection.DOWN),
                CrosswordWord(2, "ORBIT", "Curved gravity path around a planet", 0, 2, CrosswordDirection.DOWN),
                CrosswordWord(3, "LASER", "Focused coherent beam of light", 0, 4, CrosswordDirection.DOWN),
                CrosswordWord(4, "LOBES", "Rounded sections of brain or ear", 2, 0, CrosswordDirection.ACROSS),
                CrosswordWord(5, "ROTOR", "Spinning turbine hub or blade assembly", 4, 0, CrosswordDirection.ACROSS)
            )
        ),
        CrosswordPuzzle(
            id = "cw_scifi_2",
            title = "Quantum Grid",
            packId = StoreSkus.PACK_SCIFI_CROSSWORD,
            difficulty = CrosswordDifficulty.MEDIUM,
            rows = 7,
            cols = 7,
            words = listOf(
                CrosswordWord(1, "DIGITAL", "Encoded in crisp binary ones and zeros", 0, 0, CrosswordDirection.ACROSS),
                CrosswordWord(1, "DOOR", "Airlock hatch or room entryway", 0, 0, CrosswordDirection.DOWN),
                CrosswordWord(2, "GALA", "Festive celebration banquet", 0, 2, CrosswordDirection.DOWN),
                CrosswordWord(3, "TEST", "Lab verification experiment", 0, 4, CrosswordDirection.DOWN),
                CrosswordWord(4, "LAIR", "Hidden command bunker or den", 0, 6, CrosswordDirection.DOWN),
                CrosswordWord(5, "REACTOR", "Core chamber generating fusion power", 3, 0, CrosswordDirection.ACROSS),
                CrosswordWord(6, "EDGE", "Cutting frontier or polygon border", 3, 1, CrosswordDirection.DOWN),
                CrosswordWord(7, "CAST", "Project a beam or mold metal", 3, 3, CrosswordDirection.DOWN),
                CrosswordWord(8, "ONTO", "Moving atop a target surface", 3, 5, CrosswordDirection.DOWN),
                CrosswordWord(9, "NEUTRON", "Uncharged subatomic core particle", 6, 0, CrosswordDirection.ACROSS)
            )
        ),
        CrosswordPuzzle(
            id = "cw_scifi_3",
            title = "Starship Deck",
            packId = StoreSkus.PACK_SCIFI_CROSSWORD,
            difficulty = CrosswordDifficulty.MEDIUM,
            rows = 7,
            cols = 7,
            words = listOf(
                CrosswordWord(1, "ANDROID", "Humanoid robot or mobile OS", 0, 0, CrosswordDirection.ACROSS),
                CrosswordWord(1, "ARCS", "Glowing electric plasma curves", 0, 0, CrosswordDirection.DOWN),
                CrosswordWord(2, "DAWN", "Orbital sunrise over a horizon", 0, 2, CrosswordDirection.DOWN),
                CrosswordWord(3, "ONTO", "Docked firmly upon a pad", 0, 4, CrosswordDirection.DOWN),
                CrosswordWord(4, "DENS", "Cozy sheltered habitats", 0, 6, CrosswordDirection.DOWN),
                CrosswordWord(5, "SENSORS", "Instruments scanning deep space", 3, 0, CrosswordDirection.ACROSS),
                CrosswordWord(6, "EASE", "Effortless zero-gravity glide", 3, 1, CrosswordDirection.DOWN),
                CrosswordWord(7, "SLOT", "Modular card expansion bay", 3, 3, CrosswordDirection.DOWN),
                CrosswordWord(8, "ROAR", "Thunderous thrust of booster rockets", 3, 5, CrosswordDirection.DOWN),
                CrosswordWord(9, "VECTORS", "Quantities with speed and direction", 6, 0, CrosswordDirection.ACROSS)
            )
        )
    )

    val achievements: List<AchievementDef> = listOf(
        AchievementDef("first_word", "First Spark", "Submit your very first valid word.", "W1", 50),
        AchievementDef("wordsmith_50", "Wordsmith", "Discover 50 cumulative valid words.", "50", 120),
        AchievementDef("lexicon_250", "Lexicon Sage", "Discover 250 cumulative valid words.", "250", 300),
        AchievementDef("combo_5", "Hot Streak", "Hit a 5-word consecutive combo.", "×5", 100),
        AchievementDef("combo_10", "Blazing Mind", "Hit a 10-word consecutive combo.", "×10", 250),
        AchievementDef("seven_letter", "Virtuoso", "Discover a 7+ letter word (100+ pts).", "7+", 150),
        AchievementDef("rare_hunter", "Rare Hunter", "Find 5 difficult or rare vocabulary words.", "R5", 180),
        AchievementDef("detective_5", "Sharp Sleuth", "Solve 5 Word Detective mysteries.", "D5", 140),
        AchievementDef("crossword_1", "Grid Weaver", "Complete your first Word Master crossword.", "CW", 140),
        AchievementDef("crossword_3", "Crossword Architect", "Complete 3 Word Master crosswords.", "C3", 280),
        AchievementDef("speed_winner", "Quick Draw", "Win your first Speed Battle duel.", "SB", 150),
        AchievementDef("speed_5_wins", "Arena Champion", "Win 5 Speed Battle duels.", "5W", 320),
        AchievementDef("daily_first", "Daily Contender", "Complete a ranked Daily Challenge.", "DC", 120),
        AchievementDef("daily_streak_3", "Unbroken Flame", "Maintain a 3-day Daily Challenge streak.", "3D", 260)
    )

    val storeProducts: List<StoreProduct> = listOf(
        StoreProduct(
            id = StoreSkus.PRO_PASS,
            title = "WordMaster Pro Pass",
            subtitle = "Subscription preview — unlocks every puzzle pack, dark theme, advanced statistics, and custom tournaments.",
            displayPrice = "$4.99 / mo",
            category = ProductCategory.SUBSCRIPTION,
            highlightTag = "ALL ACCESS",
            includesIds = listOf(
                StoreSkus.PACK_LITERARY,
                StoreSkus.PACK_SCIFI_CROSSWORD,
                StoreSkus.PACK_RARE_LEXICON,
                StoreSkus.FEATURE_ADVANCED_STATS,
                StoreSkus.FEATURE_CUSTOM_TOURNAMENTS,
                StoreSkus.THEME_AURORA,
                StoreSkus.THEME_SOLAR,
                StoreSkus.THEME_CRIMSON
            )
        ),
        StoreProduct(
            id = StoreSkus.PACK_LITERARY,
            title = "Literary Classics Pack",
            subtitle = "8 curated Word Detective mysteries spanning poetry, rhetoric, and epic fiction.",
            displayPrice = "$1.99",
            category = ProductCategory.PUZZLE_PACK,
            highlightTag = "DETECTIVE"
        ),
        StoreProduct(
            id = StoreSkus.PACK_SCIFI_CROSSWORD,
            title = "Sci-Fi & Tech Crosswords",
            subtitle = "3 interconnected Word Master grids themed around physics, space, and computing.",
            displayPrice = "$1.99",
            category = ProductCategory.PUZZLE_PACK,
            highlightTag = "CROSSWORD"
        ),
        StoreProduct(
            id = StoreSkus.PACK_RARE_LEXICON,
            title = "Rare Lexicon Pack",
            subtitle = "High-value rare letter racks for Word Challenge plus 8 Grandmaster Detective words.",
            displayPrice = "$2.49",
            category = ProductCategory.PUZZLE_PACK,
            highlightTag = "BONUS RACKS"
        ),
        StoreProduct(
            id = StoreSkus.FEATURE_ADVANCED_STATS,
            title = "Advanced Statistics",
            subtitle = "Word-length histogram chart, rare vocabulary ratio, win-rate analytics, and mode breakdown.",
            displayPrice = "$1.99",
            category = ProductCategory.FEATURE,
            highlightTag = "ANALYTICS"
        ),
        StoreProduct(
            id = StoreSkus.FEATURE_CUSTOM_TOURNAMENTS,
            title = "Custom Tournaments",
            subtitle = "Host and join private or public multi-player tournaments with shareable 6-char codes.",
            displayPrice = "$2.99",
            category = ProductCategory.FEATURE,
            highlightTag = "MULTIPLAYER"
        ),
        StoreProduct(
            id = StoreSkus.THEME_AURORA,
            title = "Aurora Emerald Theme",
            subtitle = "Deep boreal dark canvas paired with vivid emerald and glacial cyan neon edges.",
            displayPrice = "$0.99",
            category = ProductCategory.THEME,
            themeId = StoreSkus.THEME_AURORA
        ),
        StoreProduct(
            id = StoreSkus.THEME_SOLAR,
            title = "Solar Obsidian Theme",
            subtitle = "Warm volcanic matte black accented with solar amber gold and ember coral.",
            displayPrice = "$0.99",
            category = ProductCategory.THEME,
            themeId = StoreSkus.THEME_SOLAR
        ),
        StoreProduct(
            id = StoreSkus.THEME_CRIMSON,
            title = "Crimson Pulse Theme",
            subtitle = "Midnight velvet obsidian lit by electric rose-crimson and vibrant violet rims.",
            displayPrice = "$0.99",
            category = ProductCategory.THEME,
            themeId = StoreSkus.THEME_CRIMSON
        )
    )
}
