plugins {
    id("kissos.feature")
    id("kissos.paparazzi")
}

android {
    namespace = "com.spgrvl.kissos.releases"
}

dependencies {
    implementation(projects.shared.base)
    implementation(projects.shared.domain)
    implementation(projects.shared.ui.core)
    implementation(projects.shared.ui.navigation)
    implementation(projects.temp.legacyCode)
    implementation(projects.temp.oldDesign)

    implementation(libs.bundles.ktor)

    testImplementation(projects.shared.ui.testing)
}
