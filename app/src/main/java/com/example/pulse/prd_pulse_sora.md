# Product Requirements Document (PRD) — Pulse (SORA)

**Spesifikasi Teknis Aplikasi Pelacak Langkah & Kebugaran Android (Firebase Auth, Cloud Firestore Offline-First, Sensor Langkah, GPS Tracking & Notifikasi Native)**

| Informasi | Detail |
| :--- | :--- |
| **Nama Produk** | Pulse (SORA Fitness & Wellness Tracker) |
| **Tema Studi Kasus** | Aplikasi Penghitung Langkah (*Step Counter*) & Pelacak Kebugaran |
| **Package Name** | `com.example.pulse` |
| **Platform Target** | Android (Min SDK 26 / Target SDK 34) |
| **UI Framework** | Jetpack Compose (Material 3, Single-Activity Architecture) |
| **Arsitektur** | MVVM + Single Source of Truth (Offline-First) |
| **Backend & Database** | Firebase Authentication (Email/Password) & Cloud Firestore |
| **Integrasi Native** | Hardware Step Sensor, Foreground Service, GPS (`FusedLocationProviderClient`), WorkManager, Local Notification, Photo Picker, Implicit Share Intent |

---

## 1. Analisis Masalah & Tujuan Sistem

### 1.1 Latar Belakang Masalah
Banyak pengguna smartphone ingin menjaga rutinitas berjalan kaki dan kebugaran harian, namun kesulitan memantau jumlah langkah, jarak tempuh, dan kalori terbakar secara akurat sesuai kondisi fisik pribadi (tinggi badan, berat badan, usia, dan jenis kelamin). Selain itu, pengguna sering kehilangan konsistensi karena kurangnya pengingat harian, umpan balik progres visual, gamifikasi, dan dukungan komunitas.

### 1.2 Solusi yang Dibangun
**Pulse (SORA)** memanfaatkan sensor bawaan smartphone (`TYPE_STEP_COUNTER`, `FusedLocationProviderClient`), penyimpanan cloud *offline-first* (Cloud Firestore), dan penjadwalan latar belakang (WorkManager & Foreground Service) untuk menyediakan:
1. Penghitungan langkah harian otomatis beserta konversi jarak tempuh, kalori aktif, dan menit aktif secara real-time.
2. Analisis statistik multi-periode (*Day, Week, Month, Year*) dan pencatatan rute olahraga berbasis GPS.
3. Gamifikasi (*Streak* harian, *7-Day Warrior Badge*, dan sistem XP/Level dinamis).
4. Jurnal refleksi harian (*Insight*) dan umpan komunitas sosial dengan operasi CRUD penuh.
5. Analisis kesehatan personal (*Smart Health Insight*: BMI, BMR, rekomendasi target, dan ekspor laporan).

---

## 2. Arsitektur Sistem & Aliran Data

Aplikasi menggunakan **Firebase Authentication** dan **Cloud Firestore (dengan Persistent Cache / Offline Persistence aktif)** sebagai satu-satunya sumber data (*Single Source of Truth*). Tidak menggunakan dual-database lokal (Room dihapus untuk menghindari *split-brain* dan mendukung multi-user penuh berbasis `uid`).

