package dev.fyro.dailycommit.model

import kotlinx.serialization.Serializable

@Serializable
enum class HabitIconCategory(
    val displayName: String,
) {
    FOCUS("Focus"),
    HEALTH("Health"),
    FOOD("Food"),
    HOME("Home"),
    LIFE("Life"),
    SOCIAL("Social"),
}

/**
 * Supported habit icons backed by Lucide icon names.
 *
 * Existing enum names are stored in the database and backups and must not be renamed.
 */
@Serializable
enum class HabitIcon(
    val lucideName: String,
    val displayName: String,
    val category: HabitIconCategory,
    val isPopular: Boolean = false,
    val keywords: List<String> = emptyList(),
) {
    // Focus (18)
    TERMINAL(
        "terminal",
        "Terminal",
        HabitIconCategory.FOCUS,
        isPopular = true,
        keywords = listOf("cli", "shell", "bash", "dev", "commit", "hack", "command"),
    ),
    GIT_BRANCH(
        "git-branch",
        "Git Branch",
        HabitIconCategory.FOCUS,
        keywords = listOf("git", "github", "repo", "commit", "open source", "software"),
    ),
    BOOK_OPEN(
        "book-open",
        "Reading",
        HabitIconCategory.FOCUS,
        isPopular = true,
        keywords = listOf("read", "book", "books", "novel", "pages", "ebook", "literature"),
    ),
    PENCIL(
        "pencil",
        "Writing",
        HabitIconCategory.FOCUS,
        isPopular = true,
        keywords = listOf("write", "blog", "essay", "draft", "notes", "story", "author"),
    ),
    LANGUAGES(
        "languages",
        "Languages",
        HabitIconCategory.FOCUS,
        isPopular = true,
        keywords = listOf("language", "spanish", "french", "german", "japanese", "english", "duolingo", "vocab"),
    ),
    GRADUATION_CAP(
        "graduation-cap",
        "Study",
        HabitIconCategory.FOCUS,
        isPopular = true,
        keywords = listOf("learn", "course", "exam", "school", "university", "homework", "class", "lecture"),
    ),
    CODE(
        "code",
        "Code",
        HabitIconCategory.FOCUS,
        keywords = listOf("coding", "programming", "developer", "software", "script", "leetcode", "algorithm"),
    ),
    LAPTOP(
        "laptop",
        "Deep Work",
        HabitIconCategory.FOCUS,
        keywords = listOf("work", "computer", "remote", "desk", "project", "focus", "side project"),
    ),
    NOTEBOOK_PEN(
        "notebook-pen",
        "Journaling",
        HabitIconCategory.FOCUS,
        keywords = listOf("journal", "diary", "reflect", "reflection", "notes", "daily log", "write journal"),
    ),
    CHECK_SQUARE(
        "square-check-big",
        "Tasks",
        HabitIconCategory.FOCUS,
        keywords = listOf("todo", "checklist", "task", "review", "goals", "done"),
    ),
    CALENDAR_DAYS(
        "calendar-days",
        "Planning",
        HabitIconCategory.FOCUS,
        keywords = listOf("plan", "schedule", "calendar", "weekly review", "routine", "organize"),
    ),
    TARGET(
        "target",
        "Goals",
        HabitIconCategory.FOCUS,
        keywords = listOf("goal", "aim", "milestone", "practice", "priority"),
    ),
    LIGHTBULB(
        "lightbulb",
        "Ideas",
        HabitIconCategory.FOCUS,
        keywords = listOf("idea", "brainstorm", "think", "creative", "insight", "invent"),
    ),
    CLOCK(
        "clock",
        "Pomodoro",
        HabitIconCategory.FOCUS,
        keywords = listOf("time", "punctual", "on time", "schedule", "focus session"),
    ),
    HOURGLASS(
        "hourglass",
        "Screen Time",
        HabitIconCategory.FOCUS,
        keywords = listOf("screen time", "phone", "offline", "digital detox", "limit", "no phone", "social media"),
    ),
    BRIEFCASE(
        "briefcase",
        "Career",
        HabitIconCategory.FOCUS,
        keywords = listOf("job", "business", "interview", "resume", "client", "office"),
    ),
    MAIL(
        "mail",
        "Inbox Zero",
        HabitIconCategory.FOCUS,
        keywords = listOf("email", "inbox", "newsletter", "reply", "correspondence"),
    ),
    BOOKMARK(
        "bookmark",
        "Articles",
        HabitIconCategory.FOCUS,
        keywords = listOf("article", "read later", "paper", "research", "news", "blog"),
    ),

    // Health (20)
    ACTIVITY(
        "activity",
        "Activity",
        HabitIconCategory.HEALTH,
        isPopular = true,
        keywords = listOf("exercise", "move", "active", "fitness", "sport", "training", "energy"),
    ),
    DUMBBELL(
        "dumbbell",
        "Workout",
        HabitIconCategory.HEALTH,
        isPopular = true,
        keywords = listOf("gym", "lift", "weights", "strength", "exercise", "fitness", "muscle", "pushups", "training"),
    ),
    BIKE(
        "bike",
        "Cycling",
        HabitIconCategory.HEALTH,
        isPopular = true,
        keywords = listOf("bicycle", "cycle", "spin", "peloton", "ride", "commute"),
    ),
    FOOTPRINTS(
        "footprints",
        "Walking",
        HabitIconCategory.HEALTH,
        isPopular = true,
        keywords = listOf("walk", "steps", "run", "running", "jog", "jogging", "stroll", "marathon", "5k", "10k"),
    ),
    TIMER(
        "timer",
        "Timer",
        HabitIconCategory.HEALTH,
        keywords = listOf("hiit", "interval", "plank", "sprint", "stopwatch", "fast", "fasting"),
    ),
    HEART_PULSE(
        "heart-pulse",
        "Cardio",
        HabitIconCategory.HEALTH,
        keywords = listOf("heart", "aerobic", "endurance", "run", "running", "jog", "pulse", "bpm"),
    ),
    DROPLET(
        "droplet",
        "Water",
        HabitIconCategory.HEALTH,
        isPopular = true,
        keywords = listOf("hydrate", "hydration", "drink water", "glass", "glasses", "bottle", "h2o"),
    ),
    PILL(
        "pill",
        "Supplements",
        HabitIconCategory.HEALTH,
        isPopular = true,
        keywords = listOf("medicine", "meds", "medication", "vitamin", "vitamins", "supplement", "creatine", "omega"),
    ),
    MOON(
        "moon",
        "Sleep",
        HabitIconCategory.HEALTH,
        isPopular = true,
        keywords = listOf("bedtime", "rest", "nap", "night", "lights out", "insomnia", "hours"),
    ),
    FLAME(
        "flame",
        "Calories",
        HabitIconCategory.HEALTH,
        keywords = listOf("burn", "calorie", "sauna", "sweat", "intense", "streak", "heat"),
    ),
    WAVES(
        "waves",
        "Swimming",
        HabitIconCategory.HEALTH,
        keywords = listOf("swim", "pool", "ocean", "surf", "cold plunge", "laps"),
    ),
    MOUNTAIN(
        "mountain",
        "Hiking",
        HabitIconCategory.HEALTH,
        keywords = listOf("hike", "trail", "climb", "climbing", "boulder", "trek", "summit"),
    ),
    PERSON_STANDING(
        "person-standing",
        "Posture",
        HabitIconCategory.HEALTH,
        keywords = listOf("stretch", "stretching", "mobility", "stand", "standing", "warmup", "ergonomics", "back"),
    ),
    STETHOSCOPE(
        "stethoscope",
        "Checkup",
        HabitIconCategory.HEALTH,
        keywords = listOf("doctor", "medical", "blood pressure", "clinic", "therapy", "physio"),
    ),
    SCALE(
        "scale",
        "Weight",
        HabitIconCategory.HEALTH,
        keywords = listOf("weigh", "body", "bmi", "measure", "weigh in"),
    ),
    SHOWER_HEAD(
        "shower-head",
        "Shower",
        HabitIconCategory.HEALTH,
        keywords = listOf("cold shower", "bath", "hygiene", "wash", "groom"),
    ),
    ALARM_CLOCK(
        "alarm-clock",
        "Wake Early",
        HabitIconCategory.HEALTH,
        keywords = listOf("wake", "wake up", "alarm", "early", "rise", "5am", "6am", "no snooze"),
    ),
    SMILE(
        "smile",
        "Skincare",
        HabitIconCategory.HEALTH,
        keywords = listOf("sunscreen", "face", "floss", "teeth", "brush teeth", "dental", "mood", "retinol"),
    ),
    EYE(
        "eye",
        "Eye Care",
        HabitIconCategory.HEALTH,
        keywords = listOf("eyes", "blink", "screen break", "contacts", "vision", "eye drops"),
    ),
    BAN(
        "ban",
        "Avoid",
        HabitIconCategory.HEALTH,
        keywords =
            listOf(
                "quit",
                "stop",
                "abstain",
                "no smoking",
                "smoking",
                "vape",
                "detox",
                "caffeine",
            ),
    ),

    // Food (14)
    COFFEE(
        "coffee",
        "Coffee",
        HabitIconCategory.FOOD,
        isPopular = true,
        keywords = listOf("espresso", "caffeine", "latte", "tea", "matcha", "brew", "no coffee", "cup"),
    ),
    APPLE(
        "apple",
        "Fruit",
        HabitIconCategory.FOOD,
        isPopular = true,
        keywords = listOf("snack", "produce", "banana", "berries", "healthy snack", "diet"),
    ),
    SALAD(
        "salad",
        "Nutrition",
        HabitIconCategory.FOOD,
        isPopular = true,
        keywords = listOf("veggies", "vegetables", "greens", "healthy", "diet", "bowl", "lunch"),
    ),
    UTENSILS(
        "utensils",
        "Meals",
        HabitIconCategory.FOOD,
        keywords = listOf("eat", "meal", "breakfast", "lunch", "dinner", "food", "calories", "intermittent fasting"),
    ),
    CHEF_HAT(
        "chef-hat",
        "Cooking",
        HabitIconCategory.FOOD,
        keywords = listOf("cook", "meal prep", "recipe", "bake", "baking", "homemade", "kitchen"),
    ),
    CUP_SODA(
        "cup-soda",
        "Drinks",
        HabitIconCategory.FOOD,
        keywords = listOf("soda", "no soda", "juice", "smoothie", "shake", "protein shake", "beverage"),
    ),
    WINE(
        "wine",
        "Alcohol",
        HabitIconCategory.FOOD,
        keywords = listOf("no alcohol", "beer", "sober", "dry", "drinks", "booze", "cocktail"),
    ),
    CARROT(
        "carrot",
        "Vegetables",
        HabitIconCategory.FOOD,
        keywords = listOf("vegetable", "veggie", "veggies", "vegan", "vegetarian", "plant based", "fiber"),
    ),
    EGG(
        "egg",
        "Protein",
        HabitIconCategory.FOOD,
        keywords = listOf("eggs", "breakfast", "keto", "macros", "meat", "chicken"),
    ),
    FISH(
        "fish",
        "Seafood",
        HabitIconCategory.FOOD,
        keywords = listOf("salmon", "omega", "pescatarian", "tuna", "sushi"),
    ),
    SOUP(
        "soup",
        "Warm Meal",
        HabitIconCategory.FOOD,
        keywords = listOf("broth", "ramen", "stew", "oatmeal", "porridge", "warm", "herbal tea"),
    ),
    COOKIE(
        "cookie",
        "Sweets",
        HabitIconCategory.FOOD,
        keywords = listOf("sugar", "no sugar", "candy", "dessert", "chocolate", "sweet", "junk food"),
    ),
    PIZZA(
        "pizza",
        "Takeout",
        HabitIconCategory.FOOD,
        keywords = listOf("no takeout", "fast food", "delivery", "junk", "cheat meal", "eat out"),
    ),
    WHEAT(
        "wheat",
        "Whole Grains",
        HabitIconCategory.FOOD,
        keywords = listOf("oats", "bread", "fiber", "grain", "cereal", "gluten", "carbs"),
    ),

    // Home (16)
    HOME(
        "house",
        "Home",
        HabitIconCategory.HOME,
        keywords = listOf("house", "chore", "chores", "domestic", "apartment", "room"),
    ),
    BED(
        "bed",
        "Make Bed",
        HabitIconCategory.HOME,
        keywords = listOf("make bed", "sheets", "bedroom", "pillow", "linen"),
    ),
    SPARKLES(
        "sparkles",
        "Cleaning",
        HabitIconCategory.HOME,
        isPopular = true,
        keywords = listOf("clean", "tidy", "declutter", "wipe", "polish", "spotless", "chores", "kitchen"),
    ),
    SPRAY_CAN(
        "spray-can",
        "Sanitize",
        HabitIconCategory.HOME,
        keywords = listOf("spray", "disinfect", "wipe", "surface", "bathroom", "scrub"),
    ),
    TRASH_2(
        "trash-2",
        "Declutter",
        HabitIconCategory.HOME,
        keywords = listOf("trash", "garbage", "throw away", "purge", "bin", "take out trash"),
    ),
    SHIRT(
        "shirt",
        "Laundry",
        HabitIconCategory.HOME,
        keywords = listOf("clothes", "fold", "iron", "outfit", "closet", "wardrobe"),
    ),
    SPROUT(
        "sprout",
        "Plants",
        HabitIconCategory.HOME,
        isPopular = true,
        keywords = listOf("plant", "water plants", "garden", "gardening", "herbs", "grow", "indoor plants"),
    ),
    WRENCH(
        "wrench",
        "Maintenance",
        HabitIconCategory.HOME,
        keywords = listOf("fix", "repair", "diy", "tool", "tools", "handyman"),
    ),
    KEY_ROUND(
        "key-round",
        "Lock Up",
        HabitIconCategory.HOME,
        keywords = listOf("lock", "keys", "security", "doors", "night check"),
    ),
    LAMP(
        "lamp",
        "Wind Down",
        HabitIconCategory.HOME,
        keywords = listOf("evening", "dim lights", "cozy", "reading light", "relax", "night routine"),
    ),
    SHOPPING_CART(
        "shopping-cart",
        "Groceries",
        HabitIconCategory.HOME,
        keywords = listOf("grocery", "shop", "shopping", "market", "supermarket", "buy", "list"),
    ),
    PACKAGE(
        "package",
        "Errands",
        HabitIconCategory.HOME,
        keywords = listOf("return", "post", "delivery", "storage", "box", "organize"),
    ),
    RECYCLE(
        "recycle",
        "Recycling",
        HabitIconCategory.HOME,
        keywords = listOf("compost", "eco", "sustainability", "zero waste", "sort trash"),
    ),
    WASHING_MACHINE(
        "washing-machine",
        "Dishes & Wash",
        HabitIconCategory.HOME,
        keywords = listOf("dishes", "dishwasher", "washing", "wash", "load", "sink"),
    ),
    FAN(
        "fan",
        "Fresh Air",
        HabitIconCategory.HOME,
        keywords = listOf("ventilate", "window", "air out", "breeze", "fresh air"),
    ),
    SOFA(
        "sofa",
        "Living Room",
        HabitIconCategory.HOME,
        keywords = listOf("couch", "lounge", "tv", "rest", "tidy living room"),
    ),

    // Life (18)
    BRAIN(
        "brain",
        "Mindfulness",
        HabitIconCategory.LIFE,
        isPopular = true,
        keywords = listOf("meditate", "meditation", "mindful", "mental", "calm", "chess", "memory", "therapy"),
    ),
    HEADPHONES(
        "headphones",
        "Audio",
        HabitIconCategory.LIFE,
        keywords = listOf("podcast", "audiobook", "listen", "sound", "focus music"),
    ),
    MUSIC(
        "music",
        "Music",
        HabitIconCategory.LIFE,
        isPopular = true,
        keywords = listOf("instrument", "guitar", "piano", "violin", "drums", "sing", "song", "practice"),
    ),
    CAMERA(
        "camera",
        "Photography",
        HabitIconCategory.LIFE,
        keywords = listOf("photo", "picture", "shoot", "film", "memory", "vlog"),
    ),
    WALLET(
        "wallet",
        "Finance",
        HabitIconCategory.LIFE,
        isPopular = true,
        keywords = listOf("budget", "money", "spend", "expense", "expenses", "no spend", "bills", "frugality"),
    ),
    LEAF(
        "leaf",
        "Nature",
        HabitIconCategory.LIFE,
        isPopular = true,
        keywords = listOf("outside", "outdoors", "park", "forest", "eco", "trees", "walk outside"),
    ),
    SUN(
        "sun",
        "Sunlight",
        HabitIconCategory.LIFE,
        isPopular = true,
        keywords = listOf("morning sun", "daylight", "vitamin d", "outside", "outdoors", "morning light"),
    ),
    WIND(
        "wind",
        "Breathing",
        HabitIconCategory.LIFE,
        keywords = listOf("breathe", "breathwork", "box breathing", "calm", "relax", "anxiety"),
    ),
    FLOWER_2(
        "flower-2",
        "Yoga & Zen",
        HabitIconCategory.LIFE,
        keywords = listOf("yoga", "zen", "peace", "calm", "flower", "self care", "meditate"),
    ),
    PALETTE(
        "palette",
        "Art",
        HabitIconCategory.LIFE,
        keywords = listOf("draw", "drawing", "paint", "painting", "sketch", "design", "craft", "creative"),
    ),
    PIGGY_BANK(
        "piggy-bank",
        "Savings",
        HabitIconCategory.LIFE,
        keywords = listOf("save", "save money", "bank", "frugal", "emergency fund", "wealth"),
    ),
    TRENDING_UP(
        "trending-up",
        "Investing",
        HabitIconCategory.LIFE,
        keywords = listOf("invest", "stocks", "portfolio", "growth", "market", "crypto", "net worth"),
    ),
    COMPASS(
        "compass",
        "Explore",
        HabitIconCategory.LIFE,
        keywords = listOf("adventure", "curiosity", "discover", "new place", "wander"),
    ),
    PLANE(
        "plane",
        "Travel",
        HabitIconCategory.LIFE,
        keywords = listOf("trip", "flight", "vacation", "pack", "passport"),
    ),
    CAR(
        "car",
        "Commute",
        HabitIconCategory.LIFE,
        keywords = listOf("drive", "driving", "gas", "road", "traffic", "vehicle"),
    ),
    GAMEPAD_2(
        "gamepad-2",
        "Gaming",
        HabitIconCategory.LIFE,
        keywords = listOf("game", "play", "console", "hobby", "no gaming", "limit gaming"),
    ),
    CLAPPERBOARD(
        "clapperboard",
        "Movies",
        HabitIconCategory.LIFE,
        keywords = listOf("movie", "film", "cinema", "watch", "video", "youtube", "edit video"),
    ),
    STAR(
        "star",
        "Gratitude",
        HabitIconCategory.LIFE,
        keywords = listOf("grateful", "affirm", "affirmation", "highlight", "dream", "wish", "win"),
    ),

    // Social (14)
    HEART(
        "heart",
        "Kindness",
        HabitIconCategory.SOCIAL,
        isPopular = true,
        keywords = listOf("love", "partner", "date", "relationship", "care", "self love", "compliment"),
    ),
    USERS(
        "users",
        "Friends",
        HabitIconCategory.SOCIAL,
        isPopular = true,
        keywords = listOf("friend", "family", "social", "meetup", "hangout", "community", "group"),
    ),
    PHONE(
        "phone",
        "Call",
        HabitIconCategory.SOCIAL,
        keywords = listOf("call mom", "call dad", "mom", "dad", "parents", "family", "check in", "voice"),
    ),
    MESSAGE_CIRCLE(
        "message-circle",
        "Reach Out",
        HabitIconCategory.SOCIAL,
        keywords = listOf("text", "message", "chat", "reply", "talk", "connect", "friend"),
    ),
    DOG(
        "dog",
        "Dog",
        HabitIconCategory.SOCIAL,
        keywords = listOf("puppy", "walk dog", "walk the dog", "feed dog", "pet", "animal"),
    ),
    CAT(
        "cat",
        "Cat",
        HabitIconCategory.SOCIAL,
        keywords = listOf("kitten", "litter", "feed cat", "pet", "animal"),
    ),
    PAW_PRINT(
        "paw-print",
        "Pets",
        HabitIconCategory.SOCIAL,
        keywords = listOf("pet", "animal", "vet", "groom", "feed pet"),
    ),
    BABY(
        "baby",
        "Family",
        HabitIconCategory.SOCIAL,
        keywords = listOf("kids", "child", "children", "parenting", "play with kids", "bedtime story"),
    ),
    GIFT(
        "gift",
        "Generosity",
        HabitIconCategory.SOCIAL,
        keywords = listOf("donate", "charity", "give", "birthday", "generous", "present"),
    ),
    HAND_HEART(
        "hand-heart",
        "Volunteer",
        HabitIconCategory.SOCIAL,
        keywords = listOf("charity", "help", "care", "donate", "community", "support"),
    ),
    HANDSHAKE(
        "handshake",
        "Networking",
        HabitIconCategory.SOCIAL,
        keywords = listOf("network", "mentor", "meet", "collaborate", "team", "coffee chat"),
    ),
    MIC(
        "mic",
        "Speaking",
        HabitIconCategory.SOCIAL,
        keywords = listOf("speak", "voice", "speech", "presentation", "sing", "podcast", "public speaking"),
    ),
    TROPHY(
        "trophy",
        "Challenge",
        HabitIconCategory.SOCIAL,
        keywords = listOf("win", "competition", "achievement", "contest", "league", "sport"),
    ),
    PARTY_POPPER(
        "party-popper",
        "Celebrate",
        HabitIconCategory.SOCIAL,
        keywords = listOf("fun", "reward", "event", "joy", "milestone", "party"),
    ),
    ;

    private val searchTerms: List<String> by lazy {
        buildList {
            add(displayName.lowercase())
            add(lucideName.lowercase())
            add(lucideName.replace('-', ' ').lowercase())
            keywords.forEach { add(it.lowercase()) }
        }
    }

    private val displayWords: List<String> by lazy { tokenize(displayName.lowercase()) }

    private val suggestionWords: Set<String> by lazy {
        buildList {
            addAll(displayWords)
            addAll(tokenize(lucideName.lowercase()))
            keywords.filter { ' ' !in it }.forEach { addAll(tokenize(it.lowercase())) }
        }.filterNot { it in STOP_WORDS }.toSet()
    }

    companion object {
        private val STOP_WORDS =
            setOf("a", "an", "and", "at", "by", "for", "in", "my", "no", "of", "on", "out", "the", "to", "up", "with")
        private const val EXACT_PHRASE_SCORE = 120
        private const val MULTI_WORD_PHRASE_SCORE = 100
        private const val EXACT_WORD_SCORE = 60
        private const val EXTENSION_MATCH_SCORE = 40
        private const val PREFIX_MATCH_SCORE = 20
        private const val POPULAR_TIEBREAKER = 5
        private const val DISPLAY_NAME_TIEBREAKER = 3
        private const val MIN_PREFIX_LENGTH = 3
        private const val MIN_EXTENSION_TERM_LENGTH = 4

        fun popular(): List<HabitIcon> = entries.filter { it.isPopular }

        fun byCategory(category: HabitIconCategory): List<HabitIcon> = entries.filter { it.category == category }

        fun search(query: String): List<HabitIcon> {
            val normalized = query.trim().lowercase()
            if (normalized.isEmpty()) return entries
            val queryTokens = tokenize(normalized)
            return entries
                .mapNotNull { icon ->
                    val score = icon.searchScore(normalized, queryTokens)
                    if (score > 0) icon to score else null
                }.sortedByDescending { it.second }
                .map { it.first }
        }

        /**
         * Suggests a fitting icon for a habit name as the user types, or null when no icon matches confidently.
         */
        fun suggestForName(name: String): HabitIcon? {
            val normalized = normalizePhrase(name)
            val tokens = if (normalized.length >= MIN_PREFIX_LENGTH) tokenize(normalized) else emptyList()
            if (tokens.isEmpty()) return null

            var bestIcon: HabitIcon? = null
            var bestScore = 0
            for (icon in entries) {
                val score = icon.suggestionScore(normalized, tokens)
                if (score > bestScore) {
                    bestScore = score
                    bestIcon = icon
                }
            }
            return bestIcon
        }

        private fun normalizePhrase(text: String): String = tokenize(text.lowercase()).joinToString(" ")

        /** The words of [text]: runs of lowercase letters and digits. */
        private fun tokenize(text: String): List<String> =
            buildList {
                var start = -1
                for (index in 0..text.length) {
                    val isWordCharacter = index < text.length && (text[index] in 'a'..'z' || text[index] in '0'..'9')
                    if (isWordCharacter) {
                        if (start < 0) start = index
                    } else if (start >= 0) {
                        add(text.substring(start, index))
                        start = -1
                    }
                }
            }
    }

    private fun searchScore(
        normalized: String,
        queryTokens: List<String>,
    ): Int {
        val primary = listOf(displayName.lowercase(), lucideName)
        val keywordList = keywords.map { it.lowercase() }
        val categoryLower = category.displayName.lowercase()
        return when {
            primary.any { it == normalized } -> 100
            keywordList.any { it == normalized } -> 90
            primary.any { it.startsWith(normalized) } -> 80
            keywordList.any { it.startsWith(normalized) } -> 70
            primary.any { it.contains(normalized) } -> 60
            keywordList.any { it.contains(normalized) } -> 50
            categoryLower.contains(normalized) -> 40
            matchesAllTokens(queryTokens, categoryLower) -> 30
            else -> 0
        }
    }

    private fun matchesAllTokens(
        queryTokens: List<String>,
        categoryLower: String,
    ): Boolean =
        queryTokens.size > 1 &&
            queryTokens.all { token ->
                searchTerms.any { it.contains(token) } || categoryLower.contains(token)
            }

    private fun suggestionScore(
        normalizedPhrase: String,
        tokens: List<String>,
    ): Int {
        var score = 0
        if (searchTerms.any { it == normalizedPhrase }) {
            score += EXACT_PHRASE_SCORE
        } else {
            val padded = " $normalizedPhrase "
            if (searchTerms.any { ' ' in it && padded.contains(" $it ") }) {
                score += MULTI_WORD_PHRASE_SCORE
            }
        }

        for (token in tokens) {
            score += tokenScore(token)
        }

        if (score == 0) return 0
        if (isPopular) score += POPULAR_TIEBREAKER
        if (tokens.any { it in displayWords }) score += DISPLAY_NAME_TIEBREAKER
        return score
    }

    private fun tokenScore(token: String): Int =
        when {
            token in STOP_WORDS -> {
                0
            }

            token in suggestionWords -> {
                EXACT_WORD_SCORE
            }

            token.length >= MIN_EXTENSION_TERM_LENGTH &&
                suggestionWords.any { it.length >= MIN_EXTENSION_TERM_LENGTH && token.startsWith(it) } -> {
                EXTENSION_MATCH_SCORE
            }

            token.length >= MIN_PREFIX_LENGTH &&
                suggestionWords.any { it.startsWith(token) } -> {
                PREFIX_MATCH_SCORE
            }

            else -> {
                0
            }
        }
}
