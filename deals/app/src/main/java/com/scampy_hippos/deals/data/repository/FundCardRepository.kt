package com.scampy_hippos.deals.data.repository

import android.content.Context
import com.scampy_hippos.deals.data.model.FundCard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class FundCardRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("fund_cards_store", Context.MODE_PRIVATE)
    private val _fundCards = MutableStateFlow<List<FundCard>>(emptyList())
    val fundCards: StateFlow<List<FundCard>> = _fundCards.asStateFlow()

    init {
        loadFundCards()
    }

    fun loadFundCards() {
        val jsonString = prefs.getString("cards_json", "[]") ?: "[]"
        val list = mutableListOf<FundCard>()
        try {
            val jsonArray = JSONArray(jsonString)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    FundCard(
                        id = obj.optString("id"),
                        cardType = obj.optString("cardType", "Credit/Debit"),
                        title = obj.optString("title"),
                        balance = obj.optString("balance", "$0.00"),
                        expiryDate = obj.optString("expiryDate", "None"),
                        cardNumber = obj.optString("cardNumber"),
                        pinOrCvv = obj.optString("pinOrCvv"),
                        categoryFolder = obj.optString("categoryFolder"),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                    )
                )
            }
        } catch (_: Exception) {}
        _fundCards.value = list
    }

    private fun saveFundCards(cards: List<FundCard>) {
        _fundCards.value = cards
        val jsonArray = JSONArray()
        cards.forEach { card ->
            val obj = JSONObject().apply {
                put("id", card.id)
                put("cardType", card.cardType)
                put("title", card.title)
                put("balance", card.balance)
                put("expiryDate", card.expiryDate)
                put("cardNumber", card.cardNumber)
                put("pinOrCvv", card.pinOrCvv)
                put("categoryFolder", card.categoryFolder)
                put("timestamp", card.timestamp)
            }
            jsonArray.put(obj)
        }
        prefs.edit().putString("cards_json", jsonArray.toString()).apply()
    }

    fun addFundCard(card: FundCard) {
        val updated = _fundCards.value + card
        saveFundCards(updated)
    }

    fun updateFundCard(updatedCard: FundCard) {
        val updated = _fundCards.value.map {
            if (it.id == updatedCard.id) updatedCard else it
        }
        saveFundCards(updated)
    }

    fun deleteFundCard(id: String) {
        val updated = _fundCards.value.filter { it.id != id }
        saveFundCards(updated)
    }
}
