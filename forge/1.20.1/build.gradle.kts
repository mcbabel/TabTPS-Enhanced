plugins {
  id("tabtps.base")
  id("com.gradleup.shadow")
  id("net.minecraftforge.gradle")
  id("net.minecraftforge.renamer") version "1.1.2"
}

val mc = modTarget
val minecraftVersion = mc.compileVersion

indra {
  javaVersions {
    target(17)
    minimumToolchain(25)
  }
}

minecraft {
  mappings("official", minecraftVersion)
  runs {
    register("server") {
      args("--nogui")
    }
    register("client")
  }
}

dependencies {
  implementation(minecraft.dependency("net.minecraftforge:forge:${libs.versions.forge1201.get()}"))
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

val renameShadowJar = renamer.classes("renameShadowJar", tasks.shadowJar) {
  map.from(minecraft.dependency.toSrgFile)
  output.set(layout.buildDirectory.file("libs/remapped-${project.name}-${project.version}.jar"))
}

tasks.assemble { dependsOn(renameShadowJar) }

configurations.create("modAdapter") {
  isCanBeResolved = false
  outgoing.artifact(renameShadowJar.flatMap { it.output })
}
