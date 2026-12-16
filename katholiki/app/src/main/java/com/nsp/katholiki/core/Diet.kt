/*
 * KATHOLIKI — a lightweight Catholic faith companion.
 * By New Spark Productions (NSP19). Released into the public domain (The Unlicense). See LICENSE.
 */

package com.nsp.katholiki.core

/**
 * Meal planning with foods named in Scripture. These are suggestions for simple, traditional
 * eating, not medical or nutritional advice.
 */
object Diet {
    enum class Style(val title: String, val basis: String, val about: String) {
        BIBLICAL("Foods of the Bible", "Deuteronomy 8:7–9; Ezekiel 4:9; Numbers 11:5",
            "Bread and grains, pulses, olive oil, fish, fruit, vegetables, milk and honey; meat now and then."),
        SEVEN_SPECIES("Seven species", "Deuteronomy 8:8",
            "Meals built around wheat, barley, grapes, figs, pomegranates, olives (oil) and dates (honey)."),
        DANIEL("Daniel diet", "Daniel 1:12–16",
            "Plants only: vegetables, fruit, grains, pulses, nuts and water."),
        LEVITICAL("Levitical (clean foods)", "Leviticus 11; Deuteronomy 14",
            "Only the animals the Law of Moses calls clean: no pork or shellfish. Christians are free from these laws (Mark 7:19; Acts 10:15); some keep them by choice."),
    }

    enum class Meal { BREAKFAST, LUNCH, SUPPER }

    /** A dish; [tags] say what it contains: "meat", "pork", "fish", "shellfish", "dairy", "egg". */
    data class Dish(val name: String, val meal: Meal, val ingredients: List<String>, val verse: String, val tags: Set<String> = emptySet()) {
        val plantOnly: Boolean get() = tags.none { it in setOf("meat", "pork", "fish", "shellfish", "dairy", "egg") }
    }

    val dishes = listOf(
        Dish("Barley porridge with dates and honey", Meal.BREAKFAST, listOf("barley", "dates", "honey"), "Deuteronomy 8:8"),
        Dish("Wholegrain bread with olive oil and figs", Meal.BREAKFAST, listOf("wholegrain bread", "olive oil", "figs"), "1 Samuel 25:18"),
        Dish("Yoghurt with pomegranate and almonds", Meal.BREAKFAST, listOf("yoghurt", "pomegranate", "almonds"), "Genesis 43:11", setOf("dairy")),
        Dish("Boiled eggs with bread and cucumber", Meal.BREAKFAST, listOf("eggs", "bread", "cucumber"), "Luke 11:12", setOf("egg")),
        Dish("Millet and sorghum porridge with honey", Meal.BREAKFAST, listOf("millet", "sorghum flour", "honey"), "Ezekiel 4:9"),
        Dish("Raisin cakes and fresh grapes", Meal.BREAKFAST, listOf("raisins", "grapes", "flour"), "1 Samuel 30:12"),
        Dish("Oat and barley flatbread with nut butter", Meal.BREAKFAST, listOf("oats", "barley flour", "groundnuts"), "Genesis 43:11"),
        Dish("Lentil stew (Jacob's pottage)", Meal.LUNCH, listOf("red lentils", "onion", "garlic", "cumin"), "Genesis 25:34"),
        Dish("Ezekiel bread with bean soup", Meal.LUNCH, listOf("wheat", "barley", "beans", "lentils", "millet", "spelt"), "Ezekiel 4:9"),
        Dish("Grilled fish with flatbread", Meal.LUNCH, listOf("tilapia or other fish", "flatbread", "lemon"), "John 21:9", setOf("fish")),
        Dish("Chickpea salad with olives and herbs", Meal.LUNCH, listOf("chickpeas", "olives", "cucumber", "mint", "olive oil"), "Numbers 11:5"),
        Dish("Vegetable and bean broth", Meal.LUNCH, listOf("beans", "leeks", "onions", "carrots"), "Daniel 1:12"),
        Dish("Cheese, bread and grapes", Meal.LUNCH, listOf("cheese", "bread", "grapes"), "1 Samuel 17:18", setOf("dairy")),
        Dish("Sukuma wiki (greens) with ugali", Meal.LUNCH, listOf("kale/collard greens", "maize flour", "onion", "tomato"), "Genesis 1:29"),
        Dish("Githeri (maize and beans)", Meal.LUNCH, listOf("maize", "beans", "onion"), "Ruth 2:14"),
        Dish("Roast lamb with bitter herbs", Meal.SUPPER, listOf("lamb", "endive or other bitter greens", "flatbread"), "Exodus 12:8", setOf("meat")),
        Dish("Fish and loaves", Meal.SUPPER, listOf("fish", "barley loaves"), "John 6:9", setOf("fish")),
        Dish("Goat or beef stew with vegetables", Meal.SUPPER, listOf("goat or beef", "onions", "carrots", "potatoes"), "Luke 15:23", setOf("meat")),
        Dish("Chicken with olive oil and herbs", Meal.SUPPER, listOf("chicken", "olive oil", "garlic", "coriander"), "1 Kings 4:23", setOf("meat")),
        Dish("Bean and lentil curry with rice", Meal.SUPPER, listOf("beans", "lentils", "rice", "onion", "garlic"), "2 Samuel 17:28"),
        Dish("Roasted vegetables with barley", Meal.SUPPER, listOf("barley", "squash", "onions", "leeks"), "Numbers 11:5"),
        Dish("Mukimo (greens, potatoes, peas)", Meal.SUPPER, listOf("potatoes", "peas", "pumpkin leaves", "maize"), "Genesis 9:3"),
        Dish("Fish stew with tomatoes", Meal.SUPPER, listOf("fish", "tomatoes", "onion", "garlic"), "Luke 24:42", setOf("fish")),
        Dish("Lentil and vegetable soup with bread", Meal.SUPPER, listOf("lentils", "carrots", "celery", "bread"), "Daniel 10:3"),
        Dish("Pork and beans", Meal.SUPPER, listOf("pork", "beans"), "Acts 10:15", setOf("meat", "pork")),
    )

