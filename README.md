# Pulse (SORA Fitness & Wellness Tracker)

**Aplikasi Pelacak Langkah & Kebugaran Android Berbasis Jetpack Compose, Firebase Auth, Cloud Firestore Offline-First, Sensor Hardware, GPS Tracking, & Notifikasi Native**

---

## 1. Analisis Masalah & Solusi Produk

### 1.1 Latar Belakang Masalah
Menjaga konsistensi aktivitas fisik harian seperti berjalan dan berlari sering menghadapi kendala:
- Perhitungan langkah, jarak, dan kalori yang kurang akurat karena tidak memperhitungkan biometrik pribadi (tinggi, berat, usia, gender).
- Ketergantungan penuh pada koneksi internet sehingga data hilang saat offline (*network drops*).
- Kurangnya pengingat harian, motivasi streak, serta fitur komunitas untuk saling berbagi perkembangan olahraga.

### 1.2 Solusi yang Dihasilkan
**Pulse (SORA)** menyediakan solusi komprehensif berbasis **Android Native**:
- **Offline-First Single Source of Truth**: Cloud Firestore dengan `PersistentCacheSettings` aktif sebagai satu-satunya sumber data (tanpa Room database lokal terpisah untuk mencegah kerancuan data multi-akun).
- **Kalkulasi Biomekanika Presisi**: Perhitungan jarak tempuh, BMR (Mifflin-St Jeor), BMI, kalori aktif, dan rekomendasi target otomatis.
- **Sensor Hardware & Fallback Akselerometer**: Membaca sensor langkah bawaan smartphone (`TYPE_STEP_COUNTER` / `TYPE_STEP_DETECTOR`) dengan fallback algoritma puncak akselerometer.
- **Pelacakan GPS & Peta Canvas Interaktif**: Mencatat jalur lintasan olahraga secara live dengan mode simulasi bawaan untuk kemudahan demonstrasi presentasi.
- **Notifikasi Pintar & WorkManager**: Notifikasi pemicu 100% target (*Goal Achieved*), pengingat streak harian, dan ringkasan mingguan.

---

## 2. Arsitektur MVVM & Aliran Data System

Aplikasi menggunakan arsitektur **MVVM (Model-View-ViewModel)** yang bersih dan terstruktur.

```mermaid
graph TD
    subgraph UI_Layer [UI Layer - Jetpack Compose]
        A[MainActivity & NavHost]
        B[Auth: Welcome, SignIn, PersonalData]
        C[Core: Dashboard, StepDetail, DistanceDetail, CaloriesDetail]
        D[Social & Notes: Community, ShareRoute, PostDetail, Insight]
        E[Profile: Profile, EditProfile, EditHealth, EditMoveGoals]
    end

    subgraph Presentation_Layer [Presentation Layer]
        F[PulseViewModel & UserProfileUiState]
    end

    subgraph Data_Layer [Data Layer - Repositories]
        G[AuthRepository]
        H[UserRepository]
        I[ActivityRepository]
        J[JournalRepository]
        K[CommunityRepository]
    end

    subgraph Backend_Services [Backend & Native Services]
        L[(Firebase Auth)]
        M[(Cloud Firestore + Persistent Cache)]
        N[StepSensorManager & StepTrackingService]
        O[LocationTrackingManager]
        P[WorkManager & NotificationHelper]
    end

    UI_Layer -->|Events / Actions| Presentation_Layer
    Presentation_Layer -->|Observes StateFlow| UI_Layer
    Presentation_Layer -->|Suspend Calls & Flows| Data_Layer
    Data_Layer --> L
    Data_Layer --> M
    Presentation_Layer --> N
    Presentation_Layer --> O
    Presentation_Layer --> P
```

---

## 3. Skema Database Cloud Firestore & Security Rules

### 3.1 Skema Koleksi NoSQL

