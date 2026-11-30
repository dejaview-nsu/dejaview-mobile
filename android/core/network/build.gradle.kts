plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    jacoco
}

jacoco {
    toolVersion = libs.versions.jacoco.get()
}

tasks.register<JacocoCoverageVerification>("verifyNetworkCoverage") {
    dependsOn("testDebugUnitTest")
    val coverage = layout.buildDirectory.file("jacoco/testDebugUnitTest.exec")
    executionData(coverage)
    classDirectories.setFrom(layout.buildDirectory.dir("tmp/kotlin-classes/debug").map { it.asFileTree.matching { include("**/*.class") } })
    doFirst {
        check(coverage.get().asFile.isFile && !classDirectories.isEmpty) { "Network coverage inputs are missing" }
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
    api(libs.okhttp)
    implementation(libs.serialization.json)
    implementation(project(":core:contracts"))
    implementation(project(":core:model"))
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    testImplementation(project(":core:testing"))
}