```text
+-----------------------------------------------------------------------+
|                     UI LAYER (Jetpack Compose)                        |
|  Auth: FitnessWelcomeScreen, FitnessSignInScreen, PersonalDataScreen  |
|  Core: FitnessDashboardScreen, StepCountDetail, DistanceDetail,       |
|        CaloriesDetail, RouteScreen, StreakMilestoneScreen             |
|  Social & Journal: CommunityScreen, ShareRouteScreen,                 |
|                    PostDetailScreen, InsightScreen                    |
|  Profile: ProfileScreen, EditProfile, EditHealthDetails,              |
|           EditMoveGoals                                               |
+-----------------------------------+-----------------------------------+
                                    | Observes StateFlow / Sends Events
                                    v
+-----------------------------------------------------------------------+
|                    PRESENTATION LAYER (ViewModel)                     |
|  PulseViewModel (State Auth, Profil, Sensor Langkah, GPS Session,     |
|                  Statistik Multi-Periode, Jurnal, Komunitas, Streak)  |
+-----------------------------------+-----------------------------------+
                                    | Calls Suspend Functions & Flows
                                    v
+-----------------------------------------------------------------------+
|                      DATA LAYER (Repositories)                        |
|  AuthRepository | UserRepository | ActivityRepository                 |
|  JournalRepository | CommunityRepository                              |
+------+----------------------------+----------------------------+------+
       |                            |                            |
       v                            v                            v
+-------------------+   +-------------------+   +-----------------------+
|   FIREBASE AUTH   |   |  CLOUD FIRESTORE  |   |    ANDROID NATIVE     |
|  Email & Password |   |  NoSQL Database   |   |  StepSensorManager    |
|  Session Manager  |   |  + Offline Cache  |   |  StepTrackingService  |
|  Reset & Update   |   |  Real-time Flow   |   |  LocationTrackingMgr  |
|                   |   |                   |   |  WorkManager & Notif  |
+-------------------+   +-------------------+   +-----------------------+
```

---

## 3. Inventaris Layar & Rute Navigasi (`MainActivity.kt`)

| No. | Nama File Layar | Rute Navigasi | Fungsi Utama |
| :---: | :--- | :--- | :--- |
| 1 | `FitnessWelcomeScreen.kt` | `welcome` | Layar pembuka & branding SORA |
| 2 | `FitnessSignInScreen.kt` | `sign_in` | Login, Sign Up mandiri (Email/Password), & Forgot Password |
| 3 | `PersonalDataScreen.kt` | `personal_data` | Onboarding data fisik (Tanggal Lahir, Tinggi, Berat, Gender) |
| 4 | `fitnessDashboard.kt` | `home` | Hub utama: progres langkah melingkar, jarak, kalori, komunitas, tombol simulasi `+500`, & `FloatingStreak` |
| 5 | `StepCountDetailScreen.kt` | `step_count_detail` | Detail langkah + grafik bar *Day/Week/Month/Year* |
| 6 | `DistanceDetailScreen.kt` | `distance_detail` | Detail jarak tempuh + statistik *Average/Highest/Lowest* |
| 7 | `CaloriesDetailScreen.kt` | `calories_detail` | Detail kalori (*Burning Time, Active Kcal, Resting Kcal*) |
| 8 | `insightScreen.kt` | `insight` | Jurnal catatan harian (CRUD), kutipan motivasi, & *Bio-Rhythm Flow* |
| 9 | `CommunityScreen.kt` | `community` | Feed komunitas real-time, pencarian, like, share, & hapus post |
| 10 | `RouteScreen.kt` | `route_screen` | Pelacakan GPS live, peta dark mode interaktif, kontrol sesi, & *Active Session Sheet* |
| 11 | `ShareRouteScreen.kt` | `share_route` | Membuat postingan komunitas baru dari hasil sesi olahraga |
| 12 | `PostDetailScreen.kt` | `post_detail/{postId}` | Detail postingan, peta rute, like, & komentar real-time |
| 13 | `ProfileScreen.kt` | `profile` | Profil pengguna, level/XP dinamis, *Smart Health Insight*, & ekspor laporan |
| 14 | `EditProfileScreen.kt` | `edit_profile` | Edit nama/email/foto profil, ganti password, pengaturan WorkManager notifikasi, & Log Out |
| 15 | `EditHealthDetailsScreen.kt` | `edit_health` | Edit tanggal lahir, gender, tinggi badan, dan berat badan |
| 16 | `EditMoveGoalsScreen.kt` | `edit_move_goal` | Edit target kalori harian & target langkah harian (*Daily Step Goal*) |
| 17 | `StreakMilestoneScreen.kt` | `streak_milestone` | Pencapaian streak, kapsul progres mingguan aktual, *7-Day Warrior Badge*, & Share Intent |

