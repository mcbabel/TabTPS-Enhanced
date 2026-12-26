import me.modmuss50.mpp.ModPublishExtension
import me.modmuss50.mpp.ReleaseType
import me.modmuss50.mpp.platforms.modrinth.ModrinthEnvironment
import net.fabricmc.loom.api.LoomGradleExtensionAPI
import net.fabricmc.loom.task.RemapJarTask

plugins {
  id("tabtps.base")
  id("com.gradleup.shadow")
}

val target = modTarget
val mc = target.compileVersion
val loader = projectDir.parentFile.name
val fabric = loader == "fabric"
val neo = loader == "neoforge"
if (!fabric) pluginManager.apply("tabtps.platform.shadow")
val javaLevel = when {
  mc == "1.20.1" -> 17
  mc.startsWith("1.") -> 21
  else -> 25
}

pluginManager.apply(if (javaLevel < 25) "net.fabricmc.fabric-loom-remap" else "net.fabricmc.fabric-loom")
val loom = extensions.getByType<LoomGradleExtensionAPI>()
if (javaLevel < 25) loom.serverOnlyMinecraftJar()

repositories {
  mavenCentral()
  maven("https://maven.fabricmc.net/")
  maven("https://maven.neoforged.net/releases/") {
    content { includeGroupByRegex("net[.]neoforged.*") }
  }
  maven("https://maven.nucleoid.xyz/") { content { includeGroup("eu.pb4") } }
  maven("https://repo.jpenilla.xyz/snapshots/")
  maven("https://central.sonatype.com/repository/maven-snapshots/")
  maven("https://repo.papermc.io/repository/maven-public/")
  maven("https://repo.spongepowered.org/repository/maven-public/")
}

indra.javaVersions {
  target(javaLevel)
  minimumToolchain(25)
}

val shade = configurations.create("shade")
configurations.implementation { extendsFrom(shade) }

val fabricApi = mapOf(
  "1.20.1" to "0.92.13+1.20.1",
  "1.21.1" to "0.116.19+1.21.1",
  "1.21.4" to "0.119.4+1.21.4",
  "1.21.8" to "0.136.1+1.21.8",
  "1.21.10" to "0.138.4+1.21.10",
  "1.21.11" to "0.141.7+1.21.11",
  "26.1.2" to "0.155.5+26.1.2",
  "26.4" to libs.versions.fabricApi.get(),
)
val placeholders = mapOf(
  "1.20.1" to "2.1.4+1.20.1",
  "1.21.1" to "2.4.2+1.21",
  "1.21.4" to "2.5.2+1.21.3",
  "1.21.8" to "2.7.2+1.21.8",
  "1.21.10" to "2.8.2+1.21.10",
  "1.21.11" to "2.8.2+1.21.10",
  "26.1.2" to "3.0.0+26.1",
  "26.4" to "3.3.0+26.4",
)
val neoDeps = mapOf(
  "1.21.1" to ("21.1.268" to "4.0.45"),
  "1.21.11" to ("21.11.48" to "10.0.36"),
  "26.1.2" to ("26.1.2.130" to "11.0.15"),
  "26.4" to ("26.4.0.34-beta" to "13.0.5")
)
dependencies {
  add("minecraft", "com.mojang:minecraft:$mc")
  if (javaLevel < 25) add("mappings", loom.officialMojangMappings())
  if (fabric) {
    val implementation = if (javaLevel < 25) "modImplementation" else "implementation"
    add(implementation, libs.fabricLoader)
    add(implementation, "net.fabricmc.fabric-api:fabric-api:${fabricApi.getValue(mc)}")
    add(if (javaLevel < 25) "modCompileOnly" else "compileOnly", "eu.pb4:placeholder-api:${placeholders.getValue(mc)}") {
      isTransitive = false
    }
  } else if (neo) {
    val (version, fml) = neoDeps.getValue(mc)
    compileOnly("net.neoforged:neoforge:$version:universal@jar") { isTransitive = false }
    compileOnly("net.neoforged.fancymodloader:loader:$fml@jar") { isTransitive = false }
    compileOnly("net.neoforged:bus:8.0.5") { isTransitive = false }
  } else {
    compileOnly("org.spongepowered:spongeapi:22.0.0-SNAPSHOT") { isTransitive = false }
    compileOnly("org.spongepowered:plugin-spi:0.5.2") { isTransitive = false }
    compileOnly("javax.inject:javax.inject:1")
  }
  shade(projects.tabtpsCommon)
  shade(libs.cloudBrigadier)
  shade(libs.adventureTextSerializerGson)
}

