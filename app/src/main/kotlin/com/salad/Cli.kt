package com.salad

// External Deps 
import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.parameters.arguments.*
import com.github.ajalt.clikt.parameters.options.*
import com.github.ajalt.clikt.parameters.types.*

// Kotlin/Java
import java.nio.file.*
import kotlin.io.path.*
import java.io.File

//   | Option            | Default | Meaning                                                                                      |
//   |-------------------|---------|----------------------------------------------------------------------------------------------|
//[X]| `PATH`            | `.`     | Directory (or file) to analyze                                                               |
//[X]| `--top N`         | `10`    | Max entries shown per directory level                                                        |
//[ ]| `--depth N`       | `1`     | Levels to show. 1 = immediate children only; 2 = also each dir's children, indented 2 spaces |
//[X]| `--min-size SIZE` | none    | Hide entries smaller than SIZE (e.g. `10M`)                                                  |
//[ ]| `--json`          | off     | Print JSON to stdout instead of the table                                                    |

class Kdu : CliktCommand() {
  val path: Path by argument(help = "Path to stat").path(mustExist = true).default(Paths.get("").toAbsolutePath());
  val top: Int by option("-n", "--top", help = "Max entries shown per directory level").int().default(0);
  val depth: Int by option("-d", "--depth", help = "Directory level depth to show").int().default(0);
  val minSize: FileSize by option("-m", "--min-size", help = "Minimum file size to be shown in MB").convert("SIZE") {it.fileSize} .default(0.b)
  val json: Boolean by option("-j", "--json", help = "Print json instead of table").boolean().default(false)

  override fun run() {
    if (path.isRegularFile()) {
      println(FileSize(path.fileSize().toDouble(), SizeUnit.B).toHumanReadableString() + " $path")
      kotlin.system.exitProcess(0)
    }
    val dir = KduDirectory.sumContents(File(path.toString()), minSize);

    if (json) { printFormattedJson(dir); kotlin.system.exitProcess(0); }

    printDirContents(dir, top);
  }
}

private fun printDirContents(dir: KduDirectory, filesPerLevel: Int) {
  var topFiles = dir.getTop(filesPerLevel);
  for (e in topFiles) {
    println("${e.size.toHumanReadableString()}  ${e.path}")
    if (e is KduDirectory) {
      printDirContents(e, filesPerLevel)
    }
  }
}

private fun printFormattedJson(root: KduDirectory) {
  TODO()
}