---

## 4. Spesifikasi Fungsional & Matriks CRUD

### 4.1 Autentikasi Mandiri (Email & Password)
* **Tanpa Google Sign-In:** Registrasi dan login sepenuhnya menggunakan Email & Password via Firebase Auth.
* **Validasi Ketat:** Email wajib sesuai format (`Patterns.EMAIL_ADDRESS`) dan password minimal 6 karakter. Error autentikasi (`FirebaseAuthInvalidUserException`, `FirebaseAuthInvalidCredentialsException`, `FirebaseAuthUserCollisionException`) wajib ditangani dengan pesan error jelas—**dilarang** melakukan fallback sukses saat login/register gagal.
* **Auto-Login:** `MainActivity.kt` memeriksa `FirebaseAuth.getInstance().currentUser`. Jika aktif, `startDestination` langsung ke `"home"`; jika belum, ke `"welcome"`.
* **Keamanan Akun:** Mendukung *Forgot Password* (`sendPasswordResetEmail`), *Change Password* (`reauthenticate` + `updatePassword`), dan *Log Out* (`signOut` + clear backstack ke `"sign_in"`).

### 4.2 Matriks Operasi CRUD Lengkap

| Modul / Layar | Create (Tambah) | Read (Baca) | Update (Ubah) | Delete (Hapus) |
| :--- | :--- | :--- | :--- | :--- |
| **Profil & Target** (`PersonalData`, `Profile`, `Edit*`) | Membuat dokumen `users/{uid}` otomatis saat Sign Up. | Membaca profil, foto, biometrik, BMI/BMR, XP/Level, & target secara real-time. | Memperbarui profil, foto (Photo Picker), data kesehatan, target langkah, & target kalori. | Menghapus sesi lokal saat Log Out. |
| **Aktivitas & Langkah** (`Dashboard`, `Detail*`, `Route`) | Membuat dokumen `daily_activities/{yyyy-MM-dd}` per hari. | Membaca langkah hari ini, `hourlySteps`, serta agregasi *Day/Week/Month/Year* (*Avg/High/Low*). | Memperbarui `steps`, `distanceKm`, `caloriesKcal`, `activeMinutes`, & `hourlySteps` dari sensor/GPS. | Reset langkah simulasi debug untuk pengujian emulator. |
| **Catatan Jurnal** (`InsightScreen`) | Menambah catatan refleksi ke `journal_notes` dengan hitung kata otomatis. | Menampilkan daftar riwayat catatan harian terbaru secara real-time. | Menyunting isi catatan yang ada melalui `ModalBottomSheet` (update `content`, `wordCount`, `updatedAt`). | Menghapus catatan via ikon `Delete` dengan dialog konfirmasi. |
| **Komunitas & Komentar** (`Community`, `ShareRoute`, `PostDetail`) | Membuat postingan baru dari `ShareRouteScreen` & komentar baru di `PostDetailScreen`. | Menampilkan feed komunitas real-time, pencarian teks, detail post, & daftar komentar. | Toggle Like (`arrayUnion`/`arrayRemove` pada `likedBy`) & edit caption post milik sendiri. | Menghapus postingan atau komentar milik sendiri (`authorId == currentUser.uid`) dengan konfirmasi. |

---

## 5. Struktur Database Cloud Firestore & Security Rules

### 5.1 Skema Koleksi NoSQL

