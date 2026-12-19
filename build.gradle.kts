// LottieFlexPoster for Android — reads the poster a LottieFlex file carries (Lottie JSON or dotLottie).
// LottieFlex — https://lottieflex.com/ · MIT License
//
// Published to Maven Central as com.lottieflex:poster (https://lottieflex.com/). The Central Portal token
// comes from ~/.gradle/gradle.properties (mavenCentralUsername, mavenCentralPassword), never from this repository. Files are
// signed by the local gpg (signing.gnupg.keyName in the same file), which asks for the key's passphrase itself.
import com.vanniktech.maven.publish.AndroidSingleVariantLibrary
import com.vanniktech.maven.publish.SonatypeHost

plugins {
    id("com.android.library") version "8.5.2"
    id("org.jetbrains.kotlin.android") version "2.0.20"
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.20"
    id("com.vanniktech.maven.publish") version "0.30.0"
    signing
}

android {
    namespace = "com.lottieflex.poster"
    compileSdk = 34
    defaultConfig { minSdk = 21 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    testOptions { unitTests.isReturnDefaultValues = true }
    buildFeatures { compose = true }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.ui:ui")
    implementation("com.airbnb.android:lottie-compose:6.5.2")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}

mavenPublishing {
    coordinates("com.lottieflex", "poster", "0.1.0")
    configure(AndroidSingleVariantLibrary(variant = "release", sourcesJar = true, publishJavadocJar = true))
    publishToMavenCentral(SonatypeHost.CENTRAL_PORTAL)
    signAllPublications()
    pom {
        name.set("LottieFlexPoster")
        description.set(
            "Shows the poster a LottieFlex file carries — a still image inside the Lottie JSON or dotLottie file — " +
                "while lottie-compose loads the animation, and keeps it if loading fails.",
        )
        url.set("https://lottieflex.com/")
        inceptionYear.set("2026")
        licenses {
            license {
                name.set("MIT License")
                url.set("https://opensource.org/licenses/MIT")
                distribution.set("repo")
            }
        }
        developers {
            developer {
                id.set("lottieflex")
                name.set("LottieFlex")
                url.set("https://lottieflex.com/")
            }
        }
        scm {
            url.set("https://github.com/lottieflex/poster-android")
            connection.set("scm:git:https://github.com/lottieflex/poster-android.git")
            developerConnection.set("scm:git:ssh://git@github.com/lottieflex/poster-android.git")
        }
    }
}

signing {
    useGpgCmd()
}
