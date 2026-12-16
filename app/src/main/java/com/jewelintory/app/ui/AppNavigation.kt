package com.jewelintory.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.jewelintory.app.JewelintoryApp

private const val LIST = "list"
private const val EDIT = "edit/{id}"

@Composable
fun AppNavigation() {
    val app = LocalContext.current.applicationContext as JewelintoryApp
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = LIST) {
        composable(LIST) { entry ->
            val viewModel: ListViewModel = viewModel(
                factory = viewModelFactory {
                    initializer { ListViewModel(app.repository, app.backup, app.backupReminder, app.pdf) }
                }
            )
            ListScreen(
                viewModel = viewModel,
                photos = app.photos,
                // Nur vom obersten Eintrag aus: Ein Doppeltipp öffnet das Formular nicht zweimal.
                onOpen = { id -> if (navController.currentBackStackEntry == entry) navController.navigate("edit/$id") }
            )
        }
        composable(EDIT, arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            val id = entry.arguments?.getLong("id") ?: 0L
            val viewModel: EditViewModel = viewModel(
                factory = viewModelFactory {
                    initializer { EditViewModel(id, app.repository, app.photos, createSavedStateHandle()) }
                }
            )
            EditScreen(
                viewModel = viewModel,
                photos = app.photos,
                isNew = id == 0L,
                // Nur einmal zurück, sonst bleibt nach einem Doppeltipp ein leerer Bildschirm.
                onClose = { if (navController.currentBackStackEntry == entry) navController.popBackStack() }
            )
        }
    }
}