```text
firestore-root/
├── users/ (Collection)
│   └── {uid}/ (Document - Firebase Auth UID)
│       ├── fullName: String
│       ├── email: String
│       ├── photoUri: String
│       ├── birthDate: String              // "15 / 08 / 1995"
│       ├── gender: String                 // "Male" | "Female"
│       ├── heightCm: Int                  // 175
│       ├── weightKg: Double               // 62.0
│       ├── dailyStepGoal: Int             // 10000
│       ├── dailyCalorieGoal: Int          // 450
│       ├── currentStreak: Int
│       ├── xp: Int
│       ├── level: Int
│       ├── createdAt: Timestamp
│       │
│       ├── daily_activities/ (Subcollection)
│       │   └── {dateKey}/                 // Format "yyyy-MM-dd"
│       │       ├── dateKey: String
│       │       ├── steps: Int
│       │       ├── distanceKm: Double
│       │       ├── caloriesKcal: Int
│       │       ├── restingKcal: Int
│       │       ├── activeMinutes: Int
│       │       └── hourlySteps: Map<String, Int>  // {"08:00": 1200, "10:00": 850}
│       │
│       └── journal_notes/ (Subcollection)
│           └── {noteId}/ (Auto ID)
│               ├── content: String
│               ├── wordCount: Int
│               └── updatedAt: Long
│
└── community_posts/ (Collection - Global Feed)
    └── {postId}/ (Auto ID)
        ├── authorId: String               // UID pembuat post
        ├── authorName: String
        ├── content: String
        ├── distanceText: String
        ├── paceText: String
        ├── caloriesText: String
        ├── stepsCount: Int
        ├── routePoints: Array<Map<String, Double>>  // [{"lat": ..., "lng": ...}]
        ├── likedBy: Array<String>         // Daftar UID yang menyukai
        ├── commentsCount: Int
        ├── createdAt: Long
        │
        └── comments/ (Subcollection)
            └── {commentId}/ (Auto ID)
                ├── authorId: String
                ├── authorName: String
                ├── text: String
                └── createdAt: Long
```

