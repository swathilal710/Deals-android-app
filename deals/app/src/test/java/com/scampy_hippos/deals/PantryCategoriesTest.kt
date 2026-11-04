package com.scampy_hippos.deals

import com.scampy_hippos.deals.data.model.PantryCategory
import com.scampy_hippos.deals.data.model.PantryItemEntity
import com.scampy_hippos.deals.data.model.pantrySections
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PantryCategoriesTest {

    private fun item(id: Long, name: String, quantity: String = "") =
        PantryItemEntity(id = id, ingredientName = name, quantity = quantity)

    @Test
    fun staplesAreFiledInTheirOwnSection() {
        PantryCategory.entries.forEach { category ->
            category.staples.forEach { staple -> assertEquals(staple, category, PantryCategory.of(staple)) }
        }
    }

    @Test
    fun typedItemsAreFiledByName() {
        assertEquals(PantryCategory.DAIRY, PantryCategory.of("Cheddar"))
        assertEquals(PantryCategory.DAIRY, PantryCategory.of("egg"))
        assertEquals(PantryCategory.PRODUCE, PantryCategory.of("red bell pepper"))
        assertEquals(PantryCategory.PRODUCE, PantryCategory.of("Strawberries"))
        assertEquals(PantryCategory.PRODUCE, PantryCategory.of("green beans"))
        assertEquals(PantryCategory.PROTEIN, PantryCategory.of("Chicken breast"))
        assertEquals(PantryCategory.PROTEIN, PantryCategory.of("black beans"))
        assertEquals(PantryCategory.GRAINS, PantryCategory.of("Spaghetti"))
        assertEquals(PantryCategory.STAPLES, PantryCategory.of("black pepper"))
        assertEquals(PantryCategory.STAPLES, PantryCategory.of("peanut butter"))
        assertEquals(PantryCategory.STAPLES, PantryCategory.of("Vegetable oil"))
        assertEquals(PantryCategory.OTHER, PantryCategory.of("Maple syrup"))
        assertEquals(PantryCategory.OTHER, PantryCategory.of("   "))
    }

    @Test
    fun wholeWordsOnly() {
        // "pear" is in Fruit & Veg, "ham" in Protein - neither should catch these
        assertEquals(PantryCategory.OTHER, PantryCategory.of("Pearl barley"))
        assertEquals(PantryCategory.OTHER, PantryCategory.of("Graham crackers"))
    }

    @Test
    fun chipsLightUpForTheSameFoodHoweverItWasTyped() {
        assertTrue(PantryCategory.isSameItem("egg", "Eggs"))
        assertTrue(PantryCategory.isSameItem(" olive  OIL ", "Olive Oil"))
        assertTrue(PantryCategory.isSameItem("Tomato", "Tomatoes"))
        assertFalse(PantryCategory.isSameItem("Eggplant", "Eggs"))

        val sections = pantrySections(listOf(item(1, "egg", "6"), item(2, "Eggs")))
        val eggs = sections.first { it.category == PantryCategory.DAIRY }.chips.first { it.name == "Eggs" }
        assertTrue(eggs.isOn)
        // Tapping it off removes both
        assertEquals(listOf(1L, 2L), eggs.matchingItems.map { it.id })
    }

    @Test
    fun emptyPantryStillShowsEveryStapleButNotOther() {
        val sections = pantrySections(emptyList())
        assertEquals(PantryCategory.entries - PantryCategory.OTHER, sections.map { it.category })
        assertTrue(sections.all { section -> section.chips.none { it.isOn } && section.items.isEmpty() })
    }

    @Test
    fun otherAppearsOnceSomethingIsInIt() {
        val sections = pantrySections(listOf(item(1, "Maple syrup")))
        assertEquals(listOf("Maple syrup"), sections.first { it.category == PantryCategory.OTHER }.items.map { it.ingredientName })
    }

    @Test
    fun searchKeepsOnlyMatches() {
        val items = listOf(item(1, "Milk"), item(2, "Cheddar"), item(3, "Rice"))
        val sections = pantrySections(items, query = "ch")
        // Cheese chip + Cheddar item (Dairy), Chicken chip (Protein)
        assertEquals(listOf(PantryCategory.DAIRY, PantryCategory.PROTEIN), sections.map { it.category })
        assertEquals(listOf("Cheese"), sections[0].chips.map { it.name })
        assertEquals(listOf("Cheddar"), sections[0].items.map { it.ingredientName })
        assertTrue(pantrySections(items, query = "zzz").isEmpty())
    }
}
