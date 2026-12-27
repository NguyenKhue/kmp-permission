import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryExtension
import com.android.build.api.dsl.Lint
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
}

allprojects {
    group = "dev.lowtide.permission"
    version = "0.1.0"
}

// GitHub Packages of NguyenKhue/kmp-permission. CI publishes with its own GITHUB_TOKEN; a person
// publishing by hand puts gpr.user / gpr.key in ~/.gradle/gradle.properties. Never in this repo.
subprojects {
    plugins.withId("com.android.kotlin.multiplatform.library") {
        val kotlin = extensions.getByName("kotlin") as ExtensionAware
        kotlin.extensions.configure<KotlinMultiplatformAndroidLibraryExtension>("android") {
            aarMetadata { minCompileSdk = rootProject.libs.versions.android.minCompileSdk.get().toInt() }
        }
        // `./gradlew lint`: a call that a phone of minSdk does not have fails the build.
        apply(plugin = "com.android.lint")
        extensions.configure<Lint> { checkOnly += "NewApi" }
    }
    plugins.withId("maven-publish") {
        // Not in permission-bom, which has no code.
        plugins.withId("org.jetbrains.kotlin.multiplatform") {
            // `./gradlew checkKotlinAbi`: a public declaration that changed or went away fails the build.
            // `updateKotlinAbi` writes the new surface into the module's `api` folder, for the review.
            @OptIn(ExperimentalAbiValidation::class)
            extensions.configure<KotlinMultiplatformExtension> { abiValidation() }
        }
        extensions.configure<PublishingExtension> {
            repositories {
                maven("https://maven.pkg.github.com/NguyenKhue/kmp-permission") {
                    name = "GitHubPackages"
                    credentials {
                        username = providers.environmentVariable("GITHUB_ACTOR")
                            .orElse(providers.gradleProperty("gpr.user")).orNull
                        password = providers.environmentVariable("GITHUB_TOKEN")
                            .orElse(providers.gradleProperty("gpr.key")).orNull
                    }
                }
            }
        }
    }
}
