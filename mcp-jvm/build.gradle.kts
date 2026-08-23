import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    `maven-publish`
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    api(project(":mcp-server"))

    testImplementation(kotlin("test"))
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.ktor.client.cio)
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            groupId = "dev.wesleydonk.mcp"
            artifactId = "mcp-jvm"
            version = "0.1.0-LOCAL"
            from(components["java"])
        }
    }
}
