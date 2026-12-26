import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import java.util.zip.ZipFile
import me.modmuss50.mpp.ReleaseType
import me.modmuss50.mpp.platforms.modrinth.ModrinthEnvironment

plugins {
  id("tabtps.platform.shadow")
}

val targets = rootProject.subprojects.filter { it.name.startsWith("tabtps-fabric-") }
val entrypoints = buildMap {
  for (adapter in targets) {
    val target = adapter.modTarget
    for (mc in target.versions) {
      check(put(mc, "${target.fabricPackage}.fabric.TabTPSFabric") == null) { "Duplicate Fabric target $mc" }
    }
  }
}

indra.javaVersions {
  target(17)
  minimumToolchain(25)
}

sourceSets.main {
  java.setSrcDirs(listOf("src/launcher/java"))
}

val adapters = configurations.create("adapters") {
  isCanBeConsumed = false
}
val shade: Configuration = configurations.create("shade")

configurations.implementation {
  extendsFrom(shade)
}

dependencies {
  compileOnly(libs.fabricLoader)
  for (adapter in targets) {
    adapters(project(path = adapter.path, configuration = "fabricAdapter"))
  }
  shade(projects.tabtpsCommon)
  shade(libs.cloudBrigadier)
  shade(libs.adventureTextSerializerGson)
}

tasks {
  jar {
    archiveClassifier.set("unshaded")
  }

  shadowJar {
    configurations = listOf(shade, adapters)
    dependencies {
      exclude(dependency("com.google.code.gson:.*"))
      exclude(dependency("com.google.guava:.*"))
      exclude(dependency("com.google.errorprone:.*"))
      exclude(dependency("com.mojang:.*"))
      exclude(dependency("org.slf4j:.*"))
    }
    archiveFileName.set("tabtps-fabric-${project.version}.jar")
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
      "minecraftVersions" to JsonOutput.toJson(entrypoints.keys),
      "entrypoints" to JsonOutput.toJson(entrypoints),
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

val verifyFabricJar by tasks.registering {
  val archive = tasks.shadowJar.flatMap { it.archiveFile }
  inputs.file(archive)
  inputs.property("entrypoints", entrypoints)
  doLast {
    ZipFile(archive.get().asFile).use { jar ->
      val metadata = jar.getInputStream(jar.getEntry("fabric.mod.json")).use { JsonSlurper().parse(it) as Map<*, *> }
      val versions = (metadata["depends"] as Map<*, *>)["minecraft"] as List<*>
      val adaptersByVersion = (metadata["custom"] as Map<*, *>)["tabtps:adapters"]
      check(versions.isNotEmpty() && versions.toSet() == entrypoints.keys && adaptersByVersion == entrypoints)
      val main = ((metadata["entrypoints"] as Map<*, *>)["main"] as List<*>).single() as String
      for (name in entrypoints.values.toSet() + main) {
        check(jar.getEntry(name.replace('.', '/') + ".class") != null) { "Missing Fabric entrypoint: $name" }
      }
    }
  }
}

tasks.check { dependsOn(verifyFabricJar) }

publishMods.displayName.set("TabTPS Enhanced ${project.version} (Fabric)")
publishMods.version.set("${project.version}+fabric")

publishMods.modrinth {
  environment = ModrinthEnvironment.SERVER_ONLY
  minecraftVersions.addAll(entrypoints.keys)
  modLoaders.add("fabric")
  requires("fabric-api")
  optional("placeholder-api")
}

providers.gradleProperty("curseforgeProjectId").filter { it.isNotBlank() }.orNull?.let { curseforgeProject ->
  publishMods.curseforge {
    projectId.set(curseforgeProject)
    accessToken.set(providers.environmentVariable("CURSEFORGE_TOKEN"))
    type.set(ReleaseType.STABLE)
    file.set(tabTPSPlatform.productionJar)
    changelog.set(releaseNotes)
    minecraftVersions.addAll(entrypoints.keys)
    modLoaders.add("fabric")
    javaVersions.addAll(JavaVersion.VERSION_17, JavaVersion.VERSION_21, JavaVersion.VERSION_25)
    clientRequired.set(false)
    serverRequired.set(true)
    requires("fabric-api")
    optional("text-placeholder-api")
  }
}
