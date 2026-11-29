plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.meuapp.player"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.meuapp.player"
        minSdk = 28
        targetSdk = 34
        // O GitHub Actions injeta estes dois valores a cada publicação (veja build.yml).
        versionCode = (System.getenv("VERSION_CODE") ?: "1").toInt()
        versionName = System.getenv("APP_VERSION") ?: "1.0.0"
        buildConfigField("String", "GH_OWNER", "\"mundoarkade1-arch\"")
        buildConfigField("String", "GH_REPO", "\"Toxic-player\"")
        // IA (Gemini grátis). A chave vem do secret GEMINI_API_KEY do GitHub na hora de gerar o APK; nunca fica no código.
        // Só letras, números, "_", "-" e "." passam (chaves novas do Google começam com AQ.) (protege o build de aspas ou quebras de linha coladas sem querer).
        val aiKey = (System.getenv("GEMINI_API_KEY") ?: "").filter { it.isLetterOrDigit() || it == '_' || it == '-' || it == '.' }
        val aiModel = (System.getenv("GEMINI_MODEL") ?: "").filter { it.isLetterOrDigit() || it == '.' || it == '-' }
            .ifBlank { "gemini-3.5-flash-lite" }
        buildConfigField("String", "GEMINI_API_KEY", "\"$aiKey\"")
        buildConfigField("String", "GEMINI_MODEL", "\"$aiModel\"")
    }

    // Assinatura: lê as senhas de variáveis de ambiente (secrets do GitHub). Nada fixo no código.
    signingConfigs {
        create("release") {
            val pass = System.getenv("KEYSTORE_PASSWORD")
            if (pass != null) {
                storeFile = file(System.getenv("KEYSTORE_PATH") ?: "release.jks")
                storePassword = pass
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            // Build de teste NUNCA se confunde com a versão oficial: outro pacote e outro nome de versão.
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (System.getenv("KEYSTORE_PASSWORD") != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }
    lint {
        disable += "UnsafeOptInUsageError"
        checkReleaseBuilds = true
        abortOnError = false
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.3")
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.media3:media3-exoplayer:1.3.1")
    implementation("androidx.media3:media3-session:1.3.1")
    // Toxic Cloud: cache de streaming (SimpleCache) e fonte de dados HTTP com autenticação.
    implementation("androidx.media3:media3-datasource:1.3.1")
    implementation("androidx.media3:media3-database:1.3.1")
    // Toxic Cloud: autorização OAuth 2.0 do Google (Identity AuthorizationClient). Sem Client Secret no app.
    implementation("com.google.android.gms:play-services-auth:21.2.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
