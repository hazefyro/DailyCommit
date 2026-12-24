package dev.fyro.dailycommit.text

import dev.fyro.dailycommit.model.HabitColor
import dev.fyro.dailycommit.model.HabitIcon
import dev.fyro.dailycommit.model.HabitIconCategory
import dev.fyro.dailycommit.model.HabitIconSearch
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.color_amber
import dev.fyro.dailycommit.resources.color_blue
import dev.fyro.dailycommit.resources.color_cobalt
import dev.fyro.dailycommit.resources.color_coral
import dev.fyro.dailycommit.resources.color_emerald
import dev.fyro.dailycommit.resources.color_flame
import dev.fyro.dailycommit.resources.color_forest
import dev.fyro.dailycommit.resources.color_fuchsia
import dev.fyro.dailycommit.resources.color_gold
import dev.fyro.dailycommit.resources.color_indigo
import dev.fyro.dailycommit.resources.color_jade
import dev.fyro.dailycommit.resources.color_lavender
import dev.fyro.dailycommit.resources.color_lime
import dev.fyro.dailycommit.resources.color_orchid
import dev.fyro.dailycommit.resources.color_rose
import dev.fyro.dailycommit.resources.color_sage
import dev.fyro.dailycommit.resources.color_sand
import dev.fyro.dailycommit.resources.color_sky
import dev.fyro.dailycommit.resources.color_slate
import dev.fyro.dailycommit.resources.color_stone
import dev.fyro.dailycommit.resources.color_tangerine
import dev.fyro.dailycommit.resources.color_teal
import dev.fyro.dailycommit.resources.color_terracotta
import dev.fyro.dailycommit.resources.color_violet
import dev.fyro.dailycommit.resources.icon_activity
import dev.fyro.dailycommit.resources.icon_alarm_clock
import dev.fyro.dailycommit.resources.icon_apple
import dev.fyro.dailycommit.resources.icon_baby
import dev.fyro.dailycommit.resources.icon_ban
import dev.fyro.dailycommit.resources.icon_bed
import dev.fyro.dailycommit.resources.icon_bike
import dev.fyro.dailycommit.resources.icon_book_open
import dev.fyro.dailycommit.resources.icon_bookmark
import dev.fyro.dailycommit.resources.icon_brain
import dev.fyro.dailycommit.resources.icon_briefcase
import dev.fyro.dailycommit.resources.icon_calendar_days
import dev.fyro.dailycommit.resources.icon_camera
import dev.fyro.dailycommit.resources.icon_car
import dev.fyro.dailycommit.resources.icon_carrot
import dev.fyro.dailycommit.resources.icon_cat
import dev.fyro.dailycommit.resources.icon_category_focus
import dev.fyro.dailycommit.resources.icon_category_food
import dev.fyro.dailycommit.resources.icon_category_health
import dev.fyro.dailycommit.resources.icon_category_home
import dev.fyro.dailycommit.resources.icon_category_life
import dev.fyro.dailycommit.resources.icon_category_social
import dev.fyro.dailycommit.resources.icon_check_square
import dev.fyro.dailycommit.resources.icon_chef_hat
import dev.fyro.dailycommit.resources.icon_clapperboard
import dev.fyro.dailycommit.resources.icon_clock
import dev.fyro.dailycommit.resources.icon_code
import dev.fyro.dailycommit.resources.icon_coffee
import dev.fyro.dailycommit.resources.icon_compass
import dev.fyro.dailycommit.resources.icon_cookie
import dev.fyro.dailycommit.resources.icon_cup_soda
import dev.fyro.dailycommit.resources.icon_dog
import dev.fyro.dailycommit.resources.icon_droplet
import dev.fyro.dailycommit.resources.icon_dumbbell
import dev.fyro.dailycommit.resources.icon_egg
import dev.fyro.dailycommit.resources.icon_eye
import dev.fyro.dailycommit.resources.icon_fan
import dev.fyro.dailycommit.resources.icon_fish
import dev.fyro.dailycommit.resources.icon_flame
import dev.fyro.dailycommit.resources.icon_flower_2
import dev.fyro.dailycommit.resources.icon_footprints
import dev.fyro.dailycommit.resources.icon_gamepad_2
import dev.fyro.dailycommit.resources.icon_gift
import dev.fyro.dailycommit.resources.icon_git_branch
import dev.fyro.dailycommit.resources.icon_graduation_cap
import dev.fyro.dailycommit.resources.icon_hand_heart
import dev.fyro.dailycommit.resources.icon_handshake
import dev.fyro.dailycommit.resources.icon_headphones
import dev.fyro.dailycommit.resources.icon_heart
import dev.fyro.dailycommit.resources.icon_heart_pulse
import dev.fyro.dailycommit.resources.icon_home
import dev.fyro.dailycommit.resources.icon_hourglass
import dev.fyro.dailycommit.resources.icon_key_round
import dev.fyro.dailycommit.resources.icon_lamp
import dev.fyro.dailycommit.resources.icon_languages
import dev.fyro.dailycommit.resources.icon_laptop
import dev.fyro.dailycommit.resources.icon_leaf
import dev.fyro.dailycommit.resources.icon_lightbulb
import dev.fyro.dailycommit.resources.icon_mail
import dev.fyro.dailycommit.resources.icon_message_circle
import dev.fyro.dailycommit.resources.icon_mic
import dev.fyro.dailycommit.resources.icon_moon
import dev.fyro.dailycommit.resources.icon_mountain
import dev.fyro.dailycommit.resources.icon_music
import dev.fyro.dailycommit.resources.icon_notebook_pen
import dev.fyro.dailycommit.resources.icon_package
import dev.fyro.dailycommit.resources.icon_palette
import dev.fyro.dailycommit.resources.icon_party_popper
import dev.fyro.dailycommit.resources.icon_paw_print
import dev.fyro.dailycommit.resources.icon_pencil
import dev.fyro.dailycommit.resources.icon_person_standing
import dev.fyro.dailycommit.resources.icon_phone
import dev.fyro.dailycommit.resources.icon_piggy_bank
import dev.fyro.dailycommit.resources.icon_pill
import dev.fyro.dailycommit.resources.icon_pizza
import dev.fyro.dailycommit.resources.icon_plane
import dev.fyro.dailycommit.resources.icon_recycle
import dev.fyro.dailycommit.resources.icon_salad
import dev.fyro.dailycommit.resources.icon_scale
import dev.fyro.dailycommit.resources.icon_shirt
import dev.fyro.dailycommit.resources.icon_shopping_cart
import dev.fyro.dailycommit.resources.icon_shower_head
import dev.fyro.dailycommit.resources.icon_smile
import dev.fyro.dailycommit.resources.icon_sofa
import dev.fyro.dailycommit.resources.icon_soup
import dev.fyro.dailycommit.resources.icon_sparkles
import dev.fyro.dailycommit.resources.icon_spray_can
import dev.fyro.dailycommit.resources.icon_sprout
import dev.fyro.dailycommit.resources.icon_star
import dev.fyro.dailycommit.resources.icon_stethoscope
import dev.fyro.dailycommit.resources.icon_sun
import dev.fyro.dailycommit.resources.icon_target
import dev.fyro.dailycommit.resources.icon_terminal
import dev.fyro.dailycommit.resources.icon_timer
import dev.fyro.dailycommit.resources.icon_trash_2
import dev.fyro.dailycommit.resources.icon_trending_up
import dev.fyro.dailycommit.resources.icon_trophy
import dev.fyro.dailycommit.resources.icon_users
import dev.fyro.dailycommit.resources.icon_utensils
import dev.fyro.dailycommit.resources.icon_wallet
import dev.fyro.dailycommit.resources.icon_washing_machine
import dev.fyro.dailycommit.resources.icon_waves
import dev.fyro.dailycommit.resources.icon_wheat
import dev.fyro.dailycommit.resources.icon_wind
import dev.fyro.dailycommit.resources.icon_wine
import dev.fyro.dailycommit.resources.icon_wrench
import org.jetbrains.compose.resources.ResourceEnvironment
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.getSystemResourceEnvironment

