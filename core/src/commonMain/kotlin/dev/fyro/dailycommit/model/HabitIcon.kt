package dev.fyro.dailycommit.model

import kotlinx.serialization.Serializable

@Serializable
enum class HabitIconCategory {
    FOCUS,
    HEALTH,
    FOOD,
    HOME,
    LIFE,
    SOCIAL,
}

/**
 * Supported habit icons backed by Lucide icon names.
 *
 * Existing enum names are stored in the database and backups and must not be renamed.
 */
@Serializable
enum class HabitIcon(
    val lucideName: String,
    val category: HabitIconCategory,
    val isPopular: Boolean = false,
    /** English words that find the icon, next to its name in the language of the interface. */
    val keywords: List<String> = emptyList(),
) {
    // Focus (18)
    TERMINAL(
        "terminal",
        HabitIconCategory.FOCUS,
        isPopular = true,
        keywords = listOf("cli", "shell", "bash", "dev", "commit", "hack", "command"),
    ),
    GIT_BRANCH(
        "git-branch",
        HabitIconCategory.FOCUS,
        keywords = listOf("git", "github", "repo", "commit", "open source", "software"),
    ),
    BOOK_OPEN(
        "book-open",
        HabitIconCategory.FOCUS,
        isPopular = true,
        keywords = listOf("read", "book", "books", "novel", "pages", "ebook", "literature"),
    ),
    PENCIL(
        "pencil",
        HabitIconCategory.FOCUS,
        isPopular = true,
        keywords = listOf("write", "blog", "essay", "draft", "notes", "story", "author"),
    ),
    LANGUAGES(
        "languages",
        HabitIconCategory.FOCUS,
        isPopular = true,
        keywords = listOf("language", "spanish", "french", "german", "japanese", "english", "duolingo", "vocab"),
    ),
    GRADUATION_CAP(
        "graduation-cap",
        HabitIconCategory.FOCUS,
        isPopular = true,
        keywords = listOf("learn", "course", "exam", "school", "university", "homework", "class", "lecture"),
    ),
    CODE(
        "code",
        HabitIconCategory.FOCUS,
        keywords = listOf("coding", "programming", "developer", "software", "script", "leetcode", "algorithm"),
    ),
    LAPTOP(
        "laptop",
        HabitIconCategory.FOCUS,
        keywords = listOf("work", "computer", "remote", "desk", "project", "focus", "side project"),
    ),
    NOTEBOOK_PEN(
        "notebook-pen",
        HabitIconCategory.FOCUS,
        keywords = listOf("journal", "diary", "reflect", "reflection", "notes", "daily log", "write journal"),
    ),
    CHECK_SQUARE(
        "square-check-big",
        HabitIconCategory.FOCUS,
        keywords = listOf("todo", "checklist", "task", "review", "goals", "done"),
    ),
    CALENDAR_DAYS(
        "calendar-days",
        HabitIconCategory.FOCUS,
        keywords = listOf("plan", "schedule", "calendar", "weekly review", "routine", "organize"),
    ),
    TARGET(
        "target",
        HabitIconCategory.FOCUS,
        keywords = listOf("goal", "aim", "milestone", "practice", "priority"),
    ),
    LIGHTBULB(
        "lightbulb",
        HabitIconCategory.FOCUS,
        keywords = listOf("idea", "brainstorm", "think", "creative", "insight", "invent"),
    ),
    CLOCK(
        "clock",
        HabitIconCategory.FOCUS,
        keywords = listOf("time", "punctual", "on time", "schedule", "focus session"),
    ),
    HOURGLASS(
        "hourglass",
        HabitIconCategory.FOCUS,
        keywords = listOf("screen time", "phone", "offline", "digital detox", "limit", "no phone", "social media"),
    ),
    BRIEFCASE(
        "briefcase",
        HabitIconCategory.FOCUS,
        keywords = listOf("job", "business", "interview", "resume", "client", "office"),
    ),
    MAIL(
        "mail",
        HabitIconCategory.FOCUS,
        keywords = listOf("email", "inbox", "newsletter", "reply", "correspondence"),
    ),
    BOOKMARK(
        "bookmark",
        HabitIconCategory.FOCUS,
        keywords = listOf("article", "read later", "paper", "research", "news", "blog"),
    ),

    // Health (20)
    ACTIVITY(
        "activity",
        HabitIconCategory.HEALTH,
        isPopular = true,
        keywords = listOf("exercise", "move", "active", "fitness", "sport", "training", "energy"),
    ),
    DUMBBELL(
        "dumbbell",
        HabitIconCategory.HEALTH,
        isPopular = true,
        keywords = listOf("gym", "lift", "weights", "strength", "exercise", "fitness", "muscle", "pushups", "training"),
    ),
    BIKE(
        "bike",
        HabitIconCategory.HEALTH,
        isPopular = true,
        keywords = listOf("bicycle", "cycle", "spin", "peloton", "ride", "commute"),
    ),
    FOOTPRINTS(
        "footprints",
        HabitIconCategory.HEALTH,
        isPopular = true,
        keywords = listOf("walk", "steps", "run", "running", "jog", "jogging", "stroll", "marathon", "5k", "10k"),
    ),
    TIMER(
        "timer",
        HabitIconCategory.HEALTH,
        keywords = listOf("hiit", "interval", "plank", "sprint", "stopwatch", "fast", "fasting"),
    ),
    HEART_PULSE(
        "heart-pulse",
        HabitIconCategory.HEALTH,
        keywords = listOf("heart", "aerobic", "endurance", "run", "running", "jog", "pulse", "bpm"),
    ),
    DROPLET(
        "droplet",
        HabitIconCategory.HEALTH,
        isPopular = true,
        keywords = listOf("hydrate", "hydration", "drink water", "glass", "glasses", "bottle", "h2o"),
    ),
    PILL(
        "pill",
        HabitIconCategory.HEALTH,
        isPopular = true,
        keywords = listOf("medicine", "meds", "medication", "vitamin", "vitamins", "supplement", "creatine", "omega"),
    ),
    MOON(
        "moon",
        HabitIconCategory.HEALTH,
        isPopular = true,
        keywords = listOf("bedtime", "rest", "nap", "night", "lights out", "insomnia", "hours"),
    ),
    FLAME(
        "flame",
        HabitIconCategory.HEALTH,
        keywords = listOf("burn", "calorie", "sauna", "sweat", "intense", "streak", "heat"),
    ),
    WAVES(
        "waves",
        HabitIconCategory.HEALTH,
        keywords = listOf("swim", "pool", "ocean", "surf", "cold plunge", "laps"),
    ),
    MOUNTAIN(
        "mountain",
        HabitIconCategory.HEALTH,
        keywords = listOf("hike", "trail", "climb", "climbing", "boulder", "trek", "summit"),
    ),
    PERSON_STANDING(
        "person-standing",
        HabitIconCategory.HEALTH,
        keywords = listOf("stretch", "stretching", "mobility", "stand", "standing", "warmup", "ergonomics", "back"),
    ),
    STETHOSCOPE(
        "stethoscope",
        HabitIconCategory.HEALTH,
        keywords = listOf("doctor", "medical", "blood pressure", "clinic", "therapy", "physio"),
    ),
    SCALE(
        "scale",
        HabitIconCategory.HEALTH,
        keywords = listOf("weigh", "body", "bmi", "measure", "weigh in"),
    ),
    SHOWER_HEAD(
        "shower-head",
        HabitIconCategory.HEALTH,
        keywords = listOf("cold shower", "bath", "hygiene", "wash", "groom"),
    ),
    ALARM_CLOCK(
        "alarm-clock",
        HabitIconCategory.HEALTH,
        keywords = listOf("wake", "wake up", "alarm", "early", "rise", "5am", "6am", "no snooze"),
    ),
    SMILE(
        "smile",
        HabitIconCategory.HEALTH,
        keywords = listOf("sunscreen", "face", "floss", "teeth", "brush teeth", "dental", "mood", "retinol"),
    ),
    EYE(
        "eye",
        HabitIconCategory.HEALTH,
        keywords = listOf("eyes", "blink", "screen break", "contacts", "vision", "eye drops"),
    ),
    BAN(
        "ban",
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
        HabitIconCategory.FOOD,
        isPopular = true,
        keywords = listOf("espresso", "caffeine", "latte", "tea", "matcha", "brew", "no coffee", "cup"),
    ),
    APPLE(
        "apple",
        HabitIconCategory.FOOD,
        isPopular = true,
        keywords = listOf("snack", "produce", "banana", "berries", "healthy snack", "diet"),
    ),
    SALAD(
        "salad",
        HabitIconCategory.FOOD,
        isPopular = true,
        keywords = listOf("veggies", "vegetables", "greens", "healthy", "diet", "bowl", "lunch"),
    ),
    UTENSILS(
        "utensils",
        HabitIconCategory.FOOD,
        keywords = listOf("eat", "meal", "breakfast", "lunch", "dinner", "food", "calories", "intermittent fasting"),
    ),
    CHEF_HAT(
        "chef-hat",
        HabitIconCategory.FOOD,
        keywords = listOf("cook", "meal prep", "recipe", "bake", "baking", "homemade", "kitchen"),
    ),
    CUP_SODA(
        "cup-soda",
        HabitIconCategory.FOOD,
        keywords = listOf("soda", "no soda", "juice", "smoothie", "shake", "protein shake", "beverage"),
    ),
    WINE(
        "wine",
        HabitIconCategory.FOOD,
        keywords = listOf("no alcohol", "beer", "sober", "dry", "drinks", "booze", "cocktail"),
    ),
    CARROT(
        "carrot",
        HabitIconCategory.FOOD,
        keywords = listOf("vegetable", "veggie", "veggies", "vegan", "vegetarian", "plant based", "fiber"),
    ),
    EGG(
        "egg",
        HabitIconCategory.FOOD,
        keywords = listOf("eggs", "breakfast", "keto", "macros", "meat", "chicken"),
    ),
    FISH(
        "fish",
        HabitIconCategory.FOOD,
        keywords = listOf("salmon", "omega", "pescatarian", "tuna", "sushi"),
    ),
    SOUP(
        "soup",
        HabitIconCategory.FOOD,
        keywords = listOf("broth", "ramen", "stew", "oatmeal", "porridge", "warm", "herbal tea"),
    ),
    COOKIE(
        "cookie",
        HabitIconCategory.FOOD,
        keywords = listOf("sugar", "no sugar", "candy", "dessert", "chocolate", "sweet", "junk food"),
    ),
    PIZZA(
        "pizza",
        HabitIconCategory.FOOD,
        keywords = listOf("no takeout", "fast food", "delivery", "junk", "cheat meal", "eat out"),
    ),
    WHEAT(
        "wheat",
        HabitIconCategory.FOOD,
        keywords = listOf("oats", "bread", "fiber", "grain", "cereal", "gluten", "carbs"),
    ),

    // Home (16)
    HOME(
        "house",
        HabitIconCategory.HOME,
        keywords = listOf("house", "chore", "chores", "domestic", "apartment", "room"),
    ),
    BED(
        "bed",
        HabitIconCategory.HOME,
        keywords = listOf("make bed", "sheets", "bedroom", "pillow", "linen"),
    ),
    SPARKLES(
        "sparkles",
        HabitIconCategory.HOME,
        isPopular = true,
        keywords = listOf("clean", "tidy", "declutter", "wipe", "polish", "spotless", "chores", "kitchen"),
    ),
    SPRAY_CAN(
        "spray-can",
        HabitIconCategory.HOME,
        keywords = listOf("spray", "disinfect", "wipe", "surface", "bathroom", "scrub"),
    ),
    TRASH_2(
        "trash-2",
        HabitIconCategory.HOME,
        keywords = listOf("trash", "garbage", "throw away", "purge", "bin", "take out trash"),
    ),
    SHIRT(
        "shirt",
        HabitIconCategory.HOME,
        keywords = listOf("clothes", "fold", "iron", "outfit", "closet", "wardrobe"),
    ),
    SPROUT(
        "sprout",
        HabitIconCategory.HOME,
        isPopular = true,
        keywords = listOf("plant", "water plants", "garden", "gardening", "herbs", "grow", "indoor plants"),
    ),
    WRENCH(
        "wrench",
        HabitIconCategory.HOME,
        keywords = listOf("fix", "repair", "diy", "tool", "tools", "handyman"),
    ),
    KEY_ROUND(
        "key-round",
        HabitIconCategory.HOME,
        keywords = listOf("lock", "keys", "security", "doors", "night check"),
    ),
    LAMP(
        "lamp",
        HabitIconCategory.HOME,
        keywords = listOf("evening", "dim lights", "cozy", "reading light", "relax", "night routine"),
    ),
    SHOPPING_CART(
        "shopping-cart",
        HabitIconCategory.HOME,
        keywords = listOf("grocery", "shop", "shopping", "market", "supermarket", "buy", "list"),
    ),
    PACKAGE(
        "package",
        HabitIconCategory.HOME,
        keywords = listOf("return", "post", "delivery", "storage", "box", "organize"),
    ),
    RECYCLE(
        "recycle",
        HabitIconCategory.HOME,
        keywords = listOf("compost", "eco", "sustainability", "zero waste", "sort trash"),
    ),
    WASHING_MACHINE(
        "washing-machine",
        HabitIconCategory.HOME,
        keywords = listOf("dishes", "dishwasher", "washing", "wash", "load", "sink"),
    ),
    FAN(
        "fan",
        HabitIconCategory.HOME,
        keywords = listOf("ventilate", "window", "air out", "breeze", "fresh air"),
    ),
    SOFA(
        "sofa",
        HabitIconCategory.HOME,
        keywords = listOf("couch", "lounge", "tv", "rest", "tidy living room"),
    ),

    // Life (18)
    BRAIN(
        "brain",
        HabitIconCategory.LIFE,
        isPopular = true,
        keywords = listOf("meditate", "meditation", "mindful", "mental", "calm", "chess", "memory", "therapy"),
    ),
    HEADPHONES(
        "headphones",
        HabitIconCategory.LIFE,
        keywords = listOf("podcast", "audiobook", "listen", "sound", "focus music"),
    ),
    MUSIC(
        "music",
        HabitIconCategory.LIFE,
        isPopular = true,
        keywords = listOf("instrument", "guitar", "piano", "violin", "drums", "sing", "song", "practice"),
    ),
    CAMERA(
        "camera",
        HabitIconCategory.LIFE,
        keywords = listOf("photo", "picture", "shoot", "film", "memory", "vlog"),
    ),
    WALLET(
        "wallet",
        HabitIconCategory.LIFE,
        isPopular = true,
        keywords = listOf("budget", "money", "spend", "expense", "expenses", "no spend", "bills", "frugality"),
    ),
    LEAF(
        "leaf",
        HabitIconCategory.LIFE,
        isPopular = true,
        keywords = listOf("outside", "outdoors", "park", "forest", "eco", "trees", "walk outside"),
    ),
    SUN(
        "sun",
        HabitIconCategory.LIFE,
        isPopular = true,
        keywords = listOf("morning sun", "daylight", "vitamin d", "outside", "outdoors", "morning light"),
    ),
    WIND(
        "wind",
        HabitIconCategory.LIFE,
        keywords = listOf("breathe", "breathwork", "box breathing", "calm", "relax", "anxiety"),
    ),
    FLOWER_2(
        "flower-2",
        HabitIconCategory.LIFE,
        keywords = listOf("yoga", "zen", "peace", "calm", "flower", "self care", "meditate"),
    ),
    PALETTE(
        "palette",
        HabitIconCategory.LIFE,
        keywords = listOf("draw", "drawing", "paint", "painting", "sketch", "design", "craft", "creative"),
    ),
    PIGGY_BANK(
        "piggy-bank",
        HabitIconCategory.LIFE,
        keywords = listOf("save", "save money", "bank", "frugal", "emergency fund", "wealth"),
    ),
    TRENDING_UP(
        "trending-up",
        HabitIconCategory.LIFE,
        keywords = listOf("invest", "stocks", "portfolio", "growth", "market", "crypto", "net worth"),
    ),
    COMPASS(
        "compass",
        HabitIconCategory.LIFE,
        keywords = listOf("adventure", "curiosity", "discover", "new place", "wander"),
    ),
    PLANE(
        "plane",
        HabitIconCategory.LIFE,
        keywords = listOf("trip", "flight", "vacation", "pack", "passport"),
    ),
    CAR(
        "car",
        HabitIconCategory.LIFE,
        keywords = listOf("drive", "driving", "gas", "road", "traffic", "vehicle"),
    ),
    GAMEPAD_2(
        "gamepad-2",
        HabitIconCategory.LIFE,
        keywords = listOf("game", "play", "console", "hobby", "no gaming", "limit gaming"),
    ),
    CLAPPERBOARD(
        "clapperboard",
        HabitIconCategory.LIFE,
        keywords = listOf("movie", "film", "cinema", "watch", "video", "youtube", "edit video"),
    ),
    STAR(
        "star",
        HabitIconCategory.LIFE,
        keywords = listOf("grateful", "affirm", "affirmation", "highlight", "dream", "wish", "win"),
    ),

    // Social (14)
    HEART(
        "heart",
        HabitIconCategory.SOCIAL,
        isPopular = true,
        keywords = listOf("love", "partner", "date", "relationship", "care", "self love", "compliment"),
    ),
    USERS(
        "users",
        HabitIconCategory.SOCIAL,
        isPopular = true,
        keywords = listOf("friend", "family", "social", "meetup", "hangout", "community", "group"),
    ),
    PHONE(
        "phone",
        HabitIconCategory.SOCIAL,
        keywords = listOf("call mom", "call dad", "mom", "dad", "parents", "family", "check in", "voice"),
    ),
    MESSAGE_CIRCLE(
        "message-circle",
        HabitIconCategory.SOCIAL,
        keywords = listOf("text", "message", "chat", "reply", "talk", "connect", "friend"),
    ),
    DOG(
        "dog",
        HabitIconCategory.SOCIAL,
        keywords = listOf("puppy", "walk dog", "walk the dog", "feed dog", "pet", "animal"),
    ),
    CAT(
        "cat",
        HabitIconCategory.SOCIAL,
        keywords = listOf("kitten", "litter", "feed cat", "pet", "animal"),
    ),
    PAW_PRINT(
        "paw-print",
        HabitIconCategory.SOCIAL,
        keywords = listOf("pet", "animal", "vet", "groom", "feed pet"),
    ),
    BABY(
        "baby",
        HabitIconCategory.SOCIAL,
        keywords = listOf("kids", "child", "children", "parenting", "play with kids", "bedtime story"),
    ),
    GIFT(
        "gift",
        HabitIconCategory.SOCIAL,
        keywords = listOf("donate", "charity", "give", "birthday", "generous", "present"),
    ),
    HAND_HEART(
        "hand-heart",
        HabitIconCategory.SOCIAL,
        keywords = listOf("charity", "help", "care", "donate", "community", "support"),
    ),
    HANDSHAKE(
        "handshake",
        HabitIconCategory.SOCIAL,
        keywords = listOf("network", "mentor", "meet", "collaborate", "team", "coffee chat"),
    ),
    MIC(
        "mic",
        HabitIconCategory.SOCIAL,
        keywords = listOf("speak", "voice", "speech", "presentation", "sing", "podcast", "public speaking"),
    ),
    TROPHY(
        "trophy",
        HabitIconCategory.SOCIAL,
        keywords = listOf("win", "competition", "achievement", "contest", "league", "sport"),
    ),
    PARTY_POPPER(
        "party-popper",
        HabitIconCategory.SOCIAL,
        keywords = listOf("fun", "reward", "event", "joy", "milestone", "party"),
    ),
    ;

    companion object {
        fun popular(): List<HabitIcon> = entries.filter { it.isPopular }

        fun byCategory(category: HabitIconCategory): List<HabitIcon> = entries.filter { it.category == category }
    }
}
