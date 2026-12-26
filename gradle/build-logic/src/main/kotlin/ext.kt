import net.kyori.indra.git.IndraGitExtension
import org.gradle.api.Project
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.the

val Project.releaseNotes: Provider<String>
  get() = providers.environmentVariable("RELEASE_NOTES")

data class ModTarget(val compileVersion: String, val versions: List<String>, val upperBound: String) {
  val fabricPackage = "xyz.jpenilla.tabtps.mc" + compileVersion.replace('.', '_')
  val label = listOf(versions.first(), versions.last()).distinct().joinToString("-")
}

val Project.modTarget: ModTarget
  get() = when (projectDir.name) {
    "26.1-26.3" -> ModTarget("26.1.2", listOf("26.1", "26.1.1", "26.1.2", "26.2", "26.3"), "26.4")
    "26.4" -> ModTarget("26.4", listOf("26.4", "26.4.1"), "26.5")
    "1.20.1", "1.21.1", "1.21.4", "1.21.8", "1.21.10", "1.21.11", "26.4.1" -> ModTarget(projectDir.name, listOf(projectDir.name), projectDir.name)
    else -> error("Unknown Minecraft target: ${projectDir.name}")
  }

fun Project.lastCommitHash(): String =
  the<IndraGitExtension>().commit().orNull?.name?.substring(0, 7)
    ?: error("Could not determine git commit hash")

fun Project.decorateVersion() {
  val ver = version as String
  version = if (ver.endsWith("-SNAPSHOT")) {
    "$ver+${lastCommitHash()}"
  } else {
    ver
  }
}
