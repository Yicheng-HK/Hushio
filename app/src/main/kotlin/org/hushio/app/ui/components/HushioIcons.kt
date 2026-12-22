package org.hushio.app.ui.components

import androidx.annotation.DrawableRes
import org.hushio.app.R

/** Unified Tabler Icons v3.31.0 outline resource lookup for UI chrome & Explore tools. */
@DrawableRes
fun hushioUiIconRes(key: String): Int = when (key) {
    "rain", "cloud" -> R.drawable.ic_tabler_cloud
    "thunder" -> R.drawable.ic_tabler_cloud_storm
    "snow", "star" -> R.drawable.ic_tabler_sparkles
    "wave" -> R.drawable.ic_tabler_flower
    "night" -> R.drawable.ic_tabler_clock
    "focus" -> R.drawable.ic_tabler_headphones
    "music" -> R.drawable.ic_tabler_music
    "audio" -> R.drawable.ic_tabler_adjustments_horizontal
    "wind" -> R.drawable.ic_tabler_wind
    "timer" -> R.drawable.ic_tabler_alarm
    "note" -> R.drawable.ic_tabler_file_text
    else -> R.drawable.ic_tabler_wave_sine
}

/**
 * Returns the verified Tabler Icons v3.31.0 VectorDrawable resource ID for a sound or folder key.
 */
