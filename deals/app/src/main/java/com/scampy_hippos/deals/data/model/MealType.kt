package com.scampy_hippos.deals.data.model

/**
 * The home screen's meal-type buttons. TheMealDB has Breakfast and Dessert categories but no
 * Lunch or Dinner, so those browse a few fitting categories instead.
 * Searching one of these words (e.g. "dessert") browses the categories rather than matching names,
 * since hardly any recipe is named after its meal.
 */
enum class MealType(val label: String, val categories: List<String>) {
    BREAKFAST("Breakfast", listOf("Breakfast")),
    LUNCH("Lunch", listOf("Starter", "Side", "Vegetarian", "Pasta")),
    DINNER("Dinner", listOf("Chicken", "Beef", "Seafood", "Pork", "Lamb")),
    DESSERT("Dessert", listOf("Dessert"));

    companion object {
        /** The meal type a search is for, e.g. " Dessert " -> DESSERT, or null for an ordinary search. */
        fun fromQuery(query: String): MealType? = entries.firstOrNull { it.label.equals(query.trim(), ignoreCase = true) }
    }
}
