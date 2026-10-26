package com.scampy_hippos.deals.data.model

import com.google.gson.annotations.SerializedName

data class MealResponse(
    val meals: List<Meal>?
)

/**
 * A recipe from TheMealDB.
 *
 * Every field is nullable with a default because Gson ignores Kotlin null-safety: a missing or
 * null JSON value would otherwise end up inside a "non-null" String and crash later. Some
 * endpoints (e.g. filter.php) only return the id, name and thumbnail. The core fields are exposed
 * through non-null getters below so callers don't have to deal with nulls.
 */
data class Meal(
    @SerializedName("idMeal") private val rawId: String? = null,
    @SerializedName("strMeal") private val rawTitle: String? = null,           // Recipe Title
    @SerializedName("strInstructions") private val rawInstructions: String? = null, // Step-by-step instructions
    @SerializedName("strMealThumb") private val rawThumbnail: String? = null,  // Image URL
    val strYoutube: String? = null,     // Video Link
    val strCategory: String? = null,
    val strArea: String? = null,

    // TheMealDB sends ingredients as 20 numbered pairs - unused slots are "" or null
    val strIngredient1: String? = null, val strMeasure1: String? = null,
    val strIngredient2: String? = null, val strMeasure2: String? = null,
    val strIngredient3: String? = null, val strMeasure3: String? = null,
    val strIngredient4: String? = null, val strMeasure4: String? = null,
    val strIngredient5: String? = null, val strMeasure5: String? = null,
    val strIngredient6: String? = null, val strMeasure6: String? = null,
    val strIngredient7: String? = null, val strMeasure7: String? = null,
    val strIngredient8: String? = null, val strMeasure8: String? = null,
    val strIngredient9: String? = null, val strMeasure9: String? = null,
    val strIngredient10: String? = null, val strMeasure10: String? = null,
    val strIngredient11: String? = null, val strMeasure11: String? = null,
    val strIngredient12: String? = null, val strMeasure12: String? = null,
    val strIngredient13: String? = null, val strMeasure13: String? = null,
    val strIngredient14: String? = null, val strMeasure14: String? = null,
    val strIngredient15: String? = null, val strMeasure15: String? = null,
    val strIngredient16: String? = null, val strMeasure16: String? = null,
    val strIngredient17: String? = null, val strMeasure17: String? = null,
    val strIngredient18: String? = null, val strMeasure18: String? = null,
    val strIngredient19: String? = null, val strMeasure19: String? = null,
    val strIngredient20: String? = null, val strMeasure20: String? = null
) {
    val idMeal: String get() = rawId.orEmpty()
    val strMeal: String get() = rawTitle.orEmpty()
    val strInstructions: String get() = rawInstructions.orEmpty()
    val strMealThumb: String get() = rawThumbnail.orEmpty()

    /**
     * The recipe's filled-in ingredient slots, in order.
     */
    val ingredients: List<LocalIngredient>
        get() = listOf(
            strIngredient1 to strMeasure1, strIngredient2 to strMeasure2,
            strIngredient3 to strMeasure3, strIngredient4 to strMeasure4,
            strIngredient5 to strMeasure5, strIngredient6 to strMeasure6,
            strIngredient7 to strMeasure7, strIngredient8 to strMeasure8,
            strIngredient9 to strMeasure9, strIngredient10 to strMeasure10,
            strIngredient11 to strMeasure11, strIngredient12 to strMeasure12,
            strIngredient13 to strMeasure13, strIngredient14 to strMeasure14,
            strIngredient15 to strMeasure15, strIngredient16 to strMeasure16,
            strIngredient17 to strMeasure17, strIngredient18 to strMeasure18,
            strIngredient19 to strMeasure19, strIngredient20 to strMeasure20
        ).mapNotNull { (name, measure) ->
            val cleanName = name?.trim().orEmpty()
            if (cleanName.isEmpty()) null else LocalIngredient(cleanName, measure?.trim().orEmpty())
        }
}
