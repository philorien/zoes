plugins {
    alias(libs.plugins.kotlin.jvm)
}

dependencies {
    api(project(":core"))
    api(project(":chat"))
    testImplementation(testFixtures(project(":core")))
}
