package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GoldApiComResponse(
    val price: Double? = null,
    val symbol: String? = null,
    val currency: String? = null,
    val updatedAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class XausSpotResponse(
    @Json(name = "spot_usd_oz") val spotUsdOz: Double? = null,
    @Json(name = "updated_at") val updatedAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class ExchangeRateOpenResponse(
    val result: String? = null,
    val rates: Map<String, Double>? = null,
)

@JsonClass(generateAdapter = true)
data class FrankfurterResponse(
    val rates: Map<String, Double>? = null,
)

interface GoldApiComService {
    @GET("price/XAU")
    suspend fun getXauSpot(): GoldApiComResponse
}

interface XausApiService {
    @GET("api/v1/spot")
    suspend fun getSpot(): XausSpotResponse
}

interface OpenExchangeRateService {
    @GET("v6/latest/USD")
    suspend fun getUsdRates(): ExchangeRateOpenResponse
}

interface FrankfurterApiService {
    @GET("latest")
    suspend fun getRate(
        @Query("from") from: String = "USD",
        @Query("to") to: String = "EGP",
    ): FrankfurterResponse
}

data class RawMarketQuote(
    val xauUsdPerOunce: Double,
    val usdToEgp: Double,
    val sourceLabel: String,
    val isLiveNetwork: Boolean,
)

object GoldApiClient {
    private val okHttpClient: OkHttpClient by lazy {
        val logger = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .addInterceptor(logger)
            .build()
    }

    private fun buildRetrofit(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create())
        .build()

    private val goldApiCom: GoldApiComService by lazy {
        buildRetrofit("https://api.gold-api.com/").create(GoldApiComService::class.java)
    }

    private val xausApi: XausApiService by lazy {
        buildRetrofit("https://xaus.com/").create(XausApiService::class.java)
    }

    private val openErApi: OpenExchangeRateService by lazy {
        buildRetrofit("https://open.er-api.com/").create(OpenExchangeRateService::class.java)
    }

    private val frankfurterApi: FrankfurterApiService by lazy {
        buildRetrofit("https://api.frankfurter.app/").create(FrankfurterApiService::class.java)
    }

    suspend fun fetchGoldSpotUsd(): Pair<Double, String>? {
        runCatching {
            val res = goldApiCom.getXauSpot()
            val price = res.price
            if (price != null && price > 500.0 && price < 25000.0) {
                return price to "Gold-API.com"
            }
        }
        runCatching {
            val res = xausApi.getSpot()
            val price = res.spotUsdOz
            if (price != null && price > 500.0 && price < 25000.0) {
                return price to "XAUS Spot"
            }
        }
        return null
    }

    suspend fun fetchUsdToEgp(): Double? {
        runCatching {
            val res = openErApi.getUsdRates()
            val rate = res.rates?.get("EGP")
            if (rate != null && rate > 10.0 && rate < 300.0) {
                return rate
            }
        }
        runCatching {
            val res = frankfurterApi.getRate("USD", "EGP")
            val rate = res.rates?.get("EGP")
            if (rate != null && rate > 10.0 && rate < 300.0) {
                return rate
            }
        }
        return null
    }
}
