plugins {
    `java-library`
    jacoco
    alias(libs.plugins.kotlin.jvm)
}

dependencies {
    api(project(":core:contracts"))
    api(libs.mockwebserver)
    implementation(libs.okhttp.tls)
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
}

jacoco {
    toolVersion = libs.versions.jacoco.get()
}

tasks.jacocoTestCoverageVerification {
    dependsOn(tasks.test)
    classDirectories.setFrom(
        sourceSets.main.get().output.asFileTree.matching {
            include("ru/dejaview/testing/FakeMediaStore*.class", "ru/dejaview/testing/FakeHistoryRepository*.class")
        },
    )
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
