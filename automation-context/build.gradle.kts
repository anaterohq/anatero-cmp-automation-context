plugins {
    id("com.anatero.compose")
    id("com.anatero.library-publish")
}

kotlin {
    wasmJs { binaries.executable() }

    sourceSets {
        commonMain.dependencies {
            api(anatero.kotlinx.coroutines.core)
            api(anatero.compose.ui)
        }
        jvmTest.dependencies {
            implementation(anatero.compose.ui.test)
            implementation(compose.desktop.currentOs)
        }
    }
}
