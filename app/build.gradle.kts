import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Versão: vem da tag do Git no CI (-PversaoNome=1.2.3); localmente usa a padrão.
// versionCode = maior * 10000 + menor * 100 + correção, sempre crescente para o Obtainium.
val versaoNome = (findProperty("versaoNome") as String?)?.removePrefix("v") ?: "0.1.0"
val versaoCodigo = versaoNome.split(".").map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
    .let { (it.getOrElse(0) { 0 } * 10000) + (it.getOrElse(1) { 0 } * 100) + it.getOrElse(2) { 0 } }

// Assinatura da release: keystore.properties local ou variáveis de ambiente no CI.
val assinatura = Properties().apply {
    rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
fun segredo(chave: String, ambiente: String): String? = assinatura.getProperty(chave) ?: System.getenv(ambiente)

android {
    namespace = "io.github.andrexagris.assistentetabuleiro"
    compileSdk {
        // 37.2: o Compose 1.13 pede a API 37.1 ou mais nova para compilar (não muda o targetSdk).
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "io.github.andrexagris.assistentetabuleiro"
        minSdk = 33 // Android 13, o último do Galaxy S20 FE
        targetSdk = 37
        versionCode = versaoCodigo
        versionName = versaoNome
    }

    signingConfigs {
        create("release") {
            val arquivo = segredo("storeFile", "AT_KEYSTORE_ARQUIVO")
            if (arquivo != null) {
                storeFile = rootProject.file(arquivo)
                storePassword = segredo("storePassword", "AT_KEYSTORE_SENHA")
                keyAlias = segredo("keyAlias", "AT_CHAVE_ALIAS")
                keyPassword = segredo("keyPassword", "AT_CHAVE_SENHA")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            // R8 encolhe o APK; as classes de estado são @Serializable e o plugin gera as regras de que precisam.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release").takeIf { it.storeFile != null }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
        // Testes de tela (Robolectric): precisam dos recursos e dos assets do app.
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.maxHeapSize = "1536m"
            // ./gradlew testDebugUnitTest --tests '*FotosTest*' -Pfotos=/pasta grava uma imagem de cada tela.
            val fotos = (project.findProperty("fotos") as String?).orEmpty()
            it.inputs.property("fotos", fotos)
            it.systemProperty("fotos", fotos)
            it.systemProperty("robolectric.graphicsMode", "NATIVE")
            it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
            if (fotos.isNotEmpty()) it.systemProperty("roborazzi.test.record", "true")
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging { resources.excludes += listOf("META-INF/*.md", "META-INF/LICENSE*", "META-INF/NOTICE*") }
}

kotlin { jvmToolchain(17) }

dependencies {
    implementation(project(":opendesign"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(platform(libs.androidx.compose.bom))
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
