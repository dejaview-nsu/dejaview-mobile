plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    jacoco
}

jacoco {
    toolVersion = libs.versions.jacoco.get()
}

for (flavor in listOf("Demo", "Prod")) {
    tasks.register<JacocoCoverageVerification>("verify${flavor}MoviesCoverage") {
        val test = "test${flavor}DebugUnitTest"
        dependsOn(test)
        val coverage = layout.buildDirectory.file("jacoco/$test.exec")
        executionData(coverage)
        val variant = "${flavor.lowercase()}Debug"
        classDirectories.setFrom(
            layout.buildDirectory.dir("tmp/kotlin-classes/$variant").map { output ->
                output.asFileTree.matching {
                    include(
                        "**/DemoMovieDetails.class",
                        "**/DemoMovieReviews.class",
                        "**/HttpMovieDetails*.class",
                        "**/HttpMovieReviews*.class",
                        "**/*Dto.class",
                        "**/ReviewPayload.class",
                        "**/MovieViewModel*.class",
                        "**/MovieReviewsViewModel*.class",
                        "**/ReviewDraft.class",
                    )
                    exclude("**/*\$\$serializer.class")
                }
            },
        )
        doFirst {
            check(coverage.get().asFile.isFile && !classDirectories.isEmpty) { "Movie coverage inputs are missing" }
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
    implementation(libs.activity.compose)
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
    testImplementation(project(":core:testing"))
}