private val ICON_NAMES: Map<HabitIcon, StringResource> =
    mapOf(
        HabitIcon.TERMINAL to Res.string.icon_terminal,
        HabitIcon.GIT_BRANCH to Res.string.icon_git_branch,
        HabitIcon.BOOK_OPEN to Res.string.icon_book_open,
        HabitIcon.PENCIL to Res.string.icon_pencil,
        HabitIcon.LANGUAGES to Res.string.icon_languages,
        HabitIcon.GRADUATION_CAP to Res.string.icon_graduation_cap,
        HabitIcon.CODE to Res.string.icon_code,
        HabitIcon.LAPTOP to Res.string.icon_laptop,
        HabitIcon.NOTEBOOK_PEN to Res.string.icon_notebook_pen,
        HabitIcon.CHECK_SQUARE to Res.string.icon_check_square,
        HabitIcon.CALENDAR_DAYS to Res.string.icon_calendar_days,
        HabitIcon.TARGET to Res.string.icon_target,
        HabitIcon.LIGHTBULB to Res.string.icon_lightbulb,
        HabitIcon.CLOCK to Res.string.icon_clock,
        HabitIcon.HOURGLASS to Res.string.icon_hourglass,
        HabitIcon.BRIEFCASE to Res.string.icon_briefcase,
        HabitIcon.MAIL to Res.string.icon_mail,
        HabitIcon.BOOKMARK to Res.string.icon_bookmark,
        HabitIcon.ACTIVITY to Res.string.icon_activity,
        HabitIcon.DUMBBELL to Res.string.icon_dumbbell,
        HabitIcon.BIKE to Res.string.icon_bike,
        HabitIcon.FOOTPRINTS to Res.string.icon_footprints,
        HabitIcon.TIMER to Res.string.icon_timer,
        HabitIcon.HEART_PULSE to Res.string.icon_heart_pulse,
        HabitIcon.DROPLET to Res.string.icon_droplet,
        HabitIcon.PILL to Res.string.icon_pill,
        HabitIcon.MOON to Res.string.icon_moon,
        HabitIcon.FLAME to Res.string.icon_flame,
        HabitIcon.WAVES to Res.string.icon_waves,
        HabitIcon.MOUNTAIN to Res.string.icon_mountain,
        HabitIcon.PERSON_STANDING to Res.string.icon_person_standing,
        HabitIcon.STETHOSCOPE to Res.string.icon_stethoscope,
        HabitIcon.SCALE to Res.string.icon_scale,
        HabitIcon.SHOWER_HEAD to Res.string.icon_shower_head,
        HabitIcon.ALARM_CLOCK to Res.string.icon_alarm_clock,
        HabitIcon.SMILE to Res.string.icon_smile,
        HabitIcon.EYE to Res.string.icon_eye,
        HabitIcon.BAN to Res.string.icon_ban,
        HabitIcon.COFFEE to Res.string.icon_coffee,
        HabitIcon.APPLE to Res.string.icon_apple,
        HabitIcon.SALAD to Res.string.icon_salad,
        HabitIcon.UTENSILS to Res.string.icon_utensils,
        HabitIcon.CHEF_HAT to Res.string.icon_chef_hat,
        HabitIcon.CUP_SODA to Res.string.icon_cup_soda,
        HabitIcon.WINE to Res.string.icon_wine,
        HabitIcon.CARROT to Res.string.icon_carrot,
        HabitIcon.EGG to Res.string.icon_egg,
        HabitIcon.FISH to Res.string.icon_fish,
        HabitIcon.SOUP to Res.string.icon_soup,
        HabitIcon.COOKIE to Res.string.icon_cookie,
        HabitIcon.PIZZA to Res.string.icon_pizza,
        HabitIcon.WHEAT to Res.string.icon_wheat,
        HabitIcon.HOME to Res.string.icon_home,
        HabitIcon.BED to Res.string.icon_bed,
        HabitIcon.SPARKLES to Res.string.icon_sparkles,
        HabitIcon.SPRAY_CAN to Res.string.icon_spray_can,
        HabitIcon.TRASH_2 to Res.string.icon_trash_2,
        HabitIcon.SHIRT to Res.string.icon_shirt,
        HabitIcon.SPROUT to Res.string.icon_sprout,
        HabitIcon.WRENCH to Res.string.icon_wrench,
        HabitIcon.KEY_ROUND to Res.string.icon_key_round,
        HabitIcon.LAMP to Res.string.icon_lamp,
        HabitIcon.SHOPPING_CART to Res.string.icon_shopping_cart,
        HabitIcon.PACKAGE to Res.string.icon_package,
        HabitIcon.RECYCLE to Res.string.icon_recycle,
        HabitIcon.WASHING_MACHINE to Res.string.icon_washing_machine,
        HabitIcon.FAN to Res.string.icon_fan,
        HabitIcon.SOFA to Res.string.icon_sofa,
        HabitIcon.BRAIN to Res.string.icon_brain,
        HabitIcon.HEADPHONES to Res.string.icon_headphones,
        HabitIcon.MUSIC to Res.string.icon_music,
        HabitIcon.CAMERA to Res.string.icon_camera,
        HabitIcon.WALLET to Res.string.icon_wallet,
        HabitIcon.LEAF to Res.string.icon_leaf,
        HabitIcon.SUN to Res.string.icon_sun,
        HabitIcon.WIND to Res.string.icon_wind,
        HabitIcon.FLOWER_2 to Res.string.icon_flower_2,
        HabitIcon.PALETTE to Res.string.icon_palette,
        HabitIcon.PIGGY_BANK to Res.string.icon_piggy_bank,
        HabitIcon.TRENDING_UP to Res.string.icon_trending_up,
        HabitIcon.COMPASS to Res.string.icon_compass,
        HabitIcon.PLANE to Res.string.icon_plane,
        HabitIcon.CAR to Res.string.icon_car,
        HabitIcon.GAMEPAD_2 to Res.string.icon_gamepad_2,
        HabitIcon.CLAPPERBOARD to Res.string.icon_clapperboard,
        HabitIcon.STAR to Res.string.icon_star,
        HabitIcon.HEART to Res.string.icon_heart,
        HabitIcon.USERS to Res.string.icon_users,
        HabitIcon.PHONE to Res.string.icon_phone,
        HabitIcon.MESSAGE_CIRCLE to Res.string.icon_message_circle,
        HabitIcon.DOG to Res.string.icon_dog,
        HabitIcon.CAT to Res.string.icon_cat,
        HabitIcon.PAW_PRINT to Res.string.icon_paw_print,
        HabitIcon.BABY to Res.string.icon_baby,
        HabitIcon.GIFT to Res.string.icon_gift,
        HabitIcon.HAND_HEART to Res.string.icon_hand_heart,
        HabitIcon.HANDSHAKE to Res.string.icon_handshake,
        HabitIcon.MIC to Res.string.icon_mic,
        HabitIcon.TROPHY to Res.string.icon_trophy,
        HabitIcon.PARTY_POPPER to Res.string.icon_party_popper,
    )

