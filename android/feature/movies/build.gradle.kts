plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    add("prodImplementation", project(":core:network"))
    add("prodImplementation", libs.serialization.json)
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    add("testProdImplementation", libs.mockwebserver)
    add("testProdImplementation", libs.okhttp.tls)
}