```text
firestore-root/
├── users/ (Collection)
│   └── {uid}/ (Document)
│       ├── fullName: String
│       ├── email: String
│       ├── photoUri: String
│       ├── birthDate: String
│       ├── gender: String ("Male" | "Female")
│       ├── heightCm: Int
│       ├── weightKg: Double
│       ├── dailyStepGoal: Int
│       ├── dailyCalorieGoal: Int
│       ├── currentStreak: Int
│       ├── xp: Int
│       ├── level: Int
│       │
│       ├── daily_activities/ (Subcollection)
│       │   └── {yyyy-MM-dd}/ (Document)
│       │       ├── dateKey: String
│       │       ├── steps: Int
│       │       ├── distanceKm: Double
│       │       ├── caloriesKcal: Int
│       │       ├── restingKcal: Int
│       │       ├── activeMinutes: Int
│       │       └── hourlySteps: Map<String, Int>  // {"08:00": 1200, "10:00": 850}
│       │
│       └── journal_notes/ (Subcollection)
│           └── {noteId}/ (Document)
│               ├── id: String
│               ├── content: String
│               ├── wordCount: Int
│               └── updatedAt: Long
│
└── community_posts/ (Collection)
    └── {postId}/ (Document)
        ├── id: String
        ├── authorId: String
        ├── authorName: String
        ├── content: String
        ├── distanceText: String
        ├── paceText: String
        ├── caloriesText: String
        ├── stepsCount: Int
        ├── routePoints: Array<Map<String, Double>>
        ├── likedBy: Array<String>
        ├── commentsCount: Int
        ├── createdAt: Long
        │
        └── comments/ (Subcollection)
            └── {commentId}/ (Document)
                ├── id: String
                ├── authorId: String
                ├── authorName: String
                ├── text: String
                └── createdAt: Long
```

### 3.2 Security Rules Cloud Firestore (`firestore.rules`)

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

## 4. Daftar Layar & Matriks Operasi CRUD

### 4.1 Inventaris Layar Navigasi (`MainActivity.kt`)

| No. | Layar | Rute Navigasi | Deskripsi & Fungsi Utama |
| :---: | :--- | :--- | :--- |
| 1 | `FitnessWelcomeScreen` | `welcome` | Layar pembuka & branding SORA |
| 2 | `FitnessSignInScreen` | `sign_in` | Login, Sign Up mandiri, & Reset Password |
| 3 | `PersonalDataScreen` | `personal_data` | Onboarding biometrik (Tanggal lahir, Tinggi, Berat, Gender) |
| 4 | `FitnessDashboardScreen` | `home` | Hub utama: progres melingkar, tombol `+500`, & kartu metrik |
| 5 | `StepCountDetailScreen` | `step_count_detail` | Detail langkah + grafik bar *Day/Week/Month/Year* |
| 6 | `DistanceDetailScreen` | `distance_detail` | Detail jarak + Arc Hero + statistik *Avg/High/Low* |
| 7 | `CaloriesDetailScreen` | `calories_detail` | Detail kalori (*Burning time, Active kcal, Resting kcal*) |
| 8 | `InsightScreen` | `insight` | Jurnal catatan harian (CRUD), kutipan, & Bio-Rhythm Flow |
| 9 | `CommunityFeedScreen` | `community` | Feed komunitas real-time, pencarian, like, edit, & hapus post |
| 10 | `GpsRouteScreen` | `route_screen` | Peta Canvas Dark Mode, pelacakan live, & simulasi GPS |
| 11 | `ShareRouteScreen` | `share_route` | Berbagi hasil sesi olahraga ke feed komunitas |
| 12 | `PostDetailScreen` | `post_detail/{postId}` | Detail postingan, peta rute, komentar real-time, & hapus komentar |
| 13 | `ProfileScreen` | `profile` | Profil, Smart Health Insight, terapkan rekomendasi, & ekspor laporan |
| 14 | `EditProfileScreen` | `edit_profile` | Edit nama, foto profil (Photo Picker), ganti password, & notifikasi |
| 15 | `EditHealthDetailsScreen` | `edit_health` | Edit tanggal lahir, gender, tinggi, dan berat badan |
| 16 | `EditMoveGoalsScreen` | `edit_move_goal` | Edit target kalori harian & target langkah harian |
| 17 | `StreakMilestoneScreen` | `streak_milestone` | Pencapaian streak, kapsul mingguan aktual, & *7-Day Warrior Badge* |

