package com.danielneira.setronomo.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.danielneira.setronomo.ui.strings.Strings

/** The routes of N6: two top-level destinations and one nested setlist detail. */
object Routes {
    const val METRONOME = "metronome"
    const val SETLISTS = "setlists"
    const val SETLIST_ID_ARG = "id"
    const val SETLIST_DETAIL = "setlist/{$SETLIST_ID_ARG}"

    fun setlistDetail(id: String): String = "setlist/$id"

    /** The two bottom-bar destinations, in display order (D10). */
    val topLevel: List<String> = listOf(METRONOME, SETLISTS)

    /** The tab a route belongs to: the detail highlights Setlists, its parent. */
    fun tabOf(route: String?): String =
        if (route == METRONOME) METRONOME else SETLISTS
}

/**
 * NavHost + NavigationBar (N6, D10, §9.1). The screens are slots: P4.5 supplies the
 * metronome, P4.11 the setlists list, P4.12 the detail; until then the defaults are empty.
 */
@Composable
fun AppNavHost(
    metronome: @Composable () -> Unit = {},
    setlists: @Composable (onOpen: (String) -> Unit) -> Unit = {},
    setlistDetail: @Composable (id: String) -> Unit = {},
) {
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val selected = Routes.tabOf(entry?.destination?.route)
    Scaffold(
        bottomBar = {
            NavigationBar {
                Routes.topLevel.forEach { route ->
                    val label = if (route == Routes.METRONOME) Strings.Navigation.METRONOME else Strings.Navigation.SETLISTS
                    NavigationBarItem(
                        selected = selected == route,
                        onClick = {
                            navController.navigate(route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {},
                        label = { Text(label) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.METRONOME,
            modifier = Modifier.padding(padding),
        ) {
            composable(Routes.METRONOME) { metronome() }
            composable(Routes.SETLISTS) {
                setlists { id -> navController.navigate(Routes.setlistDetail(id)) }
            }
            composable(
                Routes.SETLIST_DETAIL,
                arguments = listOf(navArgument(Routes.SETLIST_ID_ARG) { type = NavType.StringType }),
            ) { backStack ->
                setlistDetail(backStack.arguments?.getString(Routes.SETLIST_ID_ARG).orEmpty())
            }
        }
    }
}
