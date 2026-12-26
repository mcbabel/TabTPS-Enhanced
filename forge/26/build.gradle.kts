plugins {
  id("tabtps.base")
  id("com.gradleup.shadow")
  id("net.minecraftforge.gradle")
}

val mc = modTarget
val minecraftVersion = mc.compileVersion
val forgeBuild = mapOf(
  "26.1.2" to "64.1.7",
  "26.4" to "67.0.6",
).getValue(minecraftVersion)
val commandSources = if (minecraftVersion == "26.4") "26.4" else "legacy"
sourceSets.main {
  java.setSrcDirs(listOf(rootProject.file("mod/src/main/java"), rootProject.file("mod/src/dialogs/java"), rootProject.file("mod/src/$commandSources/java"), rootProject.file("forge/26/src/main/java")))
}

indra {
  javaVersions {
    target(25)
    minimumToolchain(25)
  }
}

minecraft {
  runs {
    register("server") {
      args("--nogui")
    }
    register("client")
  }
}

dependencies {
  implementation(minecraft.dependency("net.minecraftforge:forge:$minecraftVersion-$forgeBuild"))
  implementation(projects.tabtpsCommon)
  implementation(libs.cloudBrigadier)
  implementation(libs.adventureTextSerializerGson)
}

tasks.shadowJar {
  configurations = emptyList()
  archiveClassifier.set("adapter")
  for (part in listOf("mod", "forge")) {
    relocate("xyz.jpenilla.tabtps.$part", "${mc.adapterPackage}.$part")
  }
}

configurations.create("modAdapter") {
  isCanBeResolved = false
  outgoing.artifact(tasks.shadowJar.flatMap { it.archiveFile })
}