private val CATEGORY_NAMES: Map<HabitIconCategory, StringResource> =
    mapOf(
        HabitIconCategory.FOCUS to Res.string.icon_category_focus,
        HabitIconCategory.HEALTH to Res.string.icon_category_health,
        HabitIconCategory.FOOD to Res.string.icon_category_food,
        HabitIconCategory.HOME to Res.string.icon_category_home,
        HabitIconCategory.LIFE to Res.string.icon_category_life,
        HabitIconCategory.SOCIAL to Res.string.icon_category_social,
    )

private val COLOR_NAMES: Map<HabitColor, StringResource> =
    mapOf(
        HabitColor.CORAL to Res.string.color_coral,
        HabitColor.FLAME to Res.string.color_flame,
        HabitColor.TANGERINE to Res.string.color_tangerine,
        HabitColor.AMBER to Res.string.color_amber,
        HabitColor.GOLD to Res.string.color_gold,
        HabitColor.LIME to Res.string.color_lime,
        HabitColor.FOREST to Res.string.color_forest,
        HabitColor.EMERALD to Res.string.color_emerald,
        HabitColor.JADE to Res.string.color_jade,
        HabitColor.TEAL to Res.string.color_teal,
        HabitColor.SKY to Res.string.color_sky,
        HabitColor.BLUE to Res.string.color_blue,
        HabitColor.COBALT to Res.string.color_cobalt,
        HabitColor.INDIGO to Res.string.color_indigo,
        HabitColor.LAVENDER to Res.string.color_lavender,
        HabitColor.VIOLET to Res.string.color_violet,
        HabitColor.FUCHSIA to Res.string.color_fuchsia,
        HabitColor.ORCHID to Res.string.color_orchid,
        HabitColor.ROSE to Res.string.color_rose,
        HabitColor.TERRACOTTA to Res.string.color_terracotta,
        HabitColor.SAND to Res.string.color_sand,
        HabitColor.SAGE to Res.string.color_sage,
        HabitColor.SLATE to Res.string.color_slate,
        HabitColor.STONE to Res.string.color_stone,
    )

/** Reads the names of all icons, so do not call it on the main thread. */
internal suspend fun loadHabitIconSearch(
    environment: ResourceEnvironment = getSystemResourceEnvironment(),
): HabitIconSearch =
    HabitIconSearch(
        names = HabitIcon.entries.associateWith { getString(environment, it.label) },
        categoryNames = HabitIconCategory.entries.associateWith { getString(environment, it.label) },
    )

internal val HabitIcon.label: StringResource
    get() = ICON_NAMES.getValue(this)

internal val HabitIconCategory.label: StringResource
    get() = CATEGORY_NAMES.getValue(this)

internal val HabitColor.label: StringResource
    get() = COLOR_NAMES.getValue(this)
