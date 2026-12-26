enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

dependencyResolutionManagement {
  repositories {
    mavenCentral {
      mavenContent { releasesOnly() }
    }
    maven("https://maven.fabricmc.net/") {
      content { includeGroup("net.fabricmc") }
    }
    maven("https://maven.neoforged.net/releases/") {
      content { includeGroup("net.neoforged.fancymodloader") }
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

listOf("fabric", "forge", "neoforge").forEach { loader ->
  val name = "tabtps-$loader"
  include(name)
  project(":$name").projectDir = file(loader)
  project(":$name").buildFileName = "../mod/universal.gradle.kts"
}

include("tabtps-forge-1-20-1")
project(":tabtps-forge-1-20-1").projectDir = file("forge/1.20.1")

listOf("26.1-26.3", "26.4").forEach { range ->
  val name = "tabtps-forge-${range.replace('.', '-')}"
  include(name)
  project(":$name").projectDir = file("forge/$range")
  project(":$name").buildFileName = "../26/build.gradle.kts"
}

fun minecraftModule(loader: String, version: String) {
  val name = "tabtps-$loader-${version.replace('.', '-')}"
  include(name)
  project(":$name").projectDir = file("$loader/$version")
  project(":$name").buildFileName = "../../mod/build.gradle.kts"
}

listOf("1.20.1", "1.21.1", "1.21.4", "1.21.8", "1.21.10", "1.21.11", "26.1-26.3", "26.4").forEach { minecraftModule("fabric", it) }
listOf("1.21.1", "1.21.11", "26.1-26.3", "26.4").forEach { minecraftModule("neoforge", it) }
minecraftModule("sponge", "26.4.1")
