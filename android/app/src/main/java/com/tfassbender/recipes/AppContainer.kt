package com.tfassbender.recipes

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.tfassbender.recipes.data.Connectivity
import com.tfassbender.recipes.data.RecipeRepository
import com.tfassbender.recipes.data.Settings
import com.tfassbender.recipes.data.remote.RecipesApi
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import java.util.concurrent.TimeUnit

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** Manual dependency injection: everything the screens need, created once. */
class AppContainer(context: Context) {
    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .apply { if (BuildConfig.DEBUG) addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC)) }
        .build()

    val repository = RecipeRepository(RecipesApi(BuildConfig.API_BASE_URL, httpClient))
    val settings = Settings(context.dataStore)
    val connectivity = Connectivity(context)
}
