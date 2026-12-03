plugins {
    id("kissos.feature")
    id("kissos.room")
    id("kissos.integration.testing")
}

android {
    namespace = "com.spgrvl.kissos.data"
}

dependencies {
    implementation(projects.shared.base)
    api(projects.shared.data.model)

    api(libs.datastore)
    implementation(libs.bundles.ktor)

    testImplementation(projects.shared.data.modelTesting)
    androidTestImplementation(libs.bundles.integration.testing)
    // hilt-work alone brings WorkManager 2.3.4, which crashes the test app on Android 12+
    androidTestImplementation(libs.androidx.work)
}