val commands = if (mc.startsWith("26.4")) "26.4" else "legacy"
val oldNames = mc in setOf("1.20.1", "1.21.1", "1.21.4")
val dialogs = if (oldNames) "chest-only" else "dialogs"
val sources = buildList {
  addAll(listOf("mod/src/main", "mod/src/$commands", "mod/src/$dialogs"))
  add(if (fabric && javaLevel < 25) "fabric/src/classic" else "$loader/src/main")
  if (neo) add("neoforge/src/$commands")
}.map { rootProject.file("$it/java") }

val mappedSources = tasks.register<Sync>("prepareClassicSources") {
  val renames = linkedMapOf(
    "ContainerInput" to "ClickType",
    "new ServerBossEvent(UUID.randomUUID(), " to "new ServerBossEvent(",
    ".getDefaultClockTime()" to ".getDayTime()",
  )
  if (mc != "1.21.11") {
    val op = if (mc == "1.21.10") "operatorUserPermissionLevel" else "getOperatorUserPermissionLevel"
    renames += mapOf(
      "import net.minecraft.server.permissions.Permission;" to "",
      "Identifier" to "ResourceLocation",
      ".identifier()" to ".location()",
      "player.permissions().hasPermission(new Permission.HasCommandLevel(current.operatorUserPermissions().level()))" to "player.hasPermissions(current.$op())",
      "final Permission.HasCommandLevel operator = new Permission.HasCommandLevel(current.operatorUserPermissions().level());" to "final int operator = current.$op();",
      "source.permissions().hasPermission(operator)" to "source.hasPermission(operator)",
      "player.permissions().hasPermission(operator)" to "player.hasPermissions(operator)",
      "this.source.permissions().hasPermission(new Permission.HasCommandLevel(server.operatorUserPermissions().level()))" to "this.source.hasPermission(server.$op())",
    )
  }
  if (mc in setOf("1.20.1", "1.21.1", "1.21.4", "1.21.8")) {
    renames["player.nameAndId()"] = "player.getGameProfile()"
    renames[".getGameProfile().name()"] = ".getGameProfile().getName()"
  }
  if (oldNames) {
    renames["SharedConstants.getCurrentVersion().name()"] = "SharedConstants.getCurrentVersion().getName()"
    renames[".dataVersion().version()"] = ".getDataVersion().getVersion()"
    renames["player.level()"] = "player.serverLevel()"
  }
  if (mc == "1.20.1" || mc == "1.21.1") {
    renames["server.schedule("] = "server.tell("
    renames["BuiltInRegistries.ITEM.getValue("] = "BuiltInRegistries.ITEM.get("
  }
  if (mc == "1.20.1") {
    renames["this.base().connection.latency()"] = "this.base().latency"
    renames["this.player.clientInformation().language()"] = "\"en_us\""
    renames["current.getAverageTickTimeNanos() / 1.0E6D"] = "current.getAverageTickTime()"
    renames["current == null ? DEFAULT_TARGET_TPS : current.tickRateManager().tickrate()"] = "DEFAULT_TARGET_TPS"
    from(rootProject.file("mod/src/1.20.1/java"))
  }
  inputs.properties(renames)
  from(sources) {
    if (mc == "1.20.1") exclude("**/ModGui.java", "**/ModAudiences.java")
    filter { line: String -> renames.entries.fold(line) { text, (original, mapped) -> text.replace(original, mapped) } }
  }
  into(layout.buildDirectory.dir("generated/classic"))
}

