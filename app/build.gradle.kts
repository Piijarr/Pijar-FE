import groovy.json.JsonSlurper

plugins {
    id("com.android.application")
    id("com.google.gms.google-services")
}

val signingFolder = file(System.getProperty("user.home") + "/.pijar")
val canSign = signingFolder.resolve("release.p12").isFile && signingFolder.resolve("release.password").isFile
val google = file("google-services.json")
check(google.isFile) { "Unduh google-services.json untuk com.pijar.cinema dari Firebase Pijar." }
val config = JsonSlurper().parse(google) as Map<*, *>
check((config["project_info"] as Map<*, *>)["project_id"] == "pijar-cinema-231") { "Proyek Firebase tidak cocok." }

android {
    namespace = "com.pijar.cinema"
    compileSdk { version = release(37) }
    defaultConfig {
        applicationId = "com.pijar.cinema"
        minSdk = 30
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"
        buildConfigField("String", "API", "\"https://pijar-be.yanzz.dev\"")
    }
    buildFeatures { buildConfig = true }
    if (canSign) {
        signingConfigs.create("pijar") {
            storeFile = signingFolder.resolve("release.p12")
            storePassword = signingFolder.resolve("release.password").readText().trim()
            keyAlias = "pijar"
            keyPassword = storePassword
        }
    }
    buildTypes {
        release { if (canSign) signingConfig = signingConfigs.getByName("pijar") }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(platform("com.google.firebase:firebase-bom:35.3.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("androidx.credentials:credentials:1.5.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.5.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    implementation("com.google.android.gms:play-services-location:21.3.0")
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("io.socket:socket.io-client:2.1.2") { exclude(group = "org.json", module = "json") }
    implementation("androidx.appcompat:appcompat:1.8.0")
    implementation("androidx.activity:activity:1.13.0")
    implementation("androidx.core:core:1.18.0")
    testImplementation("junit:junit:4.13.2")
}