    data class DayMenu(val day: Day, val meals: Map<Meal, Dish?>, val note: String)

    private fun allowed(style: Style, dish: Dish): Boolean = when (style) {
        Style.DANIEL -> dish.plantOnly
        Style.LEVITICAL -> "pork" !in dish.tags && "shellfish" !in dish.tags
        Style.SEVEN_SPECIES -> dish.ingredients.any { i ->
            listOf("wheat", "barley", "grape", "raisin", "fig", "pomegranate", "olive", "date", "honey", "bread", "flour").any { it in i }
        }
        Style.BIBLICAL -> "pork" !in dish.tags && "shellfish" !in dish.tags
    }

    /**
     * A menu for each of [days] days from [start]: meals rotate so no dish repeats two days running;
     * on [fastDays] the meals follow that day's fasting rule, and Fridays have no meat when
     * [meatlessFridays] is on.
     */
    fun plan(style: Style, start: Day, days: Int, fastDays: Map<Day, Fasting.Rule> = emptyMap(), meatlessFridays: Boolean = true): List<DayMenu> {
        require(days in 1..366)
        val byMeal = Meal.values().associateWith { m -> dishes.filter { it.meal == m && allowed(style, it) } }
        return (0 until days).map { i ->
            val day = start + i
            val rule = fastDays[day]
            val noMeat = (meatlessFridays && day.dayOfWeek == Day.FRIDAY) || rule != null
            val meals = Meal.values().associateWith { meal ->
                val options = byMeal.getValue(meal).filter { !noMeat || "meat" !in it.tags }
                    .filter { rule != Fasting.Rule.DANIEL || it.plantOnly }
                when {
                    options.isEmpty() -> null
                    rule == Fasting.Rule.UNTIL_NOON && meal == Meal.BREAKFAST -> null
                    rule == Fasting.Rule.UNTIL_EVENING && meal != Meal.SUPPER -> null
                    rule == Fasting.Rule.ONE_MEAL && meal != Meal.SUPPER -> null
                    else -> options[(i + meal.ordinal * 3) % options.size]
                }
            }
            val note = when {
                rule != null -> "${rule.title}: ${rule.detail}"
                noMeat -> "Friday: no meat."
                else -> ""
            }
            DayMenu(day, meals, note)
        }
    }

    /** Everything to buy for [menus], with how many meals need it. */
    fun shoppingList(menus: List<DayMenu>): List<Pair<String, Int>> =
        menus.flatMap { m -> m.meals.values.filterNotNull().flatMap { it.ingredients } }
            .groupingBy { it }.eachCount().toList().sortedBy { it.first }

    const val NOTE = "These menus are simple suggestions inspired by Scripture, not medical or dietary advice. " +
        "Adjust them for allergies, health conditions, age and pregnancy, and ask a doctor or dietitian when unsure."
}
