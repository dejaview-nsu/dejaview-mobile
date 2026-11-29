plugins {
    `java-library`
    alias(libs.plugins.kotlin.jvm)
}

dependencies {
    api(project(":core:contracts"))
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
}