### 4.2 Matriks Operasi CRUD Lengkap

| Fitur / Modul | Create (Tambah) | Read (Baca) | Update (Ubah) | Delete (Hapus) |
| :--- | :--- | :--- | :--- | :--- |
| **Autentikasi & Akun** | Sign Up email & password | Membaca status `currentUser` saat aplikasi dibuka | Ganti Password & foto profil | Log Out (hapus sesi lokal) |
| **Profil & Biometrik** | Auto-create `users/{uid}` | Membaca profil, BMR, BMI, XP/Level secara real-time | Edit nama, biometrik, target langkah, & target kalori | - |
| **Aktivitas & Langkah** | Catat `daily_activities/{dateKey}` | Membaca langkah, jarak, kalori, & distribusi `hourlySteps` | Update langkah dari sensor/simulasi `+500` | Reset simulasi langkah debug |
| **Jurnal Harian** | Tambah catatan harian di `InsightScreen` | Membaca riwayat catatan harian dari Firestore | Edit isi catatan & hitung kata otomatis | Hapus catatan individual dengan konfirmasi |
| **Komunitas & Komentar**| Buat post di `ShareRouteScreen` & komentar di `PostDetail` | Membaca feed postingan & daftar komentar real-time | Edit caption post milik sendiri & toggle Like | Hapus post atau komentar milik sendiri |

---

## 5. Integrasi Native Android

1. **Hardware Step Sensor & Fallback Akselerometer (`StepSensorManager.kt`)**:
   - Membaca `Sensor.TYPE_STEP_COUNTER` / `TYPE_STEP_DETECTOR`. Jika perangkat tidak memiliki sensor langkah hardware, otomatis fallback ke `Sensor.TYPE_ACCELEROMETER` (deteksi puncak magnitudo > 12.5 m/s² dengan cooldown 300 ms).
   - Menyimpan offset & langkah manual persisten per tanggal (`yyyy-MM-dd`) di `SharedPreferences`.
2. **Foreground Step Service (`StepTrackingService.kt`)**:
   - Berjalan kontinu di latar belakang dengan tipe `FOREGROUND_SERVICE_TYPE_HEALTH` (Android 14+), memperbarui notifikasi persisten real-time ("Langkah hari ini: X langkah • Y km").
3. **Pelacakan GPS & Peta Canvas Interaktif (`LocationTrackingManager.kt` & `RouteScreen.kt`)**:
   - Melacak koordinat GPS (`android.location.LocationManager`), menghitung jarak kumulatif (`Location.distanceBetween`), waktu, pace, dan kalori.
   - Peta Dark Mode Canvas menggambar polyline rute secara otomatis tanpa ketergantungan Google Maps API Key. Dilengkapi mode **"Simulasi GPS"** untuk demo indoor.
4. **WorkManager & Local Notifications (`DailyReminderWorker.kt` & `NotificationHelper.kt`)**:
   - *Goal Achieved Notification*: Terpemicu otomatis saat langkah mencapai 100% target.
   - *Daily Reminder Worker*: Dijadwalkan sesuai jam pilihan pengguna. Mengecek apakah target langkah belum tercapai sebelum mengirim notifikasi pengingat sisa langkah.
   - *Aman Izin Runtime*: Mengecek `POST_NOTIFICATIONS` pada Android 13+ untuk mencegah `SecurityException`.
5. **Photo Picker & Implicit Share Intent**:
   - Photo Picker native (`ActivityResultContracts.PickVisualMedia`) di `EditProfileScreen`.
   - Implicit Share Intent (`Intent.ACTION_SEND`) pada `StreakMilestoneScreen`, `CommunityScreen`, dan tombol *Export Activity Summary* di `ProfileScreen`.

---

## 6. Skenario Pengujian & Hasil Evaluasi

### 6.1 Unit Tests (`app/src/test/java/com/example/pulse/`)