@DrawableRes
fun soundIconRes(key: String): Int = when (key) {
    // Built-in & Nature
    "umbrella" -> R.drawable.ic_tabler_umbrella
    "umbrella_2" -> R.drawable.ic_tabler_umbrella_2
    "umbrella_closed" -> R.drawable.ic_tabler_umbrella_closed
    "cloud_rain" -> R.drawable.ic_tabler_cloud_rain
    "cloud_storm" -> R.drawable.ic_tabler_cloud_storm
    "cloud_bolt" -> R.drawable.ic_tabler_cloud_bolt
    "cloud_fog" -> R.drawable.ic_tabler_cloud_fog
    "cloud_down" -> R.drawable.ic_tabler_cloud_down
    "storm" -> R.drawable.ic_tabler_storm
    "bolt" -> R.drawable.ic_tabler_bolt
    "campfire" -> R.drawable.ic_tabler_campfire
    "flame" -> R.drawable.ic_tabler_flame
    "feather" -> R.drawable.ic_tabler_feather
    "wind" -> R.drawable.ic_tabler_wind
    "tornado" -> R.drawable.ic_tabler_tornado
    "windmill" -> R.drawable.ic_tabler_windmill
    "sun_wind" -> R.drawable.ic_tabler_sun_wind
    "wind_elec" -> R.drawable.ic_tabler_wind_electricity
    "snowflake" -> R.drawable.ic_tabler_snowflake
    "snowman" -> R.drawable.ic_tabler_snowman
    "shoe" -> R.drawable.ic_tabler_shoe
    "kayak" -> R.drawable.ic_tabler_kayak
    "sailboat" -> R.drawable.ic_tabler_sailboat
    "ship" -> R.drawable.ic_tabler_ship
    "submarine" -> R.drawable.ic_tabler_submarine
    "ripple" -> R.drawable.ic_tabler_ripple
    "pool" -> R.drawable.ic_tabler_pool
    "beach" -> R.drawable.ic_tabler_beach
    "trees" -> R.drawable.ic_tabler_trees
    "tree" -> R.drawable.ic_tabler_tree
    "leaf" -> R.drawable.ic_tabler_leaf
    "plant_2" -> R.drawable.ic_tabler_plant_2
    "droplets" -> R.drawable.ic_tabler_droplets
    "droplet" -> R.drawable.ic_tabler_droplet
    "droplet_half" -> R.drawable.ic_tabler_droplet_half_2
    "mountain" -> R.drawable.ic_tabler_mountain
    "moon_stars" -> R.drawable.ic_tabler_moon_stars
    "moon" -> R.drawable.ic_tabler_moon
    "sun" -> R.drawable.ic_tabler_sun
    "tent" -> R.drawable.ic_tabler_tent
    "window" -> R.drawable.ic_tabler_window
    "home" -> R.drawable.ic_tabler_home
    "home_2" -> R.drawable.ic_tabler_home_2
    "glass" -> R.drawable.ic_tabler_glass
    "hanger" -> R.drawable.ic_tabler_hanger
    "shirt" -> R.drawable.ic_tabler_shirt

    // Animals (all 24x24 1.8px round-cap stroke outlines matching Tabler)
    "ani_sheep" -> R.drawable.ic_line_sheep
    "ani_cow" -> R.drawable.ic_line_cow
    "ani_owl" -> R.drawable.ic_line_owl
    "ani_beehive" -> R.drawable.ic_line_beehive
    "ani_frog" -> R.drawable.ic_line_frog
    "ani_whale" -> R.drawable.ic_line_whale
    "ani_wolf" -> R.drawable.ic_line_wolf
    "ani_bird" -> R.drawable.ic_line_bird
    "ani_bee" -> R.drawable.ic_line_bee
    "bug" -> R.drawable.ic_tabler_bug
    "butterfly" -> R.drawable.ic_tabler_butterfly
    "paw" -> R.drawable.ic_tabler_paw
    "dog" -> R.drawable.ic_tabler_dog
    "cat" -> R.drawable.ic_tabler_cat
    "horse" -> R.drawable.ic_tabler_horse
    "deer" -> R.drawable.ic_tabler_deer
    "bat" -> R.drawable.ic_tabler_bat
    "fish" -> R.drawable.ic_tabler_fish
    "egg" -> R.drawable.ic_tabler_egg
    "hexagon" -> R.drawable.ic_tabler_hexagon
    "cloud" -> R.drawable.ic_tabler_cloud
    "eye" -> R.drawable.ic_tabler_eye

    // Urban
    "road" -> R.drawable.ic_tabler_road
    "route" -> R.drawable.ic_tabler_route
    "ambulance" -> R.drawable.ic_tabler_ambulance
    "buildings" -> R.drawable.ic_tabler_buildings
    "building" -> R.drawable.ic_tabler_building
    "users" -> R.drawable.ic_tabler_users
    "traffic_lights" -> R.drawable.ic_tabler_traffic_lights
    "sparkles" -> R.drawable.ic_tabler_sparkles

    // Places
    "coffee" -> R.drawable.ic_tabler_coffee
    "cup" -> R.drawable.ic_tabler_cup
    "beer" -> R.drawable.ic_tabler_beer
    "glass_full" -> R.drawable.ic_tabler_glass_full
    "books" -> R.drawable.ic_tabler_books
    "book_2" -> R.drawable.ic_tabler_book_2
    "book" -> R.drawable.ic_tabler_book
    "briefcase" -> R.drawable.ic_tabler_briefcase
    "skyscraper" -> R.drawable.ic_tabler_building_skyscraper
    "store" -> R.drawable.ic_tabler_building_store
    "church" -> R.drawable.ic_tabler_building_church
    "monument" -> R.drawable.ic_tabler_building_monument
    "factory" -> R.drawable.ic_tabler_building_factory_2
    "crane" -> R.drawable.ic_tabler_crane
    "hammer" -> R.drawable.ic_tabler_hammer
    "scuba" -> R.drawable.ic_tabler_scuba_diving
    "shopping_cart" -> R.drawable.ic_tabler_shopping_cart
    "carousel" -> R.drawable.ic_tabler_carousel_horizontal
    "flask" -> R.drawable.ic_tabler_flask
    "wash_machine" -> R.drawable.ic_tabler_wash_machine
    "kitchen" -> R.drawable.ic_tabler_tools_kitchen_2
    "soup" -> R.drawable.ic_tabler_soup
    "airport" -> R.drawable.ic_tabler_plane_departure

    // Transport
    "car" -> R.drawable.ic_tabler_car
    "train" -> R.drawable.ic_tabler_train
    "bus" -> R.drawable.ic_tabler_bus
    "plane" -> R.drawable.ic_tabler_plane
    "plane_inflight" -> R.drawable.ic_tabler_plane_inflight
    "luggage" -> R.drawable.ic_tabler_luggage

    // Things
    "keyboard" -> R.drawable.ic_tabler_keyboard
    "writing" -> R.drawable.ic_tabler_writing
    "printer" -> R.drawable.ic_tabler_printer
    "file_text" -> R.drawable.ic_tabler_file_text
    "clock" -> R.drawable.ic_tabler_clock
    "clock_4" -> R.drawable.ic_tabler_clock_hour_4
    "bell" -> R.drawable.ic_tabler_bell
    "bell_ringing" -> R.drawable.ic_tabler_bell_ringing
    "bell_school" -> R.drawable.ic_tabler_bell_school
    "bowl" -> R.drawable.ic_tabler_bowl
    "propeller" -> R.drawable.ic_tabler_propeller
    "wash_dry" -> R.drawable.ic_tabler_wash_dry
    "wash" -> R.drawable.ic_tabler_wash
    "wash_eco" -> R.drawable.ic_tabler_wash_eco
    "presentation" -> R.drawable.ic_tabler_presentation
    "temperature" -> R.drawable.ic_tabler_temperature
    "circles" -> R.drawable.ic_tabler_circles
    "circle_dotted" -> R.drawable.ic_tabler_circle_dotted
    "radio" -> R.drawable.ic_tabler_radio
    "antenna" -> R.drawable.ic_tabler_antenna
    "disc" -> R.drawable.ic_tabler_disc
    "tape" -> R.drawable.ic_tabler_device_audio_tape
    "wiper" -> R.drawable.ic_tabler_wiper
    "ear" -> R.drawable.ic_tabler_ear
    "headphones" -> R.drawable.ic_tabler_headphones
    "guitar" -> R.drawable.ic_tabler_guitar_pick
    "piano" -> R.drawable.ic_tabler_piano
    "music" -> R.drawable.ic_tabler_music
    "zzz" -> R.drawable.ic_tabler_zzz
    "speaker" -> R.drawable.ic_tabler_device_speaker

    // Noise & misc
    "wave_sine" -> R.drawable.ic_tabler_wave_sine
    "wave_saw" -> R.drawable.ic_tabler_wave_saw_tool
    "wave_square" -> R.drawable.ic_tabler_wave_square
    "school" -> R.drawable.ic_tabler_school
    "cookie" -> R.drawable.ic_tabler_cookie
    "microphone" -> R.drawable.ic_tabler_microphone
    "folder" -> R.drawable.ic_tabler_folder
    "volume" -> R.drawable.ic_tabler_volume
    else -> R.drawable.ic_tabler_wave_sine
}