sourceSets.main {
  java.setSrcDirs(if (javaLevel < 25) listOf(mappedSources) else sources)
  if (!fabric) resources.setSrcDirs(listOf(rootProject.file("$loader/src/main/resources")))
}

val output = "tabtps-$loader-mc${target.label}-${project.version}.jar"
tasks {
  jar { archiveClassifier.set("unshaded") }
  shadowJar {
    if (fabric) {
      configurations = emptyList()
      archiveFileName.set("adapter-$output")
      for (part in listOf("mod", "fabric")) {
        relocate("xyz.jpenilla.tabtps.$part", "${target.fabricPackage}.$part")
      }
      return@shadowJar
    }
    configurations = listOf(shade)
    archiveFileName.set(output)
    dependencies {
      listOf("com.google.code.gson", "com.google.guava", "com.google.errorprone", "com.mojang", "org.slf4j").forEach { exclude(dependency("$it:.*")) }
    }
    exclude("module-info.class", "META-INF/versions/*/module-info.class")
    listOf("org.incendo.cloud", "io.leangen.geantyref", "net.kyori", "org.spongepowered.configurate", "org.checkerframework", "org.immutables").forEach {
      relocate(it, "xyz.jpenilla.tabtps.lib.$it")
    }
  }
  processResources {
    if (fabric) return@processResources
    val replacements = mapOf("version" to project.version.toString(), "description" to project.description,
      "minecraftRange" to mc, "iconProperty" to if (javaLevel == 25) "iconFile" else "logoFile",
      "mc" to (if (target.versions.size == 1) "[$mc]" else "[${target.versions.first()},${target.upperBound})"))
    inputs.properties(replacements)
    filesMatching(listOf("META-INF/neoforge.mods.toml", "META-INF/sponge_plugins.json")) { expand(replacements) }
    from(rootProject.file("assets/logo-128.png")) {
      rename { "tabtps.png" }
    }
  }
}

if (fabric) {
  val adapter = if (javaLevel < 25) {
    tasks.named<RemapJarTask>("remapJar") {
      inputFile.set(tasks.shadowJar.flatMap { it.archiveFile })
      archiveFileName.set("remapped-$output")
    }.flatMap { it.archiveFile }
  } else {
    tasks.shadowJar.flatMap { it.archiveFile }
  }
  configurations.create("fabricAdapter") {
    isCanBeResolved = false
    outgoing.artifact(adapter)
  }
} else {
  tasks.withType<RemapJarTask>().configureEach { enabled = false }
  val production = extensions.getByType<TabTPSPlatformExtension>().productionJar
  production.set(tasks.shadowJar.flatMap { it.archiveFile })
  val label = if (neo) "NeoForge" else "Sponge"
  val publishMods = extensions.getByType<ModPublishExtension>()
  publishMods.displayName.set("TabTPS Enhanced ${project.version} ($label ${target.label})")
  publishMods.version.set("${project.version}+$loader-${target.label}")
  publishMods.modrinth {
    environment = ModrinthEnvironment.SERVER_ONLY
    minecraftVersions.addAll(target.versions)
    modLoaders.add(loader)
  }
  if (neo) providers.gradleProperty("curseforgeProjectId").filter { it.isNotBlank() }.orNull?.let { projectIdValue ->
    publishMods.curseforge {
      projectId.set(projectIdValue)
      accessToken.set(providers.environmentVariable("CURSEFORGE_TOKEN"))
      type.set(ReleaseType.STABLE)
      file.set(production)
      changelog.set(releaseNotes)
      minecraftVersions.addAll(target.versions)
      modLoaders.add(loader)
      javaVersions.add(JavaVersion.toVersion(javaLevel))
      clientRequired.set(false)
      serverRequired.set(true)
    }
  }
}
