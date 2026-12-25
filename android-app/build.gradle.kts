plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
}

subprojects {
    tasks.withType<Test>().configureEach {
        val repoUrl = System.getProperty("robolectric.dependency.repo.url")
        if (!repoUrl.isNullOrBlank()) {
            systemProperty("robolectric.dependency.repo.url", repoUrl)
            systemProperty(
                "robolectric.dependency.repo.id",
                System.getProperty("robolectric.dependency.repo.id") ?: "google-maven-central-mirror",
            )
        }
    }
}