| File Test | Kasus Uji | Ekspektasi Hasil | Status |
| :--- | :--- | :--- | :---: |
| `FitnessCalculatorTest` | Stride length Male & Female | Male 175cm -> 72.62cm, Female 160cm -> 66.08cm | PASS |
| `FitnessCalculatorTest` | Kalkulasi jarak & kalori aktif | 10.000 langkah -> 7.26 km & > 0 kcal | PASS |
| `FitnessCalculatorTest` | Mifflin-St Jeor BMR & BMI | Kategori Underweight, Normal, Overweight, Obese sesuai | PASS |
| `FitnessCalculatorTest` | Edge case input 0 / invalid date | Mengembalikan nilai default aman (22.0 BMI, age 28) | PASS |
| `StatsAndStreakLogicTest` | Agregasi grafik & Summary | Perhitungan Avg, Highest, Lowest akurat | PASS |
| `StatsAndStreakLogicTest` | Validasi email & password | Email wajib berformat `@` & `.`, password >= 6 karakter | PASS |

### 6.2 Instrumented / Compose UI Tests (`app/src/androidTest/java/com/example/pulse/`)

| File Test | Kasus Uji | Ekspektasi Hasil | Status |
| :--- | :--- | :--- | :---: |
| `PulseUiTest` | `FitnessWelcomeScreen` | Teks "SORA" dan tombol "Get Started" tampil | PASS |
| `PulseUiTest` | `FitnessSignInScreen` | Teks "EMAIL", "PASSWORD", dan tombol "Login" tampil | PASS |
| `PulseUiTest` | `EditMoveGoalsScreen` | Teks "What is your daily target?" dan preset kalori tampil | PASS |

---

## 7. Panduan Setup & Skenario Demo Presentasi 5 Menit

### 7.1 Langkah Setup Proyek
1. Clone repository ini:
   ```bash
   git clone https://github.com/SalhanCahyanto/SoraMobileApp.git
   ```
2. Buka proyek di **Android Studio Ladybug (2024.2.1+)**.
3. Letakkan file `google-services.json` milik Firebase project Anda di folder `app/`.
4. Jalankan **Gradle Sync** dan *Build Project*.

### 7.2 Skenario Demo Presentasi 5 Menit (Panduan Dosen Penguji)
1. **Autentikasi & Onboarding (1 Menit)**:
   - Buka aplikasi -> Tampilan `FitnessWelcomeScreen` -> `FitnessSignInScreen`.
   - Coba daftar akun baru (Sign Up) -> Aplikasi otomatis membuat dokumen `users/{uid}` di Firestore dan masuk ke `PersonalDataScreen`.
2. **Dashboard & Simulasi Langkah `+500` (1 Menit)**:
   - Di `FitnessDashboardScreen`, perhatikan tanggal hari ini tampil dinamis.
   - Tekan tombol **`+500`** beberapa kali -> Angka langkah, lingkaran progres, jarak, kalori, dan XP langsung naik secara real-time.
   - Saat mencapai 100% target, notifikasi *Goal Achieved* muncul secara native.
3. **Peta GPS Live & Simulasi Rute (1 Menit)**:
   - Buka menu **Route** -> Tekan tombol **"Simulasi GPS 🚀"**.
   - Peta Dark Mode Canvas menggambar jalur polyline bergerak secara live beserta statistik Distance, Calories, Steps, dan Pace.
   - Tekan **"Finish & Share"** -> Sesi tersimpan ke Firestore dan masuk ke `ShareRouteScreen` untuk diposting ke komunitas.
4. **CRUD Komunitas & Jurnal Harian (1 Menit)**:
   - Di `CommunityScreen`, postingan yang baru dibuat muncul secara real-time. Cobalah fitur **Toggle Like**, **Edit Caption**, dan **Delete Post**.
   - Buka `InsightScreen` -> Tambah & Edit Catatan Harian -> Catatan tersimpan dengan status `"Synced to Cloud"`.
5. **Smart Health Insight & Ekspor Laporan (1 Menit)**:
   - Buka `ProfileScreen` -> Lihat BMI/BMR otomatis -> Tekan **"Terapkan Rekomendasi 🎯"** -> Target langkah & kalori di Firestore otomatis terupdate.
   - Tekan **"Export Activity Summary"** -> Buka Android Share Sheet untuk membagikan laporan ringkasan olahraga.
