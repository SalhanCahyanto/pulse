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
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.pulse.ui.theme.LightBackground
import com.example.pulse.ui.theme.PulseTheme
import com.google.firebase.auth.FirebaseAuth

// Aktivitas utama (Main Activity) yang akan dijalankan pertama kali saat aplikasi dibuka
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // Membungkus aplikasi dengan tema global (PulseTheme)
            PulseTheme {
                // Container utama aplikasi dengan warna latar belakang terang
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = LightBackground
                ) {
                    // Memanggil fungsi navigasi utama aplikasi
                    PulseAppNavigation()
                }
            }
        }
    }
}

// Konfigurasi Navigasi Utama Aplikasi
@Composable
fun PulseAppNavigation() {
    // State untuk menyimpan dan mengelola riwayat navigasi antar halaman
    val navController = rememberNavController()

    val context = LocalContext.current
    val application = context.applicationContext as Application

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
    ) {
        com.example.pulse.data.sensor.StepTrackingService.startService(context)
    }

    LaunchedEffect(Unit) {
        if (permissionsToRequest.isNotEmpty()) {
            val needsRequest = permissionsToRequest.any {
                ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
            }
            if (needsRequest) {
                permissionLauncher.launch(permissionsToRequest)
            } else {
                com.example.pulse.data.sensor.StepTrackingService.startService(context)
            }
        } else {
            com.example.pulse.data.sensor.StepTrackingService.startService(context)
        }
    }

    // Instance ViewModel terpusat dengan dukungan Firestore Repositories & Step Sensor
    val viewModel: PulseViewModel = viewModel(
        factory = PulseViewModelFactory(application)
    )

    // Cek FirebaseAuth.getInstance().currentUser untuk menentukan halaman awal
    val currentUser = remember { FirebaseAuth.getInstance().currentUser }
    val initialDestination = remember(currentUser) {
        if (currentUser != null) "home" else "welcome"
    }

    // Host navigasi (NavHost) yang menentukan halaman awal (startDestination)
    NavHost(navController = navController, startDestination = initialDestination) {
        // Rute ke Halaman Layar Pembuka (Welcome Screen)
        composable("welcome") {
            FitnessWelcomeScreen(navController = navController)
        }
        // Rute ke Halaman Masuk (Sign In)
        composable("sign_in") {
            FitnessSignInScreen(navController = navController, viewModel = viewModel)
        }
        // Rute ke Halaman Data Personal (Onboarding)
        composable("personal_data") {
            PersonalDataScreen(navController = navController, viewModel = viewModel)
        }
        // Rute ke Halaman Utama (Dashboard)
        composable("home") {
            FitnessDashboardScreen(navController = navController, viewModel = viewModel)
        }
        // Rute ke Halaman Insight
        composable("insight") {
            InsightScreen(navController = navController, viewModel = viewModel)
        }
        // Rute ke Halaman Profil
        composable("profile") {
            ProfileScreen(navController = navController, viewModel = viewModel)
        }
        // Rute ke Halaman Detail Jarak Tempuh
        composable("distance_detail") {
            DistanceDetailScreen(navController = navController, viewModel = viewModel)
        }
        // Rute ke Halaman Detail Langkah
        composable("step_count_detail") {
            StepCountDetailScreen(navController = navController, viewModel = viewModel)
        }
        // Rute ke Halaman Detail Kalori
        composable("calories_detail") {
            CaloriesDetailScreen(navController = navController, viewModel = viewModel)
        }
        // Rute ke Halaman Edit Data Kesehatan
        composable("edit_health") {
            EditHealthDetailsScreen(navController = navController, viewModel = viewModel)
        }
        // Rute ke Halaman Edit Target Kalori
        composable("edit_move_goal") {
            EditMoveGoalsScreen(navController = navController, viewModel = viewModel)
        }
        // Rute ke Halaman Edit Profil
        composable("edit_profile") {
            EditProfileScreen(navController = navController, viewModel = viewModel)
        }
        // Rute ke Halaman Komunitas
        composable("community") {
            CommunityFeedScreen(navController = navController)
        }
        // Rute ke Halaman Route Maps (Peta GPS)
        composable("route_screen") {
            GpsRouteScreen(navController = navController)
        }
        // Rute ke Halaman Milestone Streak
        composable("streak_milestone") {
            StreakMilestoneScreen(navController = navController, viewModel = viewModel)
        }
        // Rute ke Halaman Share Route Baru
        composable("share_route") {
            ShareRouteScreen(navController = navController)
        }
        // Rute ke Halaman Detail Postingan Komunitas
        composable("post_detail") {
            PostDetailScreen(navController = navController)
        }
    }
}
