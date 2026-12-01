package com.example.pulse

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.pulse.ui.theme.DarkCard
import com.example.pulse.ui.theme.LimeGreen
import com.example.pulse.ui.theme.TextGray
import kotlinx.coroutines.launch

// Halaman Utama untuk proses Sign In (Masuk) & Sign Up (Daftar Mandiri)
@Composable
fun FitnessSignInScreen(
    navController: NavController,
    viewModel: PulseViewModel = viewModel()
) {
    // State lokal untuk menyimpan input email
    var email by remember { mutableStateOf("") }
    // State lokal untuk menyimpan input password
    var password by remember { mutableStateOf("") }
    // State lokal untuk mengatur visibilitas (terlihat/tersembunyi) teks password
    var passwordVisible by remember { mutableStateOf(false) }
    // State mode pendaftaran mandiri (Sign Up vs Sign In)
    var isSignUpMode by remember { mutableStateOf(false) }
    // State pesan error validasi inline
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    // State loading indikator saat proses autentikasi
    var isLoading by remember { mutableStateOf(false) }

    // Fungsi pembantu untuk memvalidasi format email
    fun isValidEmail(target: String): Boolean {
        return target.isNotBlank() && target.contains("@") && target.substringAfter("@", "").contains(".")
    }

    // Coroutine Scope & Snackbar Host untuk notifikasi pesan error/berhasil
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color.Transparent
    ) { paddingValues ->
        // Container utama layar dengan sistem tumpukan (overlay)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(Color(0xFFFAFAFA))
        ) {
            // 1. Lapisan Latar Belakang Dekoratif
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 100.dp, y = (-80).dp)
                    .size(350.dp)
                    .background(LimeGreen, shape = CircleShape)
            )

            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = 100.dp, y = 50.dp)
                    .width(250.dp)
                    .height(100.dp)
                    .rotate(-30f)
                    .background(Color(0xFFF0F0F0), shape = RoundedCornerShape(50))
            )

            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = (-80).dp, y = (-50).dp)
                    .width(200.dp)
                    .height(80.dp)
                    .rotate(-30f)
                    .background(LimeGreen, shape = RoundedCornerShape(50))
            )

            // 2. Lapisan Konten Utama di Depan
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(24.dp)
            ) {
                // UI Bagian Bar Atas
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SORA",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = DarkCard
                    )

                    Box(
                        modifier = Modifier
                            .background(LimeGreen, shape = RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(Color.White, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isSignUpMode) "NEW USER" else "MEMBER",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = DarkCard,
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(48.dp))

                // UI Bagian Header
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .shadow(elevation = 24.dp, shape = CircleShape, spotColor = DarkCard, ambientColor = DarkCard)
                            .background(DarkCard, CircleShape)
                            .clip(CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_sora),
                            contentDescription = "Logo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = if (isSignUpMode) "Create Account" else "Hello.",
                        fontSize = if (isSignUpMode) 38.sp else 48.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = DarkCard
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = if (isSignUpMode) "Sign up to start tracking your fitness rhythm." else "Sign in and keep your rhythm moving.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextGray
                    )
                }

                Spacer(modifier = Modifier.height(48.dp))

                // UI Bagian Form Input
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "EMAIL",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextGray,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            if (emailError != null) emailError = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("you@example.com", color = TextGray) },
                        leadingIcon = {
                            Icon(Icons.Outlined.Email, contentDescription = "Email", tint = LimeGreen)
                        },
                        isError = emailError != null,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFFF3F4F6),
                            unfocusedContainerColor = Color(0xFFF3F4F6),
                            focusedBorderColor = LimeGreen,
                            unfocusedBorderColor = Color.LightGray.copy(alpha = 0.5f),
                            focusedTextColor = DarkCard,
                            unfocusedTextColor = DarkCard
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true
                    )
                    if (emailError != null) {
                        Text(
                            text = emailError!!,
                            color = Color(0xFFE53935),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = "PASSWORD",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextGray,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            if (passwordError != null) passwordError = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Enter your password", color = TextGray) },
                        leadingIcon = {
                            Icon(Icons.Outlined.Lock, contentDescription = "Password", tint = LimeGreen)
                        },
                        trailingIcon = {
                            val image = if (passwordVisible)
                                Icons.Default.Visibility
                            else Icons.Default.VisibilityOff

                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(imageVector = image, contentDescription = "Toggle Password Visibility", tint = TextGray)
                            }
                        },
                        isError = passwordError != null,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFFF3F4F6),
                            unfocusedContainerColor = Color(0xFFF3F4F6),
                            focusedBorderColor = LimeGreen,
                            unfocusedBorderColor = Color.LightGray.copy(alpha = 0.5f),
                            focusedTextColor = DarkCard,
                            unfocusedTextColor = DarkCard
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true
                    )
                    if (passwordError != null) {
                        Text(
                            text = passwordError!!,
                            color = Color(0xFFE53935),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (!isSignUpMode) {
                        Text(
                            text = "Forgot Password?",
                            style = MaterialTheme.typography.labelLarge,
                            color = LimeGreen,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .align(Alignment.End)
                                .clickable {
                                    if (!isValidEmail(email)) {
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar("Masukkan email yang valid terlebih dahulu untuk reset password.")
                                        }
                                    } else {
                                        coroutineScope.launch {
                                            val result = viewModel.authRepository.resetPassword(email)
                                            result.onSuccess { msg -> snackbarHostState.showSnackbar(msg) }
                                                .onFailure { err -> snackbarHostState.showSnackbar(err.message ?: "Gagal reset password") }
                                        }
                                    }
                                }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(48.dp))

                // UI Bagian Tombol Aksi Bawah
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .background(LimeGreen, shape = RoundedCornerShape(32.dp))
                            .clip(RoundedCornerShape(32.dp))
                            .clickable(enabled = !isLoading) {
                                var hasError = false
                                if (!isValidEmail(email)) {
                                    emailError = "Format email tidak valid (contoh: you@example.com)"
                                    hasError = true
                                } else {
                                    emailError = null
                                }
                                if (password.length < 6) {
                                    passwordError = "Password minimal harus 6 karakter"
                                    hasError = true
                                } else {
                                    passwordError = null
                                }

                                if (hasError) {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Mohon periksa kembali inputan Anda!")
                                    }
                                    return@clickable
                                }

                                isLoading = true
                                coroutineScope.launch {
                                    val result = if (isSignUpMode) {
                                        viewModel.authRepository.signUpWithEmail(email, password)
                                    } else {
                                        viewModel.authRepository.signInWithEmail(email, password)
                                    }
                                    isLoading = false
                                    result.onSuccess {
                                        val uid = viewModel.authRepository.currentUid ?: ""
                                        if (uid.isNotBlank()) {
                                            viewModel.observeUserData(uid)
                                        }
                                        if (isSignUpMode) {
                                            navController.navigate("personal_data")
                                        } else {
                                            navController.navigate("home") {
                                                popUpTo(0) { inclusive = true }
                                            }
                                        }
                                    }.onFailure { err ->
                                        snackbarHostState.showSnackbar(err.message ?: "Autentikasi gagal.")
                                    }
                                }
                            }
                            .padding(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                color = DarkCard,
                                strokeWidth = 3.dp
                            )
                        } else {
                            Text(
                                text = if (isSignUpMode) "Sign Up" else "Login",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = DarkCard
                            )

                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(DarkCard, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Forward",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .clickable {
                                isSignUpMode = !isSignUpMode
                                emailError = null
                                passwordError = null
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isSignUpMode) "Already have an account? " else "Don't have an account? ",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextGray
                        )
                        Text(
                            text = if (isSignUpMode) "Sign in" else "Sign up",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = LimeGreen
                        )
                    }
                }
            }
        }
    }
}
