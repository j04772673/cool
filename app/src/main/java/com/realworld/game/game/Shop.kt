package com.realworld.game.game

/**
 * Garage shop catalogue. Buy with coins. Some items unlock abilities;
 * others are permanent upgrades or one-shot boosts.
 */
enum class ShopCategory { ABILITY, UPGRADE, BOOST, COSMETIC }

data class ShopItem(
    val id: String,
    val name: String,
    val description: String,
    val cost: Int,
    val category: ShopCategory,
    val minLevel: Int = 1,
    val abilityId: String? = null,
    val permanent: Boolean = true
)

object Shop {
    val items: List<ShopItem> = listOf(
        // --- Abilities (surprises) ---
        ShopItem(
            id = "ability_eagle_eye",
            name = "Eagle Eye",
            description = "Check-in radius grows by +25 m. Spot the drop from farther away.",
            cost = 120,
            category = ShopCategory.ABILITY,
            minLevel = 2,
            abilityId = "EAGLE_EYE"
        ),
        ShopItem(
            id = "ability_iron_legs",
            name = "Iron Legs",
            description = "Walking & running missions award +30% points.",
            cost = 150,
            category = ShopCategory.ABILITY,
            minLevel = 3,
            abilityId = "IRON_LEGS"
        ),
        ShopItem(
            id = "ability_night_owl",
            name = "Night Owl",
            description = "After 8 PM local time, completed missions grant +40% XP.",
            cost = 140,
            category = ShopCategory.ABILITY,
            minLevel = 4,
            abilityId = "NIGHT_OWL"
        ),
        ShopItem(
            id = "ability_second_wind",
            name = "Second Wind",
            description = "Once per day: next mission completion pays +50% coins. Auto-refreshes at midnight.",
            cost = 180,
            category = ShopCategory.ABILITY,
            minLevel = 5,
            abilityId = "SECOND_WIND"
        ),
        ShopItem(
            id = "ability_pathfinder",
            name = "Pathfinder",
            description = "Generated missions strongly avoid your hazard zones. Safer routes.",
            cost = 160,
            category = ShopCategory.ABILITY,
            minLevel = 6,
            abilityId = "PATHFINDER"
        ),
        ShopItem(
            id = "ability_lucky_crate",
            name = "Lucky Crate",
            description = "15% chance on mission complete to find a bonus coin stash (25–80 coins).",
            cost = 200,
            category = ShopCategory.ABILITY,
            minLevel = 7,
            abilityId = "LUCKY_CRATE"
        ),
        ShopItem(
            id = "ability_ghost_trail",
            name = "Ghost Trail",
            description = "While tracking, see a soft ETA and remaining distance to the next stop.",
            cost = 110,
            category = ShopCategory.ABILITY,
            minLevel = 2,
            abilityId = "GHOST_TRAIL"
        ),
        ShopItem(
            id = "ability_turbo_mark",
            name = "Turbo Mark",
            description = "Drop a temporary personal beacon on the map (tap & hold). Clears after 30 min.",
            cost = 90,
            category = ShopCategory.ABILITY,
            minLevel = 1,
            abilityId = "TURBO_MARK"
        ),
        // --- Permanent upgrades ---
        ShopItem(
            id = "upgrade_board_2",
            name = "Expanded Board +2",
            description = "Hold 2 extra missions on the board at once.",
            cost = 100,
            category = ShopCategory.UPGRADE,
            minLevel = 3
        ),
        ShopItem(
            id = "upgrade_board_4",
            name = "Expanded Board +4",
            description = "Hold 4 extra missions (stacks with +2 if owned).",
            cost = 220,
            category = ShopCategory.UPGRADE,
            minLevel = 8
        ),
        ShopItem(
            id = "upgrade_checkin_10",
            name = "Precision Antenna",
            description = "Permanent +10 m check-in tolerance.",
            cost = 130,
            category = ShopCategory.UPGRADE,
            minLevel = 4
        ),
        ShopItem(
            id = "upgrade_checkin_20",
            name = "Satellite Sync",
            description = "Permanent +20 m check-in tolerance (stacks).",
            cost = 280,
            category = ShopCategory.UPGRADE,
            minLevel = 12
        ),
        // --- Boosts (consumable-style, re-buyable) ---
        ShopItem(
            id = "boost_xp_hour",
            name = "XP Surge (1 mission)",
            description = "Your next completed mission grants double XP.",
            cost = 60,
            category = ShopCategory.BOOST,
            permanent = false
        ),
        ShopItem(
            id = "boost_coin_hour",
            name = "Coin Magnet (1 mission)",
            description = "Your next completed mission grants +75% coins.",
            cost = 70,
            category = ShopCategory.BOOST,
            permanent = false
        ),
        // --- Cosmetics ---
        ShopItem(
            id = "cosmetic_title_shadow",
            name = "Title: Shadow Runner",
            description = "Equip a flashy rank title on your profile.",
            cost = 80,
            category = ShopCategory.COSMETIC,
            minLevel = 5
        ),
        ShopItem(
            id = "cosmetic_title_storm",
            name = "Title: Storm Rider",
            description = "Equip a flashy rank title on your profile.",
            cost = 120,
            category = ShopCategory.COSMETIC,
            minLevel = 10
        )
    )

    fun byId(id: String): ShopItem? = items.firstOrNull { it.id == id }
}
