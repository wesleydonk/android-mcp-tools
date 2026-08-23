import org.gradle.process.CommandLineArgumentProvider
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    application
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

val appMainClass = "dev.wesleydonk.mcp.sample.desktop.MainKt"

application {
    mainClass.set(appMainClass)
}

dependencies {
    implementation(project(":mcp-jvm"))

    testImplementation(kotlin("test"))
    testImplementation(libs.ktor.client.cio)
}

// McpDesktopAppTest launches the app as its own process, so it needs the main class and
// the app's runtime classpath.
tasks.test {
    dependsOn(tasks.named("classes"))

    val appRuntimeClasspath = objects.fileCollection()
        .from(sourceSets.main.map { it.output })
        .from(configurations.named("runtimeClasspath"))

    jvmArgumentProviders.add(
        CommandLineArgumentProvider {
            listOf(
                "-Dmcp.sample.mainClass=$appMainClass",
                "-Dmcp.sample.classpath=${appRuntimeClasspath.asPath}",
            )
        },
    )
}
