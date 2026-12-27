plugins {
    `java-platform`
    `maven-publish`
}

// The one version of all modules, for an app to write down once. A module that publishes is in it by
// itself: nothing to add here.
dependencies {
    constraints {
        rootProject.subprojects
            .filter { it.name.startsWith("permission-") && it != project }
            .forEach { api(project(it.path)) }
    }
}

publishing {
    publications.create<MavenPublication>("maven") { from(components["javaPlatform"]) }
}
