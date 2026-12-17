enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

dependencyResolutionManagement {
  repositories {
    mavenCentral {
      mavenContent { releasesOnly() }
    }
    maven("https://repo.jpenilla.xyz/snapshots/") {
      mavenContent {
        snapshotsOnly()
        includeGroup("xyz.jpenilla")
        includeGroup("org.incendo")
      }
    }
    maven("https://central.sonatype.com/repository/maven-snapshots/") {
      mavenContent { snapshotsOnly() }
    }
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.extendedclip.com/releases/") {
      mavenContent { includeGroup("me.clip") }
    }
    maven("https://repo.spongepowered.org/repository/maven-public/")
    maven("https://repo.spongepowered.org/repository/maven-snapshots/") {
      mavenContent { snapshotsOnly() }
    }
    extensions.getByType<net.minecraftforge.gradle.MinecraftExtension>().mavenizer(this)
    maven("https://maven.minecraftforge.net/")
    maven("https://libraries.minecraft.net/")
  }
  repositoriesMode.set(RepositoriesMode.PREFER_PROJECT)
}

pluginManagement {
  repositories {
    gradlePluginPortal()
    maven("https://maven.fabricmc.net/")
    maven("https://repo.spongepowered.org/repository/maven-public/")
    maven("https://repo.jpenilla.xyz/snapshots/")
  }
  includeBuild("gradle/build-logic")
}

plugins {
  id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
  id("net.minecraftforge.gradle") version "7.0.42"
}

rootProject.name = "TabTPS"

listOf(
  "common",
  "folia",
  "velocity",
).forEach { module ->
  include("tabtps-$module")
  project(":tabtps-$module").projectDir = file(module)
}

include("tabtps-forge-1-20-1")
project(":tabtps-forge-1-20-1").projectDir = file("forge/1.20.1")

listOf(
  "26.1.2",
  "26.2",
  "26.3",
  "26.4",
).forEach { version ->
  val name = "tabtps-forge-${version.replace('.', '-')}"
  include(name)
  project(":$name").projectDir = file("forge/$version")
  project(":$name").buildFileName = "../26/build.gradle.kts"
}

listOf(
  "26.1.2",
  "26.2",
  "26.3",
  "26.4",
).forEach { version ->
  val name = "tabtps-fabric-${version.replace('.', '-')}"
  include(name)
  project(":$name").projectDir = file("fabric/$version")
  project(":$name").buildFileName = "../build.gradle.kts"
}
