package com.example.core.cvar

enum class CVarCategory(val label: String) {
    ALL("Semua"),
    WUWA_CORE("WuWa / Android Vulkan"),
    RENDERING("Resolusi & World"),
    FPS("FPS & Pacing"),
    LIGHTING("Shadow & UE5 Lumen"),
    TEXTURE("Tekstur & Stream"),
    EFFECTS("Efek & Post-Process"),
    MEMORY("Memori & GC"),
    UE3_CLASSIC("UE3 Klasik")
}

enum class CVarGameProfile(
    val label: String,
    val fullName: String,
    val engineVersion: String,
    val configPathHint: String,
    val summaryNote: String
) {
    ALL(
        label = "Semua Game",
        fullName = "Semua Game UE3 / UE4 / UE5",
        engineVersion = "UE3 / UE4 / UE5",
        configPathHint = "Android/data/<package>/files/UE4Game atau UE5Game/.../Saved/Config/Android/Engine.ini",
        summaryNote = "Katalog lengkap Console Variables Unreal Engine 3, 4, dan 5 untuk optimasi FPS, thermal, dan stabilitas."
    ),
    WUWA(
        label = "WuWa (UE4)",
        fullName = "Wuthering Waves",
        engineVersion = "Unreal Engine 4",
        configPathHint = "/storage/emulated/0/Android/data/com.kurogame.wutheringwaves.global/files/UE4Game/Client/Client/Saved/Config/Android/Engine.ini",
        summaryNote = "Termasuk pipeline Vulkan Only anti-crash, GC aman, shadow, fog, foliage, & dp.Override / KuroFI."
    ),
    NTE(
        label = "NTE (UE5)",
        fullName = "Neverness to Everness",
        engineVersion = "Unreal Engine 5",
        configPathHint = "Folder game NTE / Saved/Config/Android/Engine.ini (atau Windows/Engine.ini)",
        summaryNote = "Fokus traversal kota Hethereau: async loading, Lumen, Nanite, shadow cascade, & hapus blur."
    ),
    SILVER_PALACE(
        label = "Silver Palace",
        fullName = "Silver Palace",
        engineVersion = "Unreal Engine 5",
        configPathHint = "Folder game Silver Palace / Saved/Config/Android/Engine.ini",
        summaryNote = "Game UE5 berat di kota Silvernia — pangkas Lumen, VolumetricFog, SSR, dan jaga RAM PoolSize aman."
    ),
    UE3_GAMES(
        label = "UE3 Klasik",
        fullName = "Game Unreal Engine 3",
        engineVersion = "Unreal Engine 3",
        configPathHint = "Folder Config game / SystemSettings atau BaseEngine.ini / Coalesced.ini",
        summaryNote = "Referensi lengkap CVar klasik UE3 (SystemSettings) untuk memangkas shadow, bloom, fog & efek berat."
    ),
    UE_GENERAL(
        label = "UE4/5 Umum",
        fullName = "UE4 / UE5 Mobile Umum",
        engineVersion = "UE4 / UE5",
        configPathHint = "Android/data/<package_game>/files/UE4Game/<Project>/<Project>/Saved/Config/Android/Engine.ini",
        summaryNote = "Cocok untuk Tower of Fantasy, Arena Breakout, Delta Force & game Unreal modern lainnya."
    )
}

enum class CVarTier(val label: String) {
    PERF("Kentang / FPS"),
    BALANCED("Seimbang"),
    QUALITY("HD / Visual")
}

enum class CVarRisk(val label: String) {
    LOW("Rendah (Aman)"),
    MEDIUM("Sedang"),
    HIGH("Tinggi (Waspada)")
}

data class CVarEntry(
    val name: String,
    val category: CVarCategory,
    val engineTag: String,
    val perfValue: String,
    val balancedValue: String,
    val qualityValue: String,
    val recommendedText: String,
    val explanation: String,
    val benefit: String,
    val risk: String,
    val riskLevel: CVarRisk,
    val section: String = "[SystemSettings]",
    val games: Set<CVarGameProfile> = setOf(
        CVarGameProfile.WUWA,
        CVarGameProfile.NTE,
        CVarGameProfile.SILVER_PALACE,
        CVarGameProfile.UE_GENERAL
    )
)

object CVarCatalog {

