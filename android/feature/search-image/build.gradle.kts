plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    jacoco
}

jacoco {
    toolVersion = libs.versions.jacoco.get()
}

for (flavor in listOf("Demo", "Prod")) {
    tasks.register<JacocoCoverageVerification>("verify${flavor}ImageSearchCoverage") {
        val test = "test${flavor}DebugUnitTest"
        dependsOn(test)
        val coverage = layout.buildDirectory.file("jacoco/$test.exec")
        executionData(coverage)
        val variant = "${flavor.lowercase()}Debug"
        classDirectories.setFrom(
            layout.buildDirectory.dir("tmp/kotlin-classes/$variant").map { output ->
                output.asFileTree.matching {
                    include("**/ImageViewModel*.class", "**/ImageState.class", "**/ImageBackendKt.class")
                }
            },
        )
        doFirst {
            check(coverage.get().asFile.isFile && !classDirectories.isEmpty) { "Image search coverage inputs are missing" }
        }
        violationRules {
            rule {
                limit {
                    counter = "LINE"
                    minimum = "0.85".toBigDecimal()
                }
                limit {
                    counter = "BRANCH"
                    minimum = "0.80".toBigDecimal()
                }
            }
        }
    }
}

dependencies {
    implementation(project(":core:media"))
    implementation(project(":feature:search-api"))
    implementation(libs.activity.compose)
    implementation(libs.coil.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    add("prodImplementation", project(":core:network"))
    testImplementation(project(":core:testing"))
    testImplementation(libs.coroutines.test)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.runner)
}

android.defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
