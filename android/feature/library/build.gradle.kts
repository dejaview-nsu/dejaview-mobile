plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    jacoco
}

dependencies {
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    add("prodImplementation", project(":core:network"))
    add("prodImplementation", libs.serialization.json)
    testImplementation(project(":core:testing"))
    testImplementation(libs.coroutines.test)
    testImplementation(libs.junit)
}

jacoco {
    toolVersion = libs.versions.jacoco.get()
}

for (flavor in listOf("Demo", "Prod")) {
    tasks.register<JacocoCoverageVerification>("verify${flavor}LibraryCoverage") {
        val test = "test${flavor}DebugUnitTest"
        dependsOn(test)
        val coverage = layout.buildDirectory.file("jacoco/$test.exec")
        executionData(coverage)
        val variant = "${flavor.lowercase()}Debug"
        classDirectories.setFrom(
            layout.buildDirectory.dir("tmp/kotlin-classes/$variant").map { output ->
                output.asFileTree.matching {
                    include("**/data/*.class", "**/domain/*.class", "**/LibraryViewModel*.class", "**/LibraryEdits*.class")
                }
            },
        )
        doFirst {
            check(coverage.get().asFile.isFile && !classDirectories.isEmpty) { "Library coverage inputs are missing" }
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
