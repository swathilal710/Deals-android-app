package com.scampy_hippos.deals.data.model

/**
 * Pantry sections, each with a few everyday staples the user can tap on and off.
 * Staple names follow TheMealDB's ingredient names, so "You can make..." finds recipes for them.
 * Kept short on purpose - anything else is added by typing it (the + button).
 */
enum class PantryCategory(val label: String, val staples: List<String>, private val keywords: List<String>) {
    DAIRY(
        "Dairy & Eggs",
        listOf("Eggs", "Milk", "Butter", "Cheese", "Yogurt", "Cream"),
        listOf("egg", "milk", "butter", "cheese", "cheddar", "mozzarella", "parmesan", "feta", "yogurt", "yoghurt", "cream")
    ),
    PRODUCE(
        "Fruit & Veg",
        listOf("Onion", "Garlic", "Potatoes", "Carrots", "Tomatoes", "Lemon", "Bananas", "Apples"),
        listOf(
            "onion", "garlic", "potato", "carrot", "tomato", "lemon", "lime", "banana", "apple", "orange",
            "berry", "strawberry", "blueberry", "raspberry", "grape", "spinach", "lettuce", "broccoli", "celery", "cucumber", "mushroom",
            "bell pepper", "red pepper", "green pepper", "green bean", "zucchini", "cabbage", "avocado", "ginger", "pear", "peas", "corn"
        )
    ),
    GRAINS(
        "Grains & Bread",
        listOf("Rice", "Pasta", "Flour", "Bread", "Oats"),
        listOf("rice", "pasta", "spaghetti", "noodle", "flour", "bread", "oat", "cereal", "tortilla", "couscous", "quinoa")
    ),
    PROTEIN(
        "Protein",
        listOf("Chicken", "Beef", "Tofu", "Beans", "Tuna"),
        listOf(
            "chicken", "beef", "pork", "bacon", "ham", "sausage", "turkey", "lamb", "fish", "salmon", "tuna",
            "shrimp", "prawn", "tofu", "bean", "lentil", "chickpea"
        )
    ),
    STAPLES(
        "Pantry Staples",
        listOf("Salt", "Black Pepper", "Sugar", "Olive Oil", "Soy Sauce", "Honey"),
        listOf(
            "salt", "black pepper", "sugar", "oil", "vinegar", "peanut butter", "soy sauce", "honey", "ketchup", "mustard",
            "mayo", "stock", "broth", "baking", "yeast", "spice", "cinnamon", "paprika", "cumin", "oregano"
        )
    ),
    OTHER("Other", emptyList(), emptyList());

    companion object {
        /**
         * Which section an item belongs in, from its name: a staple's own section, else the first
         * section with a matching word ("cheddar" -> Dairy, "bell pepper" -> Fruit & Veg), else Other.
         */
        fun of(itemName: String): PantryCategory {
            val name = normalize(itemName)
            if (name.isEmpty()) return OTHER
            entries.firstOrNull { category -> category.staples.any { normalize(it) == name } }?.let { return it }
            // Longer keywords first, so "black pepper" wins over a shorter word in another section
            return entries
                .flatMap { category -> category.keywords.map { it to category } }
                .sortedByDescending { it.first.length }
                .firstOrNull { (keyword, _) -> containsWord(name, normalize(keyword)) }
                ?.second ?: OTHER
        }

        /** True if [itemName] is the same food as [staple] ("egg" and "Eggs", "olive oil" and "Olive Oil"). */
        fun isSameItem(itemName: String, staple: String): Boolean = normalize(itemName) == normalize(staple)

        /** Lowercase, single spaces, and each word's plural ending trimmed ("Tomatoes" -> "tomato"). */
        internal fun normalize(text: String): String =
            text.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ") { singular(it) }

        private fun singular(word: String): String = when {
            word.length > 4 && word.endsWith("oes") -> word.dropLast(2)       // tomatoes, potatoes
            word.length > 4 && word.endsWith("ies") -> word.dropLast(3) + "y" // berries
            word.length > 3 && word.endsWith("s") && !word.endsWith("ss") -> word.dropLast(1)
            else -> word
        }

        // Whole words only, so "pear" doesn't match "pearl" and "ham" doesn't match "graham"
        private fun containsWord(name: String, keyword: String): Boolean =
            Regex("(^| )${Regex.escape(keyword)}( |$)").containsMatchIn(name)
    }
}

/** A staple's chip: on while the pantry has it. */
data class StapleChip(val name: String, val matchingItems: List<PantryItemEntity>) {
    val isOn: Boolean get() = matchingItems.isNotEmpty()
}

/** One section of the Pantry screen: its staple chips and the items filed under it. */
data class PantrySection(val category: PantryCategory, val chips: List<StapleChip>, val items: List<PantryItemEntity>)

/**
 * The Pantry screen's sections, in [PantryCategory] order. With a [query] ("Do I have..."), only
 * matching chips and items are kept, and empty sections are dropped. Other only shows when it has items.
 */
fun pantrySections(items: List<PantryItemEntity>, query: String = ""): List<PantrySection> {
    val q = query.trim()
    fun matches(name: String) = q.isEmpty() || name.contains(q, ignoreCase = true)

    val byCategory = items.groupBy { PantryCategory.of(it.ingredientName) }
    return PantryCategory.entries.mapNotNull { category ->
        val chips = category.staples
            .filter { matches(it) }
            .map { staple -> StapleChip(staple, items.filter { PantryCategory.isSameItem(it.ingredientName, staple) }) }
        val sectionItems = byCategory[category].orEmpty().filter { matches(it.ingredientName) }
        PantrySection(category, chips, sectionItems)
            .takeIf { chips.isNotEmpty() || sectionItems.isNotEmpty() }
    }
}
