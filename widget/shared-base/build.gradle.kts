plugins {
    id("kissos.widget")
}

android {
    namespace = "com.spgrvl.kissos.widget"
}

dependencies {
    implementation(projects.shared.base)
    implementation(projects.shared.domain)
    implementation(projects.shared.ui.core)
}
