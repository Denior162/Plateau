plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    id("app.cash.sqldelight") version "2.4.1" apply false
    alias(libs.plugins.jetbrains.kotlin.jvm) apply false
    alias(libs.plugins.android.library) apply false
    id("io.gitlab.arturbosch.detekt") version "1.23.8" apply false
}

subprojects {
    plugins.withId("io.gitlab.arturbosch.detekt") {
        extensions.configure<io.gitlab.arturbosch.detekt.extensions.DetektExtension> {
            buildUponDefaultConfig = true
            config.setFrom(files("$rootDir/detekt.yml"))
            baseline = file("$projectDir/detekt-baseline.xml")
        }

        val daemonJdkHome = file(System.getProperty("java.home"))

        tasks.withType<io.gitlab.arturbosch.detekt.Detekt>().configureEach {
            jvmTarget = "21"
            jdkHome.set(daemonJdkHome)
            exclude("**/build/**")
        }

        tasks.withType<io.gitlab.arturbosch.detekt.DetektCreateBaselineTask>().configureEach {
            jvmTarget = "21"
            jdkHome.set(daemonJdkHome)
            exclude("**/build/**")
        }
    }
}