// Scrivania R1: quattro app Android per il Rabbit R1, stessa base (WebView con le pagine dentro l'APK).
// Compila tutto con:  gradlew assembleRelease   → app/build/outputs/apk/<app>/release/
plugins { id("com.android.application") }

android {
    namespace = "it.davidemorabito.r1"
    compileSdk = 35

    defaultConfig {
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }

    // firma: usa la chiave di debug, cosi' gli APK si installano subito sull'R1 senza configurare nulla
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    flavorDimensions += "app"
    productFlavors {
        create("lordo")    { dimension = "app"; applicationId = "it.davidemorabito.r1.lordo";    manifestPlaceholders["etichetta"] = "Lordo";    buildConfigField("String", "PAGINA", "\"lordo/index.html\"") }
        create("timer")    { dimension = "app"; applicationId = "it.davidemorabito.r1.ore";      manifestPlaceholders["etichetta"] = "Ore";      buildConfigField("String", "PAGINA", "\"timer/index.html\"") }
        create("idratati") { dimension = "app"; applicationId = "it.davidemorabito.r1.idratati"; manifestPlaceholders["etichetta"] = "Idratati"; buildConfigField("String", "PAGINA", "\"idratati/index.html\"") }
        create("scanner")  { dimension = "app"; applicationId = "it.davidemorabito.r1.scanner";  manifestPlaceholders["etichetta"] = "Scanner";  buildConfigField("String", "PAGINA", "\"scanner/index.html\"") }
    }

    buildFeatures { buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    // le pagine sono in src/main/assets (copia di ../site)
    androidResources { ignoreAssetsPattern = "!netlify.toml:!sw.js:!*.webmanifest" }
}

dependencies {
    implementation("androidx.webkit:webkit:1.12.1")
}
