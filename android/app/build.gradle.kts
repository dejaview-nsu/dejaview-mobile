import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "ru.dejaview.app"
    compileSdk =
        libs.versions.compile.sdk
            .get()
            .toInt()

    val local = Properties()
    val settingsFile = rootProject.file("local.properties")
    if (settingsFile.isFile) settingsFile.inputStream().use(local::load)
    val mailHost = providers.gradleProperty("dejaviewMailLinkHost").getOrElse(local.getProperty("dejaviewMailLinkHost", ""))
    require(mailHost.isEmpty() || Regex("[A-Za-z0-9-]+(?:[.][A-Za-z0-9-]+)+").matches(mailHost)) {
        "dejaviewMailLinkHost must be a DNS host without a scheme or path"
    }
    defaultConfig {
        manifestPlaceholders["mailLinkHost"] = mailHost.ifEmpty { "unconfigured.invalid" }
        buildConfigField("String", "MAIL_LINK_HOST", "\"" + mailHost + "\"")
        applicationId = "ru.dejaview.mobile"
        minSdk =
            libs.versions.min.sdk
                .get()
                .toInt()
        targetSdk =
            libs.versions.target.sdk
                .get()
                .toInt()
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "ru.dejaview.app.DejaViewTestRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.toVersion(libs.versions.java.get())
        targetCompatibility = JavaVersion.toVersion(libs.versions.java.get())
    }
    flavorDimensions += "backend"
    productFlavors {
        create("demo") {
            dimension = "backend"
            applicationIdSuffix = ".demo"
            buildConfigField("boolean", "MAIL_LINKS_ENABLED", "false")
        }
        create("prod") {
            dimension = "backend"
            buildConfigField("boolean", "MAIL_LINKS_ENABLED", "true")
        }
    }
    buildFeatures.compose = true
    buildFeatures.buildConfig = true
}

hilt {
    enableAggregatingTask = true
}

dependencies {
    implementation(project(":core:contracts"))
    implementation(project(":core:media"))
    implementation(project(":core:storage"))
    implementation(project(":core:model"))
    implementation(project(":core:navigation"))
    implementation(project(":core:ui"))
    implementation(project(":feature:auth"))
    implementation(project(":feature:history"))
    implementation(project(":feature:library"))
    implementation(project(":feature:movies"))
    implementation(project(":feature:profile"))
    implementation(project(":feature:search"))
    implementation(project(":feature:search-api"))
    implementation(project(":feature:search-audio"))
    implementation(project(":feature:search-image"))
    implementation(project(":feature:search-text"))
    implementation(project(":feature:search-video"))

    implementation(libs.activity.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.hilt.android)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.navigation.compose)
    ksp(libs.hilt.compiler)

    testImplementation(libs.junit)

    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.runner)
    androidTestImplementation(libs.compose.test)
    androidTestImplementation(libs.navigation.testing)
}
