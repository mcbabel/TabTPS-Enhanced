import me.modmuss50.mpp.ReleaseType
import me.modmuss50.mpp.platforms.modrinth.ModrinthEnvironment

plugins {
  id("tabtps.platform.shadow")
  id("net.fabricmc.fabric-loom")
}

val minecraftVersion = projectDir.name
val fabricApiVersion = mapOf(
  "26.1.2" to "0.155.5+26.1.2",
  "26.2" to "0.161.2+26.2",
  "26.3" to "0.169.4+26.3",
  "26.4" to libs.versions.fabricApi.get(),
).getValue(minecraftVersion)
val placeholderApiVersion = mapOf(
  "26.1.2" to "3.0.0+26.1",
  "26.2" to "3.1.0-beta.1+26.2",
  "26.3" to "3.2.0+26.3",
  "26.4" to "3.3.0+26.4",
).getValue(minecraftVersion)
val minecraftRange = mapOf(
  "26.1.2" to ">=26.1 <26.2",
  "26.2" to ">=26.2 <26.3",
  "26.3" to ">=26.3 <26.4",
  "26.4" to ">=26.4 <26.5",
).getValue(minecraftVersion)
val supportedMinecraftVersions = mapOf(
  "26.1.2" to listOf("26.1", "26.1.1", "26.1.2"),
  "26.2" to listOf("26.2"),
  "26.3" to listOf("26.3"),
  "26.4" to listOf("26.4"),
).getValue(minecraftVersion)

repositories {
  mavenCentral()
  maven("https://maven.fabricmc.net/")
  maven("https://maven.nucleoid.xyz/") {
    mavenContent { includeGroup("eu.pb4") }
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
  maven("https://repo.spongepowered.org/repository/maven-public/")
}

indra {
  javaVersions {
    target(25)
    minimumToolchain(25)
  }
}

val commandSources = if (minecraftVersion == "26.4") "26.4" else "legacy"
sourceSets.main {
  java.setSrcDirs(listOf(rootProject.file("mod/src/main/java"), rootProject.file("mod/src/$commandSources/java"), rootProject.file("fabric/src/main/java")))
  resources.setSrcDirs(listOf(rootProject.file("fabric/src/main/resources")))
}

val shade: Configuration = configurations.create("shade")

configurations.implementation {
  extendsFrom(shade)
}

dependencies {
  minecraft("com.mojang:minecraft:$minecraftVersion")
  implementation(libs.fabricLoader)
  implementation("net.fabricmc.fabric-api:fabric-api:$fabricApiVersion")
  compileOnly("eu.pb4:placeholder-api:$placeholderApiVersion")
  shade(projects.tabtpsCommon)
  shade(libs.cloudBrigadier)
  shade(libs.adventureTextSerializerGson)
}

tasks {
  jar {
    archiveClassifier.set("unshaded")
  }

  shadowJar {
    configurations = listOf(shade)
    dependencies {
      exclude(dependency("com.google.code.gson:.*"))
      exclude(dependency("com.google.guava:.*"))
      exclude(dependency("com.google.errorprone:.*"))
      exclude(dependency("com.mojang:.*"))
      exclude(dependency("org.slf4j:.*"))
    }
    archiveFileName.set("tabtps-fabric-mc$minecraftVersion-${project.version}.jar")
    exclude("module-info.class", "META-INF/versions/*/module-info.class")
    sequenceOf(
      "org.incendo.cloud",
      "io.leangen.geantyref",
      "net.kyori",
      "org.spongepowered.configurate",
      "org.checkerframework",
      "org.immutables",
    ).forEach { pkg ->
      relocate(pkg, "${rootProject.group}.${rootProject.name.lowercase()}.lib.$pkg")
    }
  }

  processResources {
    val replacements = mapOf(
      "version" to version.toString(),
      "description" to project.description,
      "minecraftRange" to minecraftRange,
    )
    inputs.properties(replacements)
    filesMatching("fabric.mod.json") {
      expand(replacements)
    }
    from(rootProject.file("assets/logo-128.png")) {
      into("assets/tabtps")
      rename { "icon.png" }
    }
  }
}

tabTPSPlatform {
  productionJar.set(tasks.shadowJar.flatMap { it.archiveFile })
}

publishMods.displayName.set("TabTPS Enhanced ${project.version} (Fabric $minecraftVersion)")
publishMods.version.set("${project.version}+fabric-$minecraftVersion")

publishMods.modrinth {
  environment = ModrinthEnvironment.SERVER_ONLY
  minecraftVersions.addAll(supportedMinecraftVersions)
  modLoaders.add("fabric")
  requires("fabric-api")
}

providers.gradleProperty("curseforgeProjectId").filter { it.isNotBlank() }.orNull?.let { curseforgeProject ->
  publishMods.curseforge {
    projectId.set(curseforgeProject)
    accessToken.set(providers.environmentVariable("CURSEFORGE_TOKEN"))
    type.set(ReleaseType.STABLE)
    file.set(tabTPSPlatform.productionJar)
    changelog.set(releaseNotes)
    minecraftVersions.addAll(supportedMinecraftVersions)
    modLoaders.add("fabric")
    javaVersions.add(JavaVersion.VERSION_25)
    clientRequired.set(false)
    serverRequired.set(true)
    requires("fabric-api")
  }
}