### 5.2 Firestore Security Rules (`firestore.rules`)

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{userId} {
      allow read, write: if request.auth != null && request.auth.uid == userId;

      match /daily_activities/{dateId} {
        allow read, write: if request.auth != null && request.auth.uid == userId;
      }

      match /journal_notes/{noteId} {
        allow read, write: if request.auth != null && request.auth.uid == userId;
      }
    }

    match /community_posts/{postId} {
      allow read: if request.auth != null;
      allow create: if request.auth != null && request.resource.data.authorId == request.auth.uid;
      allow update: if request.auth != null;
      allow delete: if request.auth != null && resource.data.authorId == request.auth.uid;

      match /comments/{commentId} {
        allow read, create: if request.auth != null;
        allow delete: if request.auth != null && resource.data.authorId == request.auth.uid;
      }
    }
  }
}
```

---

## 6. Logika Biomekanika & Integrasi Native Android

### 6.1 Rumus Kalkulasi Biomekanika (`FitnessCalculator.kt`)
Seluruh perhitungan otomatis diperbarui saat langkah bertambah atau profil biometrik diubah:
* **Panjang Langkah (*Stride Length*):**
  `strideLengthCm = heightCm * (if Female -> 0.413 else 0.415)`
* **Jarak Tempuh (km):**
  `distanceKm = round((steps * strideLengthCm) / 100000.0, 2 desimal)`
* **Kalori Aktif (kcal):**
  `activeCalories = round(distanceKm * weightKg * 0.75)`
* **Kalori Istirahat / BMR (Mifflin-St Jeor):**
  `BMR = (10 * weightKg) + (6.25 * heightCm) - (5 * age) + (if Female -> -161 else +5)`
* **Menit Aktif:**
  `activeMinutes = steps / 110`
* **Indeks Massa Tubuh (BMI):**
  `bmi = weightKg / (heightM * heightM)` dengan kategori *Underweight, Normal, Overweight, Obese*.

### 6.2 Integrasi Sensor, Service, Notifikasi & Intent
1. **Hardware Step Sensor (`StepSensorManager.kt`):**
   * Prioritas sensor: `Sensor.TYPE_STEP_COUNTER` → fallback `Sensor.TYPE_STEP_DETECTOR` → fallback `Sensor.TYPE_ACCELEROMETER` (deteksi puncak langkah dengan cooldown 300 ms).
   * Menyimpan baseline offset harian per tanggal (`yyyy-MM-dd`) di `SharedPreferences` agar langkah dimulai dari 0 setiap hari baru.
   * Menyediakan tombol simulasi **`+500`** langkah di Dashboard untuk demo/pengujian di emulator.
2. **Foreground Step Service (`StepTrackingService.kt`):**
   * Berjalan dengan tipe `FOREGROUND_SERVICE_TYPE_HEALTH` (Android 14+) dan memperbarui notifikasi persisten secara real-time saat langkah bertambah di latar belakang.
3. **Pelacakan GPS (`LocationTrackingManager.kt` & `RouteScreen.kt`):**
   * Menggunakan `FusedLocationProviderClient` (`ACCESS_FINE_LOCATION`) untuk mencatat koordinat rute, menghitung jarak (`Location.distanceBetween`), durasi, dan pace secara live.
   * Menampilkan jalur polyline pada Canvas peta dark mode interaktif serta menyediakan mode **"Simulasi GPS"** agar dapat didemonstrasikan di dalam ruangan tanpa kendala sinyal/API key.
4. **Notifikasi Pintar & WorkManager (`DailyReminderWorker.kt` & `NotificationHelper.kt`):**
   * **Goal Achieved:** Otomatis terpicu 1x saat langkah mencapai 100% `dailyStepGoal`.
   * **Daily Reminder & Streak Saver (WorkManager):** Dijadwalkan sesuai jam pilihan user di `EditProfileScreen` (persisten di `SharedPreferences`). Worker mengecek apakah target langkah hari ini belum tercapai sebelum mengirim notifikasi.
   * **Weekly Summary & Test Notification:** Tersedia tombol uji notifikasi instan di pengaturan untuk demonstrasi.
   * Aman terhadap izin `POST_NOTIFICATIONS` pada Android 13+.
5. **Implicit Share Intent:**
   * Menggunakan `Intent.ACTION_SEND` (`text/plain`) + `Intent.createChooser` pada `StreakMilestoneScreen`, `CommunityScreen`, dan tombol *Export Activity Summary* di `ProfileScreen`.

---

## 7. Fitur Inovasi & Pengembangan Lanjutan
1. **Smart Health Insight Card (`ProfileScreen.kt`):** Menghitung BMI & BMR otomatis, menampilkan kategori kesehatan, serta memberikan rekomendasi target langkah & kalori personal yang bisa langsung diterapkan dalam satu klik (*"Terapkan Rekomendasi"*).
2. **Sistem Gamifikasi XP, Level & Streak Dinamis:** Pengguna memperoleh XP dari akumulasi langkah dan streak aktif sehingga status `LEVEL X` naik secara dinamis, dilengkapi kapsul progres 7 hari mingguan aktual dan *7-Day Warrior Badge*.
3. **Export Activity Summary:** Mengekspor ringkasan biometrik dan progres harian ke aplikasi eksternal (WhatsApp, Email, Notes) dalam format laporan terstruktur.

---

## 8. Rencana Pengujian & Evaluasi Aplikasi
1. **Unit Testing (`app/src/test/`):**
   * `FitnessCalculatorTest.kt`: Menguji rumus stride length, distance, active/resting calories, BMI, rekomendasi target, XP/Level, dan edge case (input `0`, negatif, atau format tanggal tidak valid).
   * `StatsAndStreakLogicTest.kt`: Menguji logika perhitungan streak (berturut-turut, hari ini 0 tapi kemarin aktif, reset) dan agregasi grafik multi-periode.
2. **Instrumented / Compose UI Testing (`app/src/androidTest/`):**
   * `PulseUiTest.kt`: Memverifikasi tampilan `FitnessWelcomeScreen`, validasi form error di `FitnessSignInScreen`, dan interaksi preset pada `EditMoveGoalsScreen`.
3. **Black-Box Testing & Edge Cases:**
   * Validasi form kosong/invalid, penolakan izin sensor/lokasi/notifikasi (aplikasi tidak crash), serta persistensi data saat offline dan setelah aplikasi ditutup ulang.