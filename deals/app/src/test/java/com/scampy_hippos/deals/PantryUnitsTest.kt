package com.scampy_hippos.deals

import com.scampy_hippos.deals.data.model.formatAmount

import com.scampy_hippos.deals.data.model.PantryItemEntity
import com.scampy_hippos.deals.data.model.PantryUnits
import com.scampy_hippos.deals.data.model.amountText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Pantry amounts with units, and reading amounts typed before units existed. */
class PantryUnitsTest {

    private fun item(quantity: String, unit: String = "") =
        PantryItemEntity(ingredientName = "Rice", quantity = quantity, unit = unit)

    @Test
    fun `amount and unit are shown together`() {
        assertEquals("2 lb", item("2", "lb").amountText())
        assertEquals("0.5 L", item(" 0.5 ", "L").amountText())
    }

    @Test
    fun `a plain count has no unit after it`() {
        assertEquals("6", item("6").amountText())
    }

    @Test
    fun `a unit with no amount is still shown`() {
        assertEquals("bag", item("", "bag").amountText())
        assertEquals("", item("").amountText())
    }

    @Test
    fun `units match exactly, ignoring case, or by a common spelling`() {
        assertEquals("tbsp", PantryUnits.match("tbsp"))
        assertEquals("cup", PantryUnits.match("Cups"))
        assertEquals("lb", PantryUnits.match("lbs"))
        assertEquals("L", PantryUnits.match("litres"))
        assertEquals("ml", PantryUnits.match("ML"))
        assertNull(PantryUnits.match("handfuls"))
    }

    @Test
    fun `old amounts are split into a number and a unit`() {
        assertEquals("2" to "lb", PantryUnits.splitAmount("2 lbs"))
        assertEquals("3" to "can", PantryUnits.splitAmount("3cans"))
        assertEquals("1.5" to "kg", PantryUnits.splitAmount(" 1.5 kg "))
    }

    @Test
    fun `old amounts that are not a number and a known unit are left as they were`() {
        assertEquals("Leftovers" to "", PantryUnits.splitAmount("Leftovers"))
        assertEquals("2 handfuls" to "", PantryUnits.splitAmount("2 handfuls"))
        assertEquals("6" to "", PantryUnits.splitAmount("6"))
        assertEquals("" to "", PantryUnits.splitAmount(""))
    }

    @Test
    fun `no unit reads as No unit in the picker`() {
        assertEquals("No unit", PantryUnits.label(PantryUnits.NONE))
        assertEquals("cup", PantryUnits.label("cup"))
    }

    @Test
    fun groceryListAmountsReadLikeThePantrys() {
        assertEquals("2 lb", formatAmount(" 2 ", "lb"))
        assertEquals("6", formatAmount("6", ""))
        assertEquals("can", formatAmount("", "can"))
        assertEquals("", formatAmount("  ", ""))
    }

    @Test
    fun recipeAmountsWithFractionsSplit() {
        assertEquals("3/4" to "cup", PantryUnits.splitAmount("3/4 cup"))
        assertEquals("1 1/2" to "cup", PantryUnits.splitAmount("1 1/2 cups"))
        assertEquals("2" to "lb", PantryUnits.splitAmount("2 Pounds"))
        assertEquals("0.5" to "kg", PantryUnits.splitAmount("0.5kg"))
        assertEquals("a pinch" to "", PantryUnits.splitAmount("a pinch"))
        assertEquals("2 large" to "", PantryUnits.splitAmount("2 large"))
    }
}
