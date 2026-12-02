package com.example.pulse

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.pulse.ui.theme.LightBackground
import com.example.pulse.ui.theme.PulseTheme
import com.example.pulse.util.OsmConfigHelper

// Aktivitas utama (Main Activity) yang akan dijalankan pertama kali saat aplikasi dibuka
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        OsmConfigHelper.initOsmdroid(this)
        setContent {
            PulseTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = LightBackground
                ) {
                    PulseAppNavigation()
                }
            }
        }
    }
}

// Konfigurasi Navigasi Utama Aplikasi
@Composable
fun PulseAppNavigation() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val application = context.applicationContext as Application

    val viewModel: PulseViewModel = viewModel(
        factory = PulseViewModelFactory(application)
    )

    // Request Izin Runtime (ACTIVITY_RECOGNITION & POST_NOTIFICATIONS)
    val permissionsToRequest = remember {
        val list = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            list.add(Manifest.permission.ACTIVITY_RECOGNITION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            list.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        list.toTypedArray()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val activityGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            permissions[Manifest.permission.ACTIVITY_RECOGNITION] == true ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
        } else true

        val notificationGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions[Manifest.permission.POST_NOTIFICATIONS] == true ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true

        if (activityGranted) {
            viewModel.refreshSensorListener()
        }

        if (activityGranted && notificationGranted) {
            com.example.pulse.data.sensor.StepTrackingService.startService(context)
        }
    }

    LaunchedEffect(Unit) {
        if (permissionsToRequest.isNotEmpty()) {
            val needsRequest = permissionsToRequest.any {
                ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
            }
            if (needsRequest) {
                permissionLauncher.launch(permissionsToRequest)
            } else {
                viewModel.refreshSensorListener()
                com.example.pulse.data.sensor.StepTrackingService.startService(context)
            }
        } else {
            viewModel.refreshSensorListener()
            com.example.pulse.data.sensor.StepTrackingService.startService(context)
        }
    }

    val currentUser = remember { viewModel.authRepository.currentUser }
    val initialDestination = remember(currentUser) {
        if (currentUser != null) "home" else "welcome"
    }

    NavHost(navController = navController, startDestination = initialDestination) {
        composable("welcome") {
            FitnessWelcomeScreen(navController = navController)
        }
        composable("sign_in") {
            FitnessSignInScreen(navController = navController, viewModel = viewModel)
        }
        composable("personal_data") {
            PersonalDataScreen(navController = navController, viewModel = viewModel)
        }
        composable("home") {
            FitnessDashboardScreen(navController = navController, viewModel = viewModel)
        }
        composable("insight") {
            InsightScreen(navController = navController, viewModel = viewModel)
        }
        composable("profile") {
            ProfileScreen(navController = navController, viewModel = viewModel)
        }
        composable("distance_detail") {
            DistanceDetailScreen(navController = navController, viewModel = viewModel)
        }
        composable("step_count_detail") {
            StepCountDetailScreen(navController = navController, viewModel = viewModel)
        }
        composable("calories_detail") {
            CaloriesDetailScreen(navController = navController, viewModel = viewModel)
        }
        composable("edit_health") {
            EditHealthDetailsScreen(navController = navController, viewModel = viewModel)
        }
        composable("edit_move_goal") {
            EditMoveGoalsScreen(navController = navController, viewModel = viewModel)
        }
        composable("edit_profile") {
            EditProfileScreen(navController = navController, viewModel = viewModel)
        }
        composable("community") {
            CommunityFeedScreen(navController = navController, viewModel = viewModel)
        }
        composable("route_screen") {
            GpsRouteScreen(navController = navController, viewModel = viewModel)
        }
        composable("streak_milestone") {
            StreakMilestoneScreen(navController = navController, viewModel = viewModel)
        }
        composable("share_route") {
            ShareRouteScreen(navController = navController, viewModel = viewModel)
        }
        composable(
            route = "post_detail/{postId}",
            arguments = listOf(navArgument("postId") { type = NavType.StringType })
        ) { backStackEntry ->
            val postId = backStackEntry.arguments?.getString("postId") ?: ""
            PostDetailScreen(navController = navController, viewModel = viewModel, postId = postId)
        }
    }
}
