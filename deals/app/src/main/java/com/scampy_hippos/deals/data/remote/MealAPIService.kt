package com.scampy_hippos.deals.data.remote

import retrofit2.http.GET
import retrofit2.http.Query
import com.scampy_hippos.deals.data.model.MealResponse

interface MealApiService {
    // Defines the search endpoint: search.php?s=keyword
    @GET("api/json/v1/1/search.php")
    suspend fun searchRecipes(
        @Query("s") keyword: String
    ): MealResponse
}