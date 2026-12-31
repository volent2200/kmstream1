package com.kmmovies.stream

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.kmmovies.stream.data.*
import com.kmmovies.stream.ui.*
import com.kmmovies.stream.ui.theme.KmTheme
import kotlinx.serialization.json.Json

class MainActivity : ComponentActivity() {

    private lateinit var prefs: Prefs
    private lateinit var repo: Repository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        repo = Repository(prefs)
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
            .launch(Manifest.permission.POST_NOTIFICATIONS)

        setContent {
            KmTheme {
                val nav = rememberNavController()
                val entry by nav.currentBackStackEntryAsState()
                val route = entry?.destination?.route

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.background) {
                            NavigationBarItem(route == "home", {
                                nav.navigate("home") { launchSingleTop = true }
                            }, { Icon(Icons.Filled.Home, null) }, label = { Text("Home") })
                            NavigationBarItem(route == "search", {
                                nav.navigate("search") { launchSingleTop = true }
                            }, { Icon(Icons.Filled.Search, null) }, label = { Text("Search") })
                            NavigationBarItem(route == "library", {
                                nav.navigate("library") { launchSingleTop = true }
                            }, { Icon(Icons.Filled.Bookmark, null) }, label = { Text("My List") })
                            NavigationBarItem(route == "offline", {
                                nav.navigate("offline") { launchSingleTop = true }
                            }, { Icon(Icons.Filled.Download, null) }, label = { Text("Offline") })
                        }
                    }
                ) { pad ->
                    NavHost(nav, startDestination = "home", modifier = Modifier.padding(pad)) {
                        composable("home") {
                            HomeScreen(repo, prefs) { s -> nav.navigate("detail/$s") }
                        }
                        composable("search") {
                            SearchScreen(repo) { s -> nav.navigate("detail/$s") }
                        }
                        composable("library") {
                            LibraryScreen(repo, prefs) { s -> nav.navigate("detail/$s") }
                        }
                        composable("offline") { OfflineScreen { path -> playLocal(path) } }
                        composable("detail/{slug}",
                            arguments = listOf(navArgument("slug") { type = NavType.StringType })
                        ) { e ->
                            DetailScreen(
                                slug = e.arguments?.getString("slug").orEmpty(),
                                repo = repo, prefs = prefs,
                                onBack = { nav.popBackStack() },
                                onPlay = { d, q, list -> playRemote(d, q, list) }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun playRemote(d: MovieDetail, quality: String, list: List<Source>) {
        startActivity(Intent(this, PlayerActivity::class.java)
            .putExtra("title", d.title).putExtra("slug", d.slug)
            .putExtra("poster", d.poster).putExtra("quality", quality)
            .putExtra("sources", Json.encodeToString(list)))
    }

    private fun playLocal(path: String) {
        startActivity(Intent(this, PlayerActivity::class.java)
            .putExtra("title", path.substringAfterLast('/'))
            .putExtra("localPath", path))
    }
}