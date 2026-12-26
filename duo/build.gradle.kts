plugins { id("com.android.application") version "8.5.0" }
android {
    namespace = "dev.retrocitizen.duo"
    compileSdk = 34
    defaultConfig {
        applicationId = namespace
        minSdk = 33
        targetSdk = 34
        versionCode = 9
        versionName = "1.5.0"
    }
    sourceSets["main"].apply {
        manifest.srcFile("app/src/main/AndroidManifest.xml")
        java.srcDirs("app/src/main/java")
        res.srcDirs("app/src/main/res")
    }
}
