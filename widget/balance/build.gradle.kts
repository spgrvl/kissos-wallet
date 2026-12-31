plugins {
    id("kissos.widget")
}

android {
    namespace = "com.spgrvl.kissos.widget.balance"
}

dependencies {
    implementation(projects.shared.base)
    implementation(projects.shared.data.core)
    implementation(projects.shared.domain)
    implementation(projects.shared.ui.core)
    implementation(projects.temp.legacyCode)

    api(projects.widget.sharedBase)
}