    val entries: List<CVarEntry> = listOf(
        // === WUWA / ANDROID VULKAN CORE ===
        CVarEntry(
            name = "dp.Override",
            category = CVarCategory.WUWA_CORE,
            engineTag = "UE4/5 • Dampak Tinggi",
            perfValue = "",
            balancedValue = "Android_Adreno825",
            qualityValue = "Android_Adreno825",
            recommendedText = "Kosongkan (No Spoof) untuk paling stabil & adem; isi Android_Adreno825 hanya di flagship/cooler.",
            explanation = "Mengganti Device Profile aktif langsung lewat Engine.ini tanpa perlu menulis file DeviceProfiles.ini.",
            benefit = "Bisa membuka opsi grafis tinggi atau fitur frame interpolation bawaan profil flagship.",
            risk = "Spoof di chipset entry/mid bisa memicu panas ekstrem, lag, atau force-close.",
            riskLevel = CVarRisk.HIGH,
            games = setOf(CVarGameProfile.WUWA, CVarGameProfile.UE_GENERAL)
        ),
        CVarEntry(
            name = "r.Android.VulkanSetting",
            category = CVarCategory.WUWA_CORE,
            engineTag = "UE4 Android • Dampak Tinggi",
            perfValue = "1",
            balancedValue = "1",
            qualityValue = "1",
            recommendedText = "1 untuk memaksa konfigurasi pipeline Vulkan khusus Android.",
            explanation = "Mengaktifkan konfigurasi pipeline Vulkan Android di dalam [SystemSettings] Engine.ini.",
            benefit = "Overhead driver lebih rendah & stabilitas shader lebih baik di GPU modern.",
            risk = "GPU lawas tanpa dukungan Vulkan 1.1 lengkap bisa glitch atau crash.",
            riskLevel = CVarRisk.MEDIUM,
            games = setOf(CVarGameProfile.WUWA, CVarGameProfile.UE_GENERAL)
        ),
        CVarEntry(
            name = "r.Android.DisableVulkanSM5Support",
            category = CVarCategory.WUWA_CORE,
            engineTag = "UE4 Android • Anti-Crash",
            perfValue = "1",
            balancedValue = "1",
            qualityValue = "1",
            recommendedText = "Wajib bernilai 1 di Android!",
            explanation = "Mencegah game mencari shader Desktop SM5 dan memaksa memakai shader Mobile Vulkan ES3_1.",
            benefit = "Mencegah force-close saat loading awal dengan mode Vulkan di Android.",
            risk = "Menyetel 0 hampir pasti memicu crash di perangkat mobile.",
            riskLevel = CVarRisk.HIGH,
            games = setOf(CVarGameProfile.WUWA, CVarGameProfile.UE_GENERAL)
        ),
        CVarEntry(
            name = "r.Android.DisableOpenGLES31Support",
            category = CVarCategory.WUWA_CORE,
            engineTag = "UE4 Android • Vulkan Only",
            perfValue = "1",
            balancedValue = "1",
            qualityValue = "0",
            recommendedText = "1 untuk memaksa Vulkan Only; 0 jika perangkat lebih stabil di OpenGL ES.",
            explanation = "Menonaktifkan fallback OpenGL ES 3.1 sehingga Unreal Engine hanya berjalan di Vulkan.",
            benefit = "FPS lebih konsisten & draw call lebih efisien di Snapdragon/Dimensity terbaru.",
            risk = "Beberapa GPU Mali/Helio lawas lebih stabil dengan OpenGL ES (nilai 0).",
            riskLevel = CVarRisk.MEDIUM,
            games = setOf(CVarGameProfile.WUWA, CVarGameProfile.UE_GENERAL)
        ),
        CVarEntry(
            name = "r.Android.DisableVulkanSupport",
            category = CVarCategory.WUWA_CORE,
            engineTag = "UE4 Android",
            perfValue = "0",
            balancedValue = "0",
            qualityValue = "0",
            recommendedText = "0 supaya dukungan Vulkan aktif; 1 hanya jika terpaksa pakai OpenGL ES.",
            explanation = "Saklar utama mengizinkan atau memblokir backend grafis Vulkan.",
            benefit = "0 menjaga akses ke pipeline Vulkan performa tinggi.",
            risk = "Setel 1 hanya untuk troubleshooting crash driver Vulkan.",
            riskLevel = CVarRisk.MEDIUM,
            section = "[/Script/Engine.RendererSettings]",
            games = setOf(CVarGameProfile.WUWA, CVarGameProfile.UE_GENERAL)
        ),
        CVarEntry(
            name = "r.KuroFI.Enable",
            category = CVarCategory.WUWA_CORE,
            engineTag = "WuWa • Frame Interpolation",
            perfValue = "0",
            balancedValue = "0",
            qualityValue = "1",
            recommendedText = "1 hanya di flagship dengan pendingin/spoof profil yang mendukung; 0 untuk latency terendah & adem.",
            explanation = "Mengaktifkan Frame Interpolation bawaan Kuro Games pada Engine.ini.",
            benefit = "Gerakan terlihat jauh lebih halus (mendekati 2x framerate tampilan).",
            risk = "Menambah panas & input delay; berisiko artefak/crash jika profil GPU tidak cocok.",
            riskLevel = CVarRisk.HIGH,
            games = setOf(CVarGameProfile.WUWA)
        ),
        CVarEntry(
            name = "r.MobileMSAA",
            category = CVarCategory.WUWA_CORE,
            engineTag = "UE4/5 Mobile",
            perfValue = "0",
            balancedValue = "0",
            qualityValue = "2",
            recommendedText = "0 untuk hemat GPU besar-besaran di layar HP.",
            explanation = "Multi-Sample Anti-Aliasing khusus mobile forward renderer (0=Off, 2/4=MSAA).",
            benefit = "0 langsung menaikkan headroom GPU & menurunkan suhu.",
            risk = "4x MSAA sangat boros bandwidth VRAM pada resolusi FHD+.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.Mobile.DisableVertexFog",
            category = CVarCategory.WUWA_CORE,
            engineTag = "UE4 Mobile",
            perfValue = "1",
            balancedValue = "1",
            qualityValue = "0",
            recommendedText = "1 untuk visual lebih bersih & hemat fillrate GPU.",
            explanation = "Mematikan kabut vertex sederhana pada shader mobile.",
            benefit = "Menambah ketajaman jarak jauh sekaligus meringankan render.",
            risk = "Transisi langit/horizon terasa sedikit lebih tegas.",
            riskLevel = CVarRisk.LOW,
            games = setOf(CVarGameProfile.WUWA, CVarGameProfile.UE_GENERAL)
        ),
        CVarEntry(
            name = "r.MaterialQualityLevel",
            category = CVarCategory.WUWA_CORE,
            engineTag = "UE4/5",
            perfValue = "0",
            balancedValue = "1",
            qualityValue = "2",
            recommendedText = "0=Low (FPS maks), 1=Medium/High, 2=High/Epic.",
            explanation = "Mengontrol kompleksitas node shader material (logam, kain, air, efek kulit).",
            benefit = "Level 0 memangkas jumlah instruksi GPU di seluruh objek dunia.",
            risk = "Permukaan air & armor tampak lebih sederhana.",
            riskLevel = CVarRisk.LOW
        ),

        // === RESOLUSI & WORLD ===
        CVarEntry(
            name = "r.ScreenPercentage",
            category = CVarCategory.RENDERING,
            engineTag = "UE4 / UE5 • Wajib",
            perfValue = "65",
            balancedValue = "80",
            qualityValue = "100",
            recommendedText = "70–80 (sweet spot tajam + ringan); 55–65 khusus HP kentang.",
            explanation = "Skala resolusi render 3D internal relatif ke layar (UI tetap tajam).",
            benefit = "Peningkat FPS #1 paling terasa & bikin suhu turun cepat.",
            risk = "Di bawah 60 membuat teks & objek jauh buram/pecah.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.DynamicRes.OperationMode",
            category = CVarCategory.RENDERING,
            engineTag = "UE4 / UE5",
            perfValue = "2",
            balancedValue = "1",
            qualityValue = "0",
            recommendedText = "2 saat fight ramai / HP panas; 0 jika mau ketajaman konstan.",
            explanation = "0=Off, 1=Manual, 2=Otomatis menurunkan resolusi saat frame time naik.",
            benefit = "Menahan drop FPS mendadak saat ulti ramai.",
            risk = "Resolusi sedikit naik-turun sesaat waktu GPU penuh beban.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.DynamicRes.MinPercentage",
            category = CVarCategory.RENDERING,
            engineTag = "UE4 / UE5",
            perfValue = "55",
            balancedValue = "65",
            qualityValue = "80",
            recommendedText = "60–65 agar tidak pernah terlalu buram.",
            explanation = "Batas bawah resolusi saat Dynamic Resolution aktif.",
            benefit = "Menjaga keterbacaan visual sekaligus frame pacing stabil.",
            risk = "Terlalu tinggi (> 90) bikin DynamicRes tidak terasa.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.MobileContentScaleFactor",
            category = CVarCategory.RENDERING,
            engineTag = "UE Mobile",
            perfValue = "0.75",
            balancedValue = "0.9",
            qualityValue = "1.0",
            recommendedText = "0.75–0.85 untuk mid-range; 1.0 di flagship.",
            explanation = "Skala framebuffer mobile langsung sebelum post-process.",
            benefit = "Hemat bandwidth GPU besar-besaran pada layar FHD+ / 1.5K.",
            risk = "Sebagian game mengunci via DeviceProfiles.ini.",
            riskLevel = CVarRisk.MEDIUM
        ),
        CVarEntry(
            name = "r.ViewDistanceScale",
            category = CVarCategory.RENDERING,
            engineTag = "UE4 / UE5",
            perfValue = "0.60",
            balancedValue = "0.85",
            qualityValue = "1.1",
            recommendedText = "0.65–0.88 di open-world agar CPU lega.",
            explanation = "Jarak tampil bangunan kecil, batu, props, dan dekorasi.",
            benefit = "Mengurangi draw call CPU & GPU drastis.",
            risk = "Objek jauh muncul mendadak (pop-in).",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "foliage.DensityScale",
            category = CVarCategory.RENDERING,
            engineTag = "UE4 / UE5",
            perfValue = "0.25",
            balancedValue = "0.45",
            qualityValue = "1.0",
            recommendedText = "0.30–0.45 di WuWa & map rumput luas.",
            explanation = "Kepadatan semak, pohon kecil, dan vegetasi 3D.",
            benefit = "Memangkas stutter berat saat lari di padang rumput.",
            risk = "Hindari 0 bila tetap ingin suasana alami.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "foliage.LODDistanceScale",
            category = CVarCategory.RENDERING,
            engineTag = "UE4 / UE5",
            perfValue = "0.45",
            balancedValue = "0.62",
            qualityValue = "1.0",
            recommendedText = "0.50–0.65 untuk pangkas poligon pohon kejauhan.",
            explanation = "Jarak perpindahan detail (LOD) pepohonan & semak.",
            benefit = "Mengurangi beban GPU di hutan/kota tanpa menghilangkan vegetasi dekat.",
            risk = "Pohon jauh tampak lebih kaku.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "grass.DensityScale",
            category = CVarCategory.RENDERING,
            engineTag = "UE4 / UE5",
            perfValue = "0.15",
            balancedValue = "0.35",
            qualityValue = "1.0",
            recommendedText = "0.20–0.40 untuk FPS rata & suhu lebih dingin.",
            explanation = "Kepadatan rumput pendek di permukaan tanah.",
            benefit = "Menghemat overdraw GPU besar pada angle kamera rendah.",
            risk = "Tanah tampak lebih polos.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.AntiAliasingMethod",
            category = CVarCategory.RENDERING,
            engineTag = "UE4 / UE5",
            perfValue = "1",
            balancedValue = "1",
            qualityValue = "2",
            recommendedText = "1 (FXAA) untuk jernih & ringan; 2 (TAA) untuk tepi lebih halus.",
            explanation = "0=Off, 1=FXAA, 2=TAA, 4=TSR (UE5 berat).",
            benefit = "FXAA jauh lebih ringan & bebas ghosting.",
            risk = "0 bikin garis bergerigi; 4 (TSR) berat di non-flagship.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.PostProcessAAQuality",
            category = CVarCategory.RENDERING,
            engineTag = "UE4 / UE5",
            perfValue = "1",
            balancedValue = "2",
            qualityValue = "4",
            recommendedText = "1–2 (tajam, bebas ghosting & ringan).",
            explanation = "Tingkat kualitas anti-aliasing pasca-proses (0–6).",
            benefit = "Mengurangi blur TAA sambil menghemat beban GPU.",
            risk = "0 memunculkan shimmering pada tepi objek.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.DetailMode",
            category = CVarCategory.RENDERING,
            engineTag = "UE4 / UE5",
            perfValue = "0",
            balancedValue = "1",
            qualityValue = "2",
            recommendedText = "0 untuk RAM 4–6GB, 1–2 untuk mid/flagship.",
            explanation = "Tingkat detail aset lingkungan non-esensial.",
            benefit = "Mengurangi draw call di kota padat (NTE / Silvernia).",
            risk = "Dekorasi dinding/jalan kecil tidak tampil.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.SkeletalMeshLODBias",
            category = CVarCategory.RENDERING,
            engineTag = "UE4 / UE5",
            perfValue = "1",
            balancedValue = "0",
            qualityValue = "0",
            recommendedText = "0 agar karakter tetap halus; 1 hanya bila NPC ramai bikin lag.",
            explanation = "Offset LOD model karakter/NPC (+1 lebih ringan).",
            benefit = "Meringankan vertex shader saat pertempuran ramai.",
            risk = "Nilai ≥ 2 bikin karakter tampak kotak dari dekat.",
            riskLevel = CVarRisk.MEDIUM
        ),
        CVarEntry(
            name = "r.ParticleLODBias",
            category = CVarCategory.RENDERING,
            engineTag = "UE4 / UE5",
            perfValue = "2",
            balancedValue = "1",
            qualityValue = "0",
            recommendedText = "1–2 agar spam ulti/VFX tidak menjatuhkan FPS.",
            explanation = "Mengurangi kompleksitas partikel efek skill.",
            benefit = "Sangat efektif menjaga FPS stabil saat boss fight ToA/WhiWa.",
            risk = "Efek skill terasa sedikit lebih tipis.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.EmitterSpawnRateScale",
            category = CVarCategory.RENDERING,
            engineTag = "UE4 / UE5",
            perfValue = "0.5",
            balancedValue = "0.75",
            qualityValue = "1.0",
            recommendedText = "0.6–0.75 (VFX tetap keren tapi overdraw turun drastis).",
            explanation = "Skala jumlah partikel yang dimunculkan per detik oleh efek skill/cuaca.",
            benefit = "Mencegah GPU spike saat ledakan efek bertumpuk.",
            risk = "Terlalu kecil (< 0.3) bisa menyamarkan indikator serangan tertentu.",
            riskLevel = CVarRisk.MEDIUM
        ),

        // === FPS & PACING ===
        CVarEntry(
            name = "t.MaxFPS",
            category = CVarCategory.FPS,
            engineTag = "UE4 / UE5 • Wajib",
            perfValue = "60",
            balancedValue = "45",
            qualityValue = "120",
            recommendedText = "45 untuk adem stabil; 60 daily; 90/120 khusus flagship + kipas.",
            explanation = "Batas maksimum FPS di level engine game.",
            benefit = "FPS terkunci stabil jauh lebih mulus daripada naik-turun ekstrem.",
            risk = "Tidak menembus kunci server bila diblokir game.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.MaxFPS",
            category = CVarCategory.FPS,
            engineTag = "UE4 • Alternatif WuWa",
            perfValue = "60",
            balancedValue = "60",
            qualityValue = "120",
            recommendedText = "Samakan nilainya dengan t.MaxFPS (mis. 60 atau 120).",
            explanation = "Alias framerate limiter yang dipakai pada beberapa patch konfigurasi WuWa.",
            benefit = "Membantu memaksa target frame rate engine.",
            risk = "Tidak semua build membaca key ini — selalu pasangkan dengan t.MaxFPS.",
            riskLevel = CVarRisk.LOW,
            games = setOf(CVarGameProfile.WUWA)
        ),
        CVarEntry(
            name = "bSmoothFrameRate",
            category = CVarCategory.FPS,
            engineTag = "UE3 / UE4 • Unlock FPS",
            perfValue = "False",
            balancedValue = "False",
            qualityValue = "False",
            recommendedText = "False agar engine tidak menahan framerate ke kisaran 30–60.",
            explanation = "Saklar pembatas smoothing framerate bawaan Unreal Engine 3 & 4.",
            benefit = "Wajib dimatikan (False) saat mencoba target 90/120 FPS.",
            risk = "Di HP lemah, mematikan tanpa cap t.MaxFPS membuat panas naik.",
            riskLevel = CVarRisk.LOW,
            games = setOf(CVarGameProfile.WUWA, CVarGameProfile.UE3_GAMES, CVarGameProfile.UE_GENERAL)
        ),
        CVarEntry(
            name = "r.VSync",
            category = CVarCategory.FPS,
            engineTag = "UE4 / UE5",
            perfValue = "0",
            balancedValue = "0",
            qualityValue = "1",
            recommendedText = "0 untuk respons dodge/parry lebih cepat; 1 jika terasa tearing.",
            explanation = "Sinkronisasi vertikal output frame ke refresh rate layar.",
            benefit = "Mengurangi input latency saat bertarung.",
            risk = "Frame pacing bisa sedikit tidak rata pada panel 60Hz.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.OneFrameThreadLag",
            category = CVarCategory.FPS,
            engineTag = "UE3 / UE4 / UE5",
            perfValue = "1",
            balancedValue = "1",
            qualityValue = "0",
            recommendedText = "1 untuk FPS lebih tinggi & stabil di mobile.",
            explanation = "Izinkan CPU menyiapkan frame berikutnya selagi GPU bekerja.",
            benefit = "Menaikkan FPS nyata di kondisi CPU-bound.",
            risk = "Menambah ~1 frame latency.",
            riskLevel = CVarRisk.LOW,
            games = setOf(CVarGameProfile.WUWA, CVarGameProfile.NTE, CVarGameProfile.SILVER_PALACE, CVarGameProfile.UE3_GAMES, CVarGameProfile.UE_GENERAL)
        ),
        CVarEntry(
            name = "r.FinishCurrentFrame",
            category = CVarCategory.FPS,
            engineTag = "UE4 / UE5",
            perfValue = "0",
            balancedValue = "0",
            qualityValue = "0",
            recommendedText = "Wajib 0 di Android!",
            explanation = "Jika 1, CPU dipaksa menunggu GPU selesai di setiap frame.",
            benefit = "0 menjaga paralelisme penuh CPU/GPU.",
            risk = "Nilai 1 memotong FPS hingga 30–50%.",
            riskLevel = CVarRisk.MEDIUM
        ),
        CVarEntry(
            name = "rhi.SyncInterval",
            category = CVarCategory.FPS,
            engineTag = "UE RHI",
            perfValue = "0",
            balancedValue = "1",
            qualityValue = "1",
            recommendedText = "1 untuk adem stabil; 0 untuk latency terendah.",
            explanation = "Interval sinkronisasi presentasi swapchain GPU.",
            benefit = "Membantu ritme frame 30/60/120 Hz konsisten.",
            risk = "0 dapat menaikkan suhu lebih cepat.",
            riskLevel = CVarRisk.MEDIUM
        ),
        CVarEntry(
            name = "r.HZBOcclusion",
            category = CVarCategory.FPS,
            engineTag = "UE4 / UE5",
            perfValue = "1",
            balancedValue = "1",
            qualityValue = "1",
            recommendedText = "1 di area kota / banyak gedung.",
            explanation = "Occlusion culling berbasis Hierarchical Z-Buffer.",
            benefit = "Tidak membuang GPU untuk merender objek di balik tembok.",
            risk = "Sangat jarang kedip 1 frame di sudut ekstrem.",
            riskLevel = CVarRisk.LOW
        ),

        // === SHADOW, LIGHTING & UE5 LUMEN ===
        CVarEntry(
            name = "r.ShadowQuality",
            category = CVarCategory.LIGHTING,
            engineTag = "UE4 / UE5 • Pengaruh Besar",
            perfValue = "0",
            balancedValue = "2",
            qualityValue = "4",
            recommendedText = "0 (FPS maks) atau 1–2 (bayangan tetap ada tapi adem).",
            explanation = "Kualitas bayangan dinamis (0=Off s.d. 5=Cinematic).",
            benefit = "Penghemat GPU & suhu terbesar #2 setelah resolusi.",
            risk = "0 membuat dunia terlihat datar.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.Shadow.MaxResolution",
            category = CVarCategory.LIGHTING,
            engineTag = "UE4 / UE5",
            perfValue = "256",
            balancedValue = "512",
            qualityValue = "1024",
            recommendedText = "512 paling ideal di layar HP; 256 untuk kentang.",
            explanation = "Resolusi peta bayangan per lampu.",
            benefit = "Hemat memori GPU besar tanpa merusak ketajaman di layar kecil.",
            risk = "Di bawah 256 membuat bayangan bergerigi.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.Shadow.MaxCSMResolution",
            category = CVarCategory.LIGHTING,
            engineTag = "UE4 / UE5 • WuWa",
            perfValue = "512",
            balancedValue = "1024",
            qualityValue = "2048",
            recommendedText = "512–1024 sudah sangat tajam di layar HP.",
            explanation = "Resolusi maksimum Cascaded Shadow Map untuk matahari/luar ruangan.",
            benefit = "Menekan beban GPU berat saat eksplorasi siang hari.",
            risk = "2048 memangkas FPS di HP mid-range.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.Shadow.CSM.MaxCascades",
            category = CVarCategory.LIGHTING,
            engineTag = "UE4 / UE5",
            perfValue = "1",
            balancedValue = "2",
            qualityValue = "3",
            recommendedText = "1 (low-mid) atau 2 (seimbang).",
            explanation = "Jumlah lapisan bayangan dekat-menengah-jauh.",
            benefit = "1 cascade memangkas kerja bayangan hampir 50%.",
            risk = "Batas transisi bayangan lebih terlihat.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.Shadow.DistanceScale",
            category = CVarCategory.LIGHTING,
            engineTag = "UE4 / UE5",
            perfValue = "0.5",
            balancedValue = "0.72",
            qualityValue = "1.0",
            recommendedText = "0.55–0.72 (hemat 30% ruang termal!).",
            explanation = "Jarak kalkulasi bayangan dinamis.",
            benefit = "Mengurangi panas & stutter saat terbang/lari cepat.",
            risk = "Bayangan jauh muncul saat didekati.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.Fog",
            category = CVarCategory.LIGHTING,
            engineTag = "UE4 / UE5",
            perfValue = "0",
            balancedValue = "0",
            qualityValue = "1",
            recommendedText = "0 untuk visual lebih cerah/bersih & hemat GPU.",
            explanation = "Saklar utama efek kabut atmosferik.",
            benefit = "Mengurangi haze buram & menaikkan FPS.",
            risk = "Atmosfer berkabut jadi hilang.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.VolumetricFog",
            category = CVarCategory.LIGHTING,
            engineTag = "UE4 / UE5 • Berat!",
            perfValue = "0",
            balancedValue = "0",
            qualityValue = "1",
            recommendedText = "Wajib 0 di mobile (WuWa, NTE, Silver Palace).",
            explanation = "Kabut 3D interaktif yang bereaksi terhadap sinar cahaya.",
            benefit = "Menghemat fillrate GPU secara sangat signifikan di Huanglong/Silvernia.",
            risk = "Sinar menembus kabut (god rays) hilang.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.DistanceFieldShadowing",
            category = CVarCategory.LIGHTING,
            engineTag = "UE4 / UE5",
            perfValue = "0",
            balancedValue = "0",
            qualityValue = "1",
            recommendedText = "Wajib 0 di non-flagship.",
            explanation = "Bayangan jarak jauh berbasis Distance Field.",
            benefit = "Menghilangkan micro-stutter saat putar kamera cepat.",
            risk = "Hampir tidak mengganggu visual di layar HP.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.DistanceFieldAO",
            category = CVarCategory.LIGHTING,
            engineTag = "UE4 / UE5",
            perfValue = "0",
            balancedValue = "0",
            qualityValue = "1",
            recommendedText = "0 untuk boost GPU & suhu stabil.",
            explanation = "Ambient Occlusion berbasis Signed Distance Field.",
            benefit = "Memangkas pass shader berat di ruangan/lorong kota.",
            risk = "Sudut dinding tampak sedikit lebih terang.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.AmbientOcclusionLevels",
            category = CVarCategory.LIGHTING,
            engineTag = "UE4 / UE5",
            perfValue = "0",
            balancedValue = "0",
            qualityValue = "2",
            recommendedText = "0 untuk paling ringan; 1 jika mau kedalaman sudut halus.",
            explanation = "Level SSAO (bayangan halus di celah objek).",
            benefit = "0 langsung memberi ruang GPU tambahan.",
            risk = "Visual indoor tampak sedikit datar.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.LightFunctionQuality",
            category = CVarCategory.LIGHTING,
            engineTag = "UE4 / UE5",
            perfValue = "0",
            balancedValue = "1",
            qualityValue = "2",
            recommendedText = "0 untuk paling ringan.",
            explanation = "Kualitas pola proyeksi cahaya bergerak dari lampu.",
            benefit = "Hemat shader di kota malam/neon.",
            risk = "Pola lampu jadi lebih polos.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.ParticleLightQuality",
            category = CVarCategory.LIGHTING,
            engineTag = "UE4 / UE5",
            perfValue = "0",
            balancedValue = "0",
            qualityValue = "2",
            recommendedText = "0 supaya ledakan partikel tidak memancarkan ratusan lampu berat.",
            explanation = "Kualitas pencahayaan dinamis yang dipancarkan partikel efek skill.",
            benefit = "Menahan FPS drop saat banyak efek elemental aktif bersamaan.",
            risk = "Percikan skill tidak menerangi tanah sekitarnya.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.MobileHDR",
            category = CVarCategory.LIGHTING,
            engineTag = "UE4 Mobile",
            perfValue = "0",
            balancedValue = "1",
            qualityValue = "1",
            recommendedText = "0 khusus HP entry; 1 untuk warna & kontras normal.",
            explanation = "Pipeline HDR mobile; 0 pindah ke LDR jauh lebih ringan.",
            benefit = "Boost FPS besar di GPU lawas.",
            risk = "Warna & bloom tampak agak pucat.",
            riskLevel = CVarRisk.MEDIUM
        ),
        CVarEntry(
            name = "r.ReflectionQuality",
            category = CVarCategory.LIGHTING,
            engineTag = "UE4 / UE5",
            perfValue = "0",
            balancedValue = "1",
            qualityValue = "2",
            recommendedText = "0 untuk stabil; 1 jika mau kilau armor.",
            explanation = "Kualitas pantulan pada air, kaca & logam.",
            benefit = "Menghindari lag tajam di jalan basah Hethereau/Silvernia.",
            risk = "Pantulan jadi lebih sederhana.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.RefractionQuality",
            category = CVarCategory.LIGHTING,
            engineTag = "UE4 / UE5",
            perfValue = "0",
            balancedValue = "0",
            qualityValue = "2",
            recommendedText = "0 supaya distorsi kaca/udara tidak bikin drop.",
            explanation = "Efek pembiasan cahaya transparan.",
            benefit = "Ringan saat spam skill air/energi.",
            risk = "Distorsi kaca/panas tidak tampil.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.Lumen.DiffuseIndirect.Allow",
            category = CVarCategory.LIGHTING,
            engineTag = "UE5 • NTE & Silver Palace",
            perfValue = "0",
            balancedValue = "0",
            qualityValue = "1",
            recommendedText = "0 untuk HP < SD 8 Gen 3; 1 hanya flagship + kipas.",
            explanation = "Saklar pencahayaan global real-time Lumen khas UE5.",
            benefit = "Headroom GPU melonjak tajam di game UE5.",
            risk = "Pencahayaan fallback ke baked lighting.",
            riskLevel = CVarRisk.MEDIUM,
            games = setOf(CVarGameProfile.NTE, CVarGameProfile.SILVER_PALACE)
        ),
        CVarEntry(
            name = "r.Lumen.Reflections.Allow",
            category = CVarCategory.LIGHTING,
            engineTag = "UE5 • NTE & Silver Palace",
            perfValue = "0",
            balancedValue = "0",
            qualityValue = "1",
            recommendedText = "Wajib 0 di mobile biar tidak throttling.",
            explanation = "Pantulan software ray-tracing Lumen di UE5.",
            benefit = "Menekan panas & stutter parah di kota neon.",
            risk = "Pantulan memakai cubemap standar.",
            riskLevel = CVarRisk.MEDIUM,
            games = setOf(CVarGameProfile.NTE, CVarGameProfile.SILVER_PALACE)
        ),
        CVarEntry(
            name = "r.Nanite.MaxPixelsPerEdge",
            category = CVarCategory.LIGHTING,
            engineTag = "UE5 • NTE & Silver Palace",
            perfValue = "2",
            balancedValue = "1.5",
            qualityValue = "1",
            recommendedText = "1.5–2 saat berat; 1 untuk detail standar.",
            explanation = "Kepadatan segitiga geometri virtualized Nanite.",
            benefit = "Mengurangi beban rasterisasi gedung detail tinggi.",
            risk = "Nilai > 3 membuat siluet ukiran jauh menyederhana.",
            riskLevel = CVarRisk.MEDIUM,
            games = setOf(CVarGameProfile.NTE, CVarGameProfile.SILVER_PALACE)
        ),

        // === TEKSTUR & STREAMING ===
        CVarEntry(
            name = "r.MaxAnisotropy",
            category = CVarCategory.TEXTURE,
            engineTag = "UE3 / UE4 / UE5",
            perfValue = "2",
            balancedValue = "4",
            qualityValue = "8",
            recommendedText = "4x paling pas (tajam & hampir gratis biaya GPU).",
            explanation = "Penyaringan tekstur pada sudut miring (jalan/lantai).",
            benefit = "Jauh lebih tajam dari 1x dengan overhead minimal.",
            risk = "16x boros bandwidth di GPU entry.",
            riskLevel = CVarRisk.LOW,
            games = setOf(CVarGameProfile.WUWA, CVarGameProfile.NTE, CVarGameProfile.SILVER_PALACE, CVarGameProfile.UE3_GAMES, CVarGameProfile.UE_GENERAL)
        ),
        CVarEntry(
            name = "r.TextureStreaming",
            category = CVarCategory.TEXTURE,
            engineTag = "UE4 / UE5 • Wajib=1",
            perfValue = "1",
            balancedValue = "1",
            qualityValue = "1",
            recommendedText = "Wajib 1! Jangan pernah dimatikan di mobile.",
            explanation = "Memuat/membongkar tekstur bertahap sesuai jarak kamera.",
            benefit = "Mencegah Out-Of-Memory Force Close.",
            risk = "0 hampir pasti crash di HP RAM ≤ 8 GB.",
            riskLevel = CVarRisk.HIGH
        ),
        CVarEntry(
            name = "r.Streaming.PoolSize",
            category = CVarCategory.TEXTURE,
            engineTag = "UE4 / UE5 • Cek RAM",
            perfValue = "768",
            balancedValue = "1024",
            qualityValue = "1536",
            recommendedText = "RAM 4–6GB→512–768 | RAM 8GB→1024 | RAM 12GB+→1536.",
            explanation = "Alokasi pool memori tekstur (MB).",
            benefit = "Mencegah tekstur buram setelah teleportasi tanpa crash VRAM.",
            risk = "Terlalu besar memicu OOM / Force Close.",
            riskLevel = CVarRisk.MEDIUM
        ),
        CVarEntry(
            name = "r.Streaming.LimitPoolSizeToVRAM",
            category = CVarCategory.TEXTURE,
            engineTag = "UE4 / UE5",
            perfValue = "1",
            balancedValue = "1",
            qualityValue = "1",
            recommendedText = "1 agar selalu aman sesuai budget RAM/VRAM.",
            explanation = "Membatasi pool tekstur otomatis ke kapasitas perangkat.",
            benefit = "Menjaga stabilitas sesi farming panjang.",
            risk = "Hampir tanpa risiko.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.MipMapLODBias",
            category = CVarCategory.TEXTURE,
            engineTag = "UE4 / UE5",
            perfValue = "1",
            balancedValue = "0",
            qualityValue = "0",
            recommendedText = "0 tajam normal; 1 bila RAM sangat mepet.",
            explanation = "Offset resolusi mipmap tekstur.",
            benefit = "+1 langsung hemat bandwidth VRAM.",
            risk = "Nilai negatif memicu shimmering.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "s.AsyncLoadingThreadTimeLimit",
            category = CVarCategory.TEXTURE,
            engineTag = "UE5 • NTE & Silver Palace",
            perfValue = "5.0",
            balancedValue = "3.0",
            qualityValue = "2.0",
            recommendedText = "3.0–5.0 ms untuk mengurangi stutter saat traversal cepat.",
            explanation = "Batas waktu per frame pemuatan aset asinkron.",
            benefit = "Mempercepat streaming bangunan/jalanan kota.",
            risk = "Nilai > 10 dapat memicu hitch sesaat.",
            riskLevel = CVarRisk.MEDIUM,
            games = setOf(CVarGameProfile.NTE, CVarGameProfile.SILVER_PALACE, CVarGameProfile.WUWA)
        ),
        CVarEntry(
            name = "s.PriorityAsyncLoadingExtraTime",
            category = CVarCategory.TEXTURE,
            engineTag = "UE5 • NTE",
            perfValue = "15.0",
            balancedValue = "10.0",
            qualityValue = "5.0",
            recommendedText = "10.0–15.0 agar aset prioritas tidak telat muncul.",
            explanation = "Waktu ekstra loading aset penting saat pindah zona.",
            benefit = "Mencegah jalan/karakter kosong sesaat saat ngebut.",
            risk = "Tambahan beban CPU sebentar saat loading zona.",
            riskLevel = CVarRisk.LOW,
            games = setOf(CVarGameProfile.NTE, CVarGameProfile.SILVER_PALACE)
        ),

        // === EFEK & POST-PROCESS ===
        CVarEntry(
            name = "r.MotionBlurQuality",
            category = CVarCategory.EFFECTS,
            engineTag = "UE4 / UE5 • Favorit",
            perfValue = "0",
            balancedValue = "0",
            qualityValue = "2",
            recommendedText = "0 (Off) — visual tajam saat dodge/kamera cepat.",
            explanation = "Efek blur gerakan kamera.",
            benefit = "Hemat GPU + bebas pusing.",
            risk = "Tidak ada.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.DefaultFeature.MotionBlur",
            category = CVarCategory.EFFECTS,
            engineTag = "UE4 / UE5",
            perfValue = "0",
            balancedValue = "0",
            qualityValue = "1",
            recommendedText = "0 untuk mematikan penuh motion blur.",
            explanation = "Saklar default Motion Blur di RendererSettings.",
            benefit = "Tajam untuk kombo & balapan NTE.",
            risk = "Tidak ada.",
            riskLevel = CVarRisk.LOW,
            section = "[/Script/Engine.RendererSettings]"
        ),
        CVarEntry(
            name = "r.DepthOfFieldQuality",
            category = CVarCategory.EFFECTS,
            engineTag = "UE4 / UE5",
            perfValue = "0",
            balancedValue = "0",
            qualityValue = "2",
            recommendedText = "0 untuk gameplay paling jernih & ringan.",
            explanation = "Efek bokeh/blur latar belakang.",
            benefit = "Hemat shader GPU & musuh kejauhan lebih jelas.",
            risk = "Cutscene kehilangan blur sinematik.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.BloomQuality",
            category = CVarCategory.EFFECTS,
            engineTag = "UE4 / UE5",
            perfValue = "0",
            balancedValue = "1",
            qualityValue = "3",
            recommendedText = "0–1 agar skill tidak terlalu silau & hemat GPU.",
            explanation = "Pendaran cahaya lampu neon/skill.",
            benefit = "Ringankan post-process & pandangan lebih jernih.",
            risk = "Cahaya neon sedikit kurang dramatis.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.LensFlareQuality",
            category = CVarCategory.EFFECTS,
            engineTag = "UE4 / UE5",
            perfValue = "0",
            balancedValue = "0",
            qualityValue = "2",
            recommendedText = "0 agar tidak silau & lebih ringan.",
            explanation = "Kilau lensa kamera dari cahaya terang.",
            benefit = "Mengurangi pass post-process.",
            risk = "Tidak ada.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.LightShaftQuality",
            category = CVarCategory.EFFECTS,
            engineTag = "UE4 / UE5 • WuWa",
            perfValue = "0",
            balancedValue = "0",
            qualityValue = "1",
            recommendedText = "0 untuk pangkas god rays berat di outdoor.",
            explanation = "Efek berkas sinar matahari menembus celah pohon/bangunan.",
            benefit = "Menghemat GPU saat kamera menghadap matahari.",
            risk = "Efek dramatis sinar matahari hilang.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.SceneColorFringeQuality",
            category = CVarCategory.EFFECTS,
            engineTag = "UE4 / UE5",
            perfValue = "0",
            balancedValue = "0",
            qualityValue = "1",
            recommendedText = "0 agar tepi objek bebas chromatic aberration ungu/hijau.",
            explanation = "Efek distorsi warna pinggir layar ala lensa murah.",
            benefit = "Gambar lebih tajam bersih & hemat sedikit GPU.",
            risk = "Tidak ada.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.SSR.Quality",
            category = CVarCategory.EFFECTS,
            engineTag = "UE4 / UE5 • Berat!",
            perfValue = "0",
            balancedValue = "0",
            qualityValue = "2",
            recommendedText = "0 agar tidak stutter saat menghadap air/lantai licin.",
            explanation = "Screen-Space Reflections real-time.",
            benefit = "Hemat beban GPU signifikan di area hujan/air.",
            risk = "Pantulan air memakai fallback cubemap.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.TonemapperFilm",
            category = CVarCategory.EFFECTS,
            engineTag = "UE4 / UE5",
            perfValue = "0",
            balancedValue = "1",
            qualityValue = "1",
            recommendedText = "0 untuk warna lebih natural & sedikit lebih ringan; 1 untuk kontras filmik ACES.",
            explanation = "Menggunakan Kurva Filmic ACES pada tonemapper.",
            benefit = "0 menaikkan keterbacaan area gelap tanpa filter tambahan.",
            risk = "Perubahan karakter kontras warna.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.Tonemapper.GrainQuantization",
            category = CVarCategory.EFFECTS,
            engineTag = "UE4 / UE5",
            perfValue = "0",
            balancedValue = "0",
            qualityValue = "0",
            recommendedText = "0 supaya gambar halus tanpa noise tambahan.",
            explanation = "Menambah kuantisasi grain pasca-tonemap.",
            benefit = "Visual bersih & sedikit menghemat pass.",
            risk = "Dapat sedikit memperlihatkan color banding di langit malam.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.Tonemapper.Sharpen",
            category = CVarCategory.EFFECTS,
            engineTag = "UE4 / UE5 • Combo Scale",
            perfValue = "0.5",
            balancedValue = "0.35",
            qualityValue = "0.2",
            recommendedText = "0.4–0.5 kalau pakai ScreenPercentage 65–80%.",
            explanation = "Penajaman gambar akhir pasca-tonemap.",
            benefit = "Membuat resolusi turun tetap terlihat tajam di layar HP.",
            risk = "Di atas 1.0 menimbulkan halo putih kasar.",
            riskLevel = CVarRisk.LOW
        ),
        CVarEntry(
            name = "r.FilmGrain",
            category = CVarCategory.EFFECTS,
            engineTag = "UE5 • NTE & Silver Palace",
            perfValue = "0",
            balancedValue = "0",
            qualityValue = "0",
            recommendedText = "0 agar layar bersih tanpa bintik.",
            explanation = "Menambahkan bintik film analog.",
            benefit = "Tampilan tajam & jernih.",
            risk = "Tidak ada.",
            riskLevel = CVarRisk.LOW,
            games = setOf(CVarGameProfile.NTE, CVarGameProfile.SILVER_PALACE, CVarGameProfile.UE_GENERAL)
        ),

        // === MEMORI & GC ===
        CVarEntry(
            name = "r.ShaderPipelineCache.Enabled",
            category = CVarCategory.MEMORY,
            engineTag = "UE4 / UE5 • Wajib=1",
            perfValue = "1",
            balancedValue = "1",
            qualityValue = "1",
            recommendedText = "Wajib 1 untuk cegah shader stutter!",
            explanation = "Menyimpan cache PSO shader supaya tidak dikompilasi ulang tiap skill muncul.",
            benefit = "Mengurangi freeze tajam di awal pertarungan.",
            risk = "0 bikin patah-patah parah.",
            riskLevel = CVarRisk.HIGH
        ),
        CVarEntry(
            name = "gc.CreateGCClusters",
            category = CVarCategory.MEMORY,
            engineTag = "UE4 / UE5 • GC Aman",
            perfValue = "False",
            balancedValue = "False",
            qualityValue = "True",
            recommendedText = "False pada preset anti force-close mobile.",
            explanation = "Mengelompokkan objek GC untuk pembersihan massal.",
            benefit = "False membantu menurunkan lonjakan stutter GC & risiko crash di beberapa build WuWa.",
            risk = "Sedikit lebih sering membersihkan objek kecil.",
            riskLevel = CVarRisk.MEDIUM,
            section = "[/Script/Engine.GarbageCollectionSettings]",
            games = setOf(CVarGameProfile.WUWA, CVarGameProfile.UE_GENERAL)
        ),
        CVarEntry(
            name = "gc.IncrementalBeginDestroyEnabled",
            category = CVarCategory.MEMORY,
            engineTag = "UE4 / UE5 • GC Aman",
            perfValue = "True",
            balancedValue = "True",
            qualityValue = "True",
            recommendedText = "True untuk menghancurkan objek bekas secara bertahap.",
            explanation = "Membagi proses pembersihan memori ke beberapa frame.",
            benefit = "Menghaluskan micro-stutter saat pindah area/farming lama.",
            risk = "Hampir tidak ada.",
            riskLevel = CVarRisk.LOW,
            section = "[/Script/Engine.GarbageCollectionSettings]"
        ),
        CVarEntry(
            name = "gc.TimeBetweenPurgingPendingKillObjects",
            category = CVarCategory.MEMORY,
            engineTag = "UE4 / UE5 • Anti-OOM",
            perfValue = "35",
            balancedValue = "45",
            qualityValue = "60",
            recommendedText = "HP RAM ≤ 6GB→35s | 8GB→40–45s | 12GB+→60s.",
            explanation = "Interval Garbage Collection membersihkan objek mati di RAM (detik).",
            benefit = "Mencegah penumpukan RAM yang memicu force-close.",
            risk = "Terlalu lama (> 120s) sangat rawan crash OOM.",
            riskLevel = CVarRisk.HIGH,
            section = "[/Script/Engine.GarbageCollectionSettings]"
        ),

        // === UNREAL ENGINE 3 KLASIK ===
        CVarEntry(
            name = "DynamicShadows",
            category = CVarCategory.UE3_CLASSIC,
            engineTag = "UE3 • SystemSettings",
            perfValue = "False",
            balancedValue = "False",
            qualityValue = "True",
            recommendedText = "False untuk boost FPS drastis di game UE3.",
            explanation = "Saklar utama bayangan dinamis di Unreal Engine 3.",
            benefit = "Meringankan GPU secara drastis pada game UE3 klasik.",
            risk = "Karakter & bangunan tanpa bayangan dinamis.",
            riskLevel = CVarRisk.LOW,
            games = setOf(CVarGameProfile.UE3_GAMES)
        ),
        CVarEntry(
            name = "LightEnvironmentShadows",
            category = CVarCategory.UE3_CLASSIC,
            engineTag = "UE3 • SystemSettings",
            perfValue = "False",
            balancedValue = "True",
            qualityValue = "True",
            recommendedText = "False untuk kentang; True untuk sedikit kedalaman karakter.",
            explanation = "Bayangan lingkungan khusus untuk objek dinamis/karakter di UE3.",
            benefit = "Menghemat GPU di adegan banyak karakter.",
            risk = "Karakter terlihat sedikit melayang tanpa bayangan kontak.",
            riskLevel = CVarRisk.LOW,
            games = setOf(CVarGameProfile.UE3_GAMES)
        ),
        CVarEntry(
            name = "DynamicLights",
            category = CVarCategory.UE3_CLASSIC,
            engineTag = "UE3 • SystemSettings",
            perfValue = "False",
            balancedValue = "True",
            qualityValue = "True",
            recommendedText = "True untuk atmosfer normal; False hanya jika benar-benar patah.",
            explanation = "Lampu dinamis real-time di UE3.",
            benefit = "Mematikan memangkas beban shader per-objek.",
            risk = "Beberapa area gelap/efek lampu bisa tampak datar.",
            riskLevel = CVarRisk.MEDIUM,
            games = setOf(CVarGameProfile.UE3_GAMES)
        ),
        CVarEntry(
            name = "Bloom",
            category = CVarCategory.UE3_CLASSIC,
            engineTag = "UE3 • SystemSettings",
            perfValue = "False",
            balancedValue = "False",
            qualityValue = "True",
            recommendedText = "False untuk gambar bersih & lebih ringan.",
            explanation = "Efek pendaran cahaya klasik UE3.",
            benefit = "Hemat fillrate & bebas silau.",
            risk = "Tidak ada.",
            riskLevel = CVarRisk.LOW,
            games = setOf(CVarGameProfile.UE3_GAMES)
        ),
        CVarEntry(
            name = "MotionBlur",
            category = CVarCategory.UE3_CLASSIC,
            engineTag = "UE3 • SystemSettings",
            perfValue = "False",
            balancedValue = "False",
            qualityValue = "False",
            recommendedText = "False (selalu lebih tajam untuk game aksi).",
            explanation = "Motion blur klasik Unreal Engine 3.",
            benefit = "Hemat GPU + respons visual jauh lebih jelas.",
            risk = "Tidak ada.",
            riskLevel = CVarRisk.LOW,
            games = setOf(CVarGameProfile.UE3_GAMES)
        ),
        CVarEntry(
            name = "DepthOfField",
            category = CVarCategory.UE3_CLASSIC,
            engineTag = "UE3 • SystemSettings",
            perfValue = "False",
            balancedValue = "False",
            qualityValue = "True",
            recommendedText = "False untuk FPS stabil & jarak pandang jernih.",
            explanation = "Efek buram kamera jauh/dekat UE3.",
            benefit = "Menghemat shader post-process.",
            risk = "Cutscene kehilangan blur sinematik.",
            riskLevel = CVarRisk.LOW,
            games = setOf(CVarGameProfile.UE3_GAMES)
        ),
        CVarEntry(
            name = "AmbientOcclusion",
            category = CVarCategory.UE3_CLASSIC,
            engineTag = "UE3 • SystemSettings",
            perfValue = "False",
            balancedValue = "False",
            qualityValue = "True",
            recommendedText = "False untuk performa maksimal.",
            explanation = "Bayangan sudut/celah berbasis screen-space di UE3.",
            benefit = "Menaikkan FPS signifikan pada GPU mobile/lawas.",
            risk = "Sudut dinding tampak sedikit lebih terang.",
            riskLevel = CVarRisk.LOW,
            games = setOf(CVarGameProfile.UE3_GAMES)
        ),
        CVarEntry(
            name = "UseVsync",
            category = CVarCategory.UE3_CLASSIC,
            engineTag = "UE3 • SystemSettings",
            perfValue = "False",
            balancedValue = "False",
            qualityValue = "True",
            recommendedText = "False untuk latency terendah; True bila terjadi screen tearing.",
            explanation = "Vertical sync di UE3.",
            benefit = "Respons kontrol lebih instan saat dimatikan.",
            risk = "Potensi tearing di panel tertentu.",
            riskLevel = CVarRisk.LOW,
            games = setOf(CVarGameProfile.UE3_GAMES)
        ),
        CVarEntry(
            name = "MaxAnisotropy",
            category = CVarCategory.UE3_CLASSIC,
            engineTag = "UE3 • SystemSettings",
            perfValue = "2",
            balancedValue = "4",
            qualityValue = "16",
            recommendedText = "4 untuk tajam + hemat bandwidth.",
            explanation = "Penyaringan tekstur miring di UE3.",
            benefit = "Permukaan jalan/lantai tajam dengan biaya kecil.",
            risk = "16 boros memori di GPU kecil.",
            riskLevel = CVarRisk.LOW,
            games = setOf(CVarGameProfile.UE3_GAMES)
        ),
        CVarEntry(
            name = "Distortion",
            category = CVarCategory.UE3_CLASSIC,
            engineTag = "UE3 • SystemSettings",
            perfValue = "False",
            balancedValue = "False",
            qualityValue = "True",
            recommendedText = "False untuk hilangkan stutter saat ledakan/gelombang panas.",
            explanation = "Efek refraksi/gelombang distorsi UE3.",
            benefit = "Menekan drop FPS saat efek transparan ramai.",
            risk = "Efek gelombang udara hilang.",
            riskLevel = CVarRisk.LOW,
            games = setOf(CVarGameProfile.UE3_GAMES)
        ),
        CVarEntry(
            name = "FloatingPointRenderTargets",
            category = CVarCategory.UE3_CLASSIC,
            engineTag = "UE3 • Hati-hati",
            perfValue = "False",
            balancedValue = "True",
            qualityValue = "True",
            recommendedText = "Biasanya biarkan True (False hanya bila game tetap merender warna normal).",
            explanation = "Menggunakan render target FP16 untuk HDR/lighting UE3.",
            benefit = "False menghemat bandwidth memori cukup besar.",
            risk = "Di beberapa game UE3, False bisa merusak lighting/material.",
            riskLevel = CVarRisk.HIGH,
            games = setOf(CVarGameProfile.UE3_GAMES)
        ),
        CVarEntry(
            name = "DirectionalLightmaps",
            category = CVarCategory.UE3_CLASSIC,
            engineTag = "UE3 • SystemSettings",
            perfValue = "False",
            balancedValue = "True",
            qualityValue = "True",
            recommendedText = "True untuk tampilan normal; False untuk low-end ekstrem.",
            explanation = "Lightmap berarah untuk detail bump/normal map statis.",
            benefit = "False meringankan tekstur statis & shader.",
            risk = "Permukaan batu/dinding tampak lebih datar.",
            riskLevel = CVarRisk.MEDIUM,
            games = setOf(CVarGameProfile.UE3_GAMES)
        ),
        CVarEntry(
            name = "ShadowFilterQualityBias",
            category = CVarCategory.UE3_CLASSIC,
            engineTag = "UE3 • SystemSettings",
            perfValue = "-1",
            balancedValue = "0",
            qualityValue = "1",
            recommendedText = "-1 atau 0 untuk menghemat GPU.",
            explanation = "Bias kelembutan filter tepi bayangan UE3.",
            benefit = "Nilai -1 memangkas biaya blur bayangan.",
            risk = "Tepi bayangan tampak sedikit lebih kasar.",
            riskLevel = CVarRisk.LOW,
            games = setOf(CVarGameProfile.UE3_GAMES)
        ),
        CVarEntry(
            name = "SpeedTreeLeaves",
            category = CVarCategory.UE3_CLASSIC,
            engineTag = "UE3 • SystemSettings",
            perfValue = "False",
            balancedValue = "True",
            qualityValue = "True",
            recommendedText = "True untuk visual normal; False jika area hutan lag berat.",
            explanation = "Merender daun pohon SpeedTree di UE3.",
            benefit = "Mematikan memangkas overdraw di map hutan.",
            risk = "Pohon tampak gundul.",
            riskLevel = CVarRisk.MEDIUM,
            games = setOf(CVarGameProfile.UE3_GAMES)
        )
    )

    fun forGame(game: CVarGameProfile): List<CVarEntry> =
        if (game == CVarGameProfile.ALL) entries else entries.filter { game in it.games }

    /**
     * Menghasilkan snippet INI lengkap yang dikelompokkan berdasarkan section resmi Unreal Engine.
     */
    fun buildEngineIniSnippet(game: CVarGameProfile, tier: CVarTier): String {
        val list = forGame(game)
        val grouped = list.groupBy { it.section }
        return buildString {
            appendLine("; Ariel Gaming Mode — Referensi Engine.ini")
            appendLine("; Game: ${game.fullName} (${game.engineVersion})")
            appendLine("; Preset: ${tier.label}")
            appendLine("; Path: ${game.configPathHint}")
            grouped.forEach { (section, sectionEntries) ->
                appendLine()
                appendLine(section)
                sectionEntries.forEach { entry ->
                    val value = when (tier) {
                        CVarTier.PERF -> entry.perfValue
                        CVarTier.BALANCED -> entry.balancedValue
                        CVarTier.QUALITY -> entry.qualityValue
                    }
                    if (value.isNotEmpty()) {
                        appendLine("${entry.name}=$value")
                    }
                }
            }
        }
    }
}