/**
 * Exact 1-to-1 Tabler icon resolver for every built-in, remote, and local sound.
 */
fun resolveSoundIconKey(
    id: String,
    title: String,
    categoryId: String = "",
    fallback: String = "wave_sine",
): String = when (id) {
    // Built-in 16
    "umbrella_rain" -> "umbrella"
    "heavy_rain" -> "cloud_rain"
    "thunder" -> "cloud_storm"
    "campfire" -> if (categoryId == "nature") "flame" else "campfire"
    "forest_birds" -> "ani_bird"
    "wind" -> "wind"
    "windmill" -> "windmill"
    "snow_walking" -> "snowflake"
    "rowing" -> "kayak"
    "drifting" -> "ripple"
    "library" -> if (categoryId == "places") "book_2" else "books"
    "morning_coffee" -> "coffee"
    "office" -> if (categoryId == "places") "skyscraper" else "briefcase"
    "keyboard" -> "keyboard"
    "typewriter" -> if (categoryId == "things") "printer" else "writing"
    "clock" -> if (categoryId == "things") "clock_4" else "clock"

    // Remote: nature
    "river" -> "ripple"
    "waves" -> "beach"
    "howling-wind" -> "tornado"
    "wind-in-trees" -> "trees"
    "waterfall" -> "droplets"
    "walk-in-snow" -> "snowman"
    "walk-on-leaves" -> "leaf"
    "walk-on-gravel" -> "mountain"
    "droplets" -> "droplet"
    "jungle" -> "tree"
    "field" -> "plant_2"
    "lake" -> "pool"
    "summer-night-insects" -> "moon_stars"

    // Remote: rain
    "light-rain" -> "droplet_half"
    "heavy-rain" -> "cloud_down"
    "rain-on-car-roof" -> "car"
    "rain-on-umbrella" -> "umbrella"
    "rain-on-tent" -> "tent"
    "rain-on-leaves" -> "leaf"
    "rain-on-raincoat" -> "shirt"
    "rain-on-windowsill" -> "window"
    "rain-on-wooden-house" -> "home_2"
    "thunderstorm" -> "cloud_bolt"
    "rain-while-driving" -> "road"
    "rain-on-empty-street" -> "building"
    "drizzle" -> "cloud_fog"
    "rain-on-eaves" -> "home"
    "dripping-eaves" -> "droplets"
    "heavy-rain-on-glass" -> "glass"
    "rain-on-awning" -> "umbrella_2"
    "light-rain-with-wind" -> "sun_wind"
    "streaming-rain" -> "storm"
    "bright-rain" -> "sun"
    "rain-on-ceiling" -> "umbrella_closed"

    // Remote: urban
    "highway" -> "road"
    "road" -> "route"
    "ambulance-siren" -> "ambulance"
    "busy-street" -> "buildings"
    "crowd" -> "users"
    "traffic" -> "traffic_lights"
    "fireworks" -> "sparkles"

    // Remote: places
    "cafe" -> "cup"
    "airport" -> "airport"
    "church" -> "church"
    "temple" -> "monument"
    "construction-site" -> "crane"
    "underwater" -> "scuba"
    "crowded-bar" -> "beer"
    "night-village" -> "moon"
    "subway-station" -> "train"
    "supermarket" -> "shopping_cart"
    "carousel" -> "carousel"
    "laboratory" -> "flask"
    "laundry-room" -> "wash_machine"
    "restaurant" -> "kitchen"
    "kitchen" -> "soup"

    // Remote: transport
    "train" -> "train"
    "inside-a-train" -> "luggage"
    "airplane" -> "plane"
    "submarine" -> "submarine"
    "sailboat" -> "sailboat"
    "rowing-boat" -> "ship"

    // Remote: things
    "paper" -> "file_text"
    "wind-chimes" -> "bell_ringing"
    "singing-bowl" -> "bowl"
    "ceiling-fan" -> "propeller"
    "dryer" -> "wash_dry"
    "slide-projector" -> "presentation"
    "boiling-water" -> "temperature"
    "bubbles" -> "circles"
    "tuning-radio" -> "radio"
    "morse-code" -> "antenna"
    "washing-machine" -> "wash"
    "vinyl-effect" -> "disc"
    "windshield-wipers" -> "wiper"
    "ear-cleaning-1" -> "ear"
    "ear-cleaning-2" -> "headphones"
    "guitar" -> "guitar"
    "light-piano" -> "piano"
    "elegant-piano" -> "piano"
    "guzheng" -> "music"
    "meditation-harp" -> "sparkles"
    "daydream" -> "zzz"
    "fan" -> "wind_elec"

    // Remote: noise
    "white-noise" -> "wave_sine"
    "pink-noise" -> "wave_saw"
    "brown-noise" -> "wave_square"
    "study" -> "school"
    "eating-chips" -> "cookie"
    "piano" -> "piano"

    // Remote: animals
    "birds" -> "ani_bird"
    "seagulls" -> "feather"
    "crickets" -> "bug"
    "wolf" -> "ani_wolf"
    "owl" -> "ani_owl"
    "frog" -> "ani_frog"
    "dog-barking" -> "dog"
    "horse-gallop" -> "horse"
    "cat-purring" -> "cat"
    "crows" -> "bat"
    "whale" -> "ani_whale"
    "beehive" -> "ani_beehive"
    "woodpecker" -> "tree"
    "chickens" -> "egg"
    "cows" -> "ani_cow"
    "sheep" -> "ani_sheep"

    // Folder icons & fallbacks
    else -> when {
        categoryId == "nature" -> "trees"
        categoryId == "rain" -> "cloud_rain"
        categoryId == "animals" -> "paw"
        categoryId == "urban" -> "buildings"
        categoryId == "places" -> "store"
        categoryId == "transport" -> "train"
        categoryId == "things" -> "keyboard"
        categoryId == "noise" -> "wave_sine"
        else -> fallback
    }
}

fun builtinCategoryId(soundId: String): String = when (soundId) {
    "umbrella_rain", "heavy_rain", "thunder" -> "rain"
    "forest_birds" -> "animals"
    "library", "morning_coffee", "office" -> "places"
    "keyboard", "typewriter", "clock" -> "things"
    else -> "nature"
}
