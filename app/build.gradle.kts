plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.ksp)
}

android {
  namespace = "cat.ruteta.watch"
  compileSdk = 37
  defaultConfig {
    applicationId = "cat.ruteta.phone"
    minSdk = 30
    targetSdk = 37
    versionCode = 1
    versionName = "1.0"
  }

  buildTypes {
    release {
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
    aidl = false
    buildConfig = false
    shaders = false
  }

  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }
}

kotlin {
  jvmToolchain(17)
}

ksp {
  arg("room.schemaLocation", file("schemas").path)
}

dependencies {
  debugImplementation("com.google.android.gms:play-services-wearable:20.0.1")
  implementation(libs.androidx.room.runtime)
  ksp(libs.androidx.room.compiler)

  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.material3)

  implementation("androidx.wear.compose:compose-material3:1.7.1")
  implementation("androidx.wear.compose:compose-foundation:1.7.1")
  implementation("androidx.wear.compose:compose-navigation3:1.7.1")
  implementation("androidx.compose.material:material-icons-extended:1.7.8")
  debugImplementation(libs.androidx.compose.ui.tooling)
  debugImplementation("androidx.wear.compose:compose-ui-tooling:1.7.1")

  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.navigation3.ui)
  implementation(libs.androidx.navigation3.runtime)

  implementation("androidx.health:health-services-client:1.1.0")
  implementation("org.jetbrains.kotlinx:kotlinx-coroutines-guava:1.10.2")

  testImplementation(libs.junit)
}
