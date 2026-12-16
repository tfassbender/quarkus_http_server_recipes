package com.tfassbender.recipes

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.tfassbender.recipes.domain.RecipeLink
import com.tfassbender.recipes.ui.AppRoot

/** The only activity. Opened from the launcher or through a recipe link of the website. */
class MainActivity : ComponentActivity() {
    private var link by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // light icons on the bars, also when the device uses the light theme
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        // after a rotation the intent is still the old link, but the user may have moved on
        if (savedInstanceState == null) link = recipeOf(intent)
        val container = (application as RecipesApp).container
        setContent { AppRoot(container, link, onLinkOpened = { link = null }) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        recipeOf(intent)?.let { link = it }
    }

    private fun recipeOf(intent: Intent): String? =
        intent.dataString?.takeIf { intent.action == Intent.ACTION_VIEW }?.let(RecipeLink::parse)
}
