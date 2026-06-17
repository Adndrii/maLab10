package com.example.lab10.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

// Task 1 — four required CRUD endpoints against the local json-server
// instance described in /server (see NetworkModule for BASE_URL).
interface FinanceApi {

    @GET("items")
    suspend fun getItems(): List<NetworkFinanceItem>

    @GET("items/{id}")
    suspend fun getItem(@Path("id") id: Int): NetworkFinanceItem

    @POST("items")
    suspend fun createItem(@Body item: NetworkFinanceItem): NetworkFinanceItem

    @DELETE("items/{id}")
    suspend fun deleteItem(@Path("id") id: Int): Response<Unit>
}
