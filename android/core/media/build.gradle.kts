plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    jacoco
}

jacoco {
    toolVersion = libs.versions.jacoco.get()
}

tasks.register<JacocoCoverageVerification>("verifyImageMimeCoverage") {
    dependsOn("testDebugUnitTest")
    val coverage = layout.buildDirectory.file("jacoco/testDebugUnitTest.exec")
    executionData(coverage)
    classDirectories.setFrom(
        layout.buildDirectory.dir("tmp/kotlin-classes/debug").map {
            it.asFileTree.matching { include("**/ImageMimeKt.class") }
        },
    )
    doFirst {
        check(coverage.get().asFile.isFile && !classDirectories.isEmpty) { "Image MIME coverage inputs are missing" }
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

dependencies {
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.runner)
    testImplementation(libs.junit)
    implementation(project(":core:contracts"))
    implementation(project(":core:model"))
}

android.defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
