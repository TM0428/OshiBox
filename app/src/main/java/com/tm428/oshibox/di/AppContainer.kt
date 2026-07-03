package com.tm428.oshibox.di

import android.content.Context
import androidx.room.Room
import com.tm428.oshibox.data.db.AppDatabase
import com.tm428.oshibox.data.photo.PhotoStore
import com.tm428.oshibox.data.remote.GoogleBooksApi
import com.tm428.oshibox.data.remote.OpenBdApi
import com.tm428.oshibox.data.repository.BookLookupRepository
import com.tm428.oshibox.data.repository.ItemRepository
import com.tm428.oshibox.data.transfer.TransferRepository
import com.tm428.oshibox.ui.scan.ScanCoordinator
import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/** 手動DIコンテナ。OshiBoxApplication が保持する */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val database: AppDatabase by lazy {
        Room.databaseBuilder(appContext, AppDatabase::class.java, "oshibox.db").build()
    }

    val photoStore: PhotoStore by lazy { PhotoStore(appContext) }

    val itemRepository: ItemRepository by lazy { ItemRepository(database, photoStore) }

    private val json = Json { ignoreUnknownKeys = true }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .callTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    private fun retrofit(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    private val openBdApi: OpenBdApi by lazy {
        retrofit("https://api.openbd.jp/").create(OpenBdApi::class.java)
    }

    private val googleBooksApi: GoogleBooksApi by lazy {
        retrofit("https://www.googleapis.com/").create(GoogleBooksApi::class.java)
    }

    val bookLookupRepository: BookLookupRepository by lazy {
        BookLookupRepository(openBdApi, googleBooksApi, okHttpClient)
    }

    val scanCoordinator: ScanCoordinator by lazy { ScanCoordinator(appContext) }

    val transferRepository: TransferRepository by lazy {
        TransferRepository(appContext, database, photoStore, json)
    }
}
