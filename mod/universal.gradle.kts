import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import java.util.Properties
import java.util.zip.ZipFile
import me.modmuss50.mpp.ReleaseType
import me.modmuss50.mpp.platforms.modrinth.ModrinthEnvironment

plugins {
  id("tabtps.platform.shadow")
}

val loader = projectDir.name
val fabric = loader == "fabric"
val label = when (loader) {
  "fabric" -> "Fabric"
  "forge" -> "Forge"
  "neoforge" -> "NeoForge"
  else -> error("Unknown loader: $loader")
}
val targets = rootProject.subprojects.filter { it.name.startsWith("tabtps-$loader-") }
val entrypoints = buildMap {
  for (adapter in targets) {
    val target = adapter.modTarget
    for (mc in target.versions) {
      check(put(mc, "${target.adapterPackage}.$loader.TabTPS$label") == null) { "Duplicate $label target $mc" }
    }
  }
}

indra.javaVersions {
  target(if (loader == "neoforge") 21 else 17)
  minimumToolchain(25)
}

sourceSets.main {
  java.setSrcDirs(listOf("src/launcher/java"))
  if (!fabric) java.srcDir(rootProject.file("mod/src/launcher/java"))
}

val adapters = configurations.create("adapters") {
  isCanBeConsumed = false
}
val shade: Configuration = configurations.create("shade")

configurations.implementation {
  extendsFrom(shade)
}

dependencies {
  when (loader) {
    "fabric" -> compileOnly(libs.fabricLoader)
    "forge" -> {
      val version = libs.versions.forge1201.get()
      compileOnly("net.minecraftforge:javafmllanguage:$version@jar")
      compileOnly("net.minecraftforge:fmlloader:$version@jar")
    }
    "neoforge" -> {
      compileOnly("net.neoforged.fancymodloader:loader:4.0.45@jar")
      compileOnly("org.apache.maven:maven-artifact:3.8.5")
    }
  }
  for (adapter in targets) {
    adapters(project(path = adapter.path, configuration = "modAdapter"))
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
    archiveFileName.set("tabtps-$loader-${project.version}.jar")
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
      "minecraftRange" to entrypoints.keys.joinToString(",") { "[$it]" },
    )
    inputs.properties(replacements)
    filesMatching(listOf("fabric.mod.json", "META-INF/mods.toml", "META-INF/neoforge.mods.toml")) {
      expand(replacements)
    }
    from(rootProject.file("assets/logo-128.png")) {
      if (fabric) into("assets/tabtps")
      rename { if (fabric) "icon.png" else "tabtps.png" }
    }
  }
}

if (!fabric) {
  val adapterList = tasks.register<WriteProperties>("writeAdapterList") {
    destinationFile.set(layout.buildDirectory.file("generated/tabtps-adapters.properties"))
    properties(entrypoints)
  }
  tasks.processResources { from(adapterList) { into("META-INF") } }
}

tabTPSPlatform {
  productionJar.set(tasks.shadowJar.flatMap { it.archiveFile })
}

val verifyModJar = tasks.register("verify${label}Jar") {
  val archive = tasks.shadowJar.flatMap { it.archiveFile }
  inputs.file(archive)
  inputs.property("entrypoints", entrypoints)
  doLast {
    ZipFile(archive.get().asFile).use { jar ->
      check(entrypoints.isNotEmpty())
      val main = if (fabric) {
        val metadata = jar.getInputStream(jar.getEntry("fabric.mod.json")).use { JsonSlurper().parse(it) as Map<*, *> }
        val versions = (metadata["depends"] as Map<*, *>)["minecraft"] as List<*>
        val adaptersByVersion = (metadata["custom"] as Map<*, *>)["tabtps:adapters"]
        check(versions.toSet() == entrypoints.keys && adaptersByVersion == entrypoints)
        ((metadata["entrypoints"] as Map<*, *>)["main"] as List<*>).single() as String
      } else {
        val mappings = Properties()
        jar.getInputStream(jar.getEntry("META-INF/tabtps-adapters.properties")).use { mappings.load(it) }
        check(mappings == entrypoints)
        val toml = if (loader == "forge") "mods.toml" else "neoforge.mods.toml"
        val metadata = jar.getInputStream(jar.getEntry("META-INF/$toml")).bufferedReader().use { it.readText() }
        check(entrypoints.keys.all { "[$it]" in metadata })
        "xyz.jpenilla.tabtps.launcher.${label}Bootstrap"
      }
      for (name in entrypoints.values.toSet() + main) {
        check(jar.getEntry(name.replace('.', '/') + ".class") != null) { "Missing $label entrypoint: $name" }
      }
    }
  }
}

tasks.check { dependsOn(verifyModJar) }

publishMods.displayName.set("TabTPS Enhanced ${project.version} ($label)")
publishMods.version.set("${project.version}+$loader")

publishMods.modrinth {
  environment = ModrinthEnvironment.SERVER_ONLY
  minecraftVersions.addAll(entrypoints.keys)
  modLoaders.add(loader)
  if (fabric) {
    requires("fabric-api")
    optional("placeholder-api")
  }
}

providers.gradleProperty("curseforgeProjectId").filter { it.isNotBlank() }.orNull?.let { curseforgeProject ->
  publishMods.curseforge {
    projectId.set(curseforgeProject)
    accessToken.set(providers.environmentVariable("CURSEFORGE_TOKEN"))
    type.set(ReleaseType.STABLE)
    file.set(tabTPSPlatform.productionJar)
    changelog.set(releaseNotes)
    minecraftVersions.addAll(entrypoints.keys)
    modLoaders.add(loader)
    if (loader != "neoforge") javaVersions.add(JavaVersion.VERSION_17)
    if (loader != "forge") javaVersions.add(JavaVersion.VERSION_21)
    javaVersions.add(JavaVersion.VERSION_25)
    clientRequired.set(false)
    serverRequired.set(true)
    if (fabric) {
      requires("fabric-api")
      optional("text-placeholder-api")
    }
  }
}
