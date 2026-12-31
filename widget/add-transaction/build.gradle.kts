plugins {
    id("kissos.widget")
}

android {
    namespace = "com.spgrvl.kissos.widget.transaction"
}

dependencies {
    implementation(projects.shared.ui.core)

    api(projects.widget.sharedBase)
}
