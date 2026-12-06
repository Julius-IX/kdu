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
//[X]| `--depth N`       | `1`     | Levels to show. 1 = immediate children only; 2 = also each dir's children, indented 2 spaces |
//[X]| `--min-size SIZE` | none    | Hide entries smaller than SIZE (e.g. `10M`)                                                  |
//[X]| `--json`          | off     | Print JSON to stdout instead of the table                                                    |

class Kdu : CliktCommand() {
  val path: Path by argument(help = "Path to stat").path(mustExist = true).default(Paths.get("").toAbsolutePath())
  val top: Int by option("-n", "--top", help = "Max entries shown per directory level").int().default(10)
  val depth: Int by option("-d", "--depth", help = "Levels to show (0 = total only, 1 = immediate children)").int() .default(0)
  val minSize: FileSize by option("-m", "--min-size", help = "Minimum size shown, e.g. 10M (bare numbers = MB)").convert("SIZE") { it.fileSize }.default(0.b)
  val json: Boolean by option("-j", "--json", help = "Print json instead of table").flag()

  override fun run() {
    if (path.isRegularFile()) {
      println(FileSize(path.fileSize().toDouble(), SizeUnit.B).toHumanReadableString() + " $path")
      return
    }

    val dir = KduDirectory.sumContents(File(path.toString()), minSize)

    if (json) {
      printFormattedJson(dir, top, depth); return
    }

    println("${dir.size.toHumanReadableString()}  ${dir.path}")
    printDirContents(dir, top, depth)
  }
}

private const val SIZE_WIDTH = 9  // widest normal case: "999.99 MB"
private fun printDirContents(dir: KduDirectory, filesPerLevel: Int, maxDepth: Int, level: Int = 1) {
  if (level > maxDepth) return
  val indent = "  ".repeat(level - 1)
  for (e in dir.getTop(filesPerLevel)) {
    val size = e.size.toHumanReadableString().padStart(SIZE_WIDTH)
    println("$size  $indent${e.path}")
    if (e is KduDirectory) printDirContents(e, filesPerLevel, maxDepth, level + 1)
  }
}

private fun printFormattedJson(root: KduDirectory, filesPerLevel: Int, maxDepth: Int) {
  println(toJson(buildJsonTree(root, filesPerLevel, maxDepth, 0)))
}

// level 0 = the root itself, so -d 1 gives root + immediate children, same as the table
private fun buildJsonTree(entry: KduEntry, filesPerLevel: Int, maxDepth: Int, level: Int): Map<String, Any> {
  val node = linkedMapOf<String, Any>(
    "path" to entry.path.toString(),
    "size" to entry.size.toHumanReadableString(),
    "bytes" to entry.size.to(SizeUnit.B).amount.toLong()
  )
  if (entry is KduDirectory && level < maxDepth) {
    node["children"] = entry.getTop(filesPerLevel).map {
      buildJsonTree(it, filesPerLevel, maxDepth, level + 1)
    }
  }
  return node
}

private fun toJson(value: Any?, indent: Int = 0): String {
  val pad = "  ".repeat(indent)
  val inner = "  ".repeat(indent + 1)
  return when (value) {
    null -> "null"
    is String -> jsonString(value)
    is Number, is Boolean -> value.toString()
    is Map<*, *> ->
      if (value.isEmpty()) "{}"
      else value.entries.joinToString(",\n", "{\n", "\n$pad}") {
        "$inner${jsonString(it.key.toString())}: ${toJson(it.value, indent + 1)}"
      }
    is List<*> ->
      if (value.isEmpty()) "[]"
      else value.joinToString(",\n", "[\n", "\n$pad]") { "$inner${toJson(it, indent + 1)}" }
    else -> jsonString(value.toString())
  }
}

private fun jsonString(s: String): String {
  val sb = StringBuilder("\"")
  for (c in s) {
    when (c) {
      '"' -> sb.append("\\\"")
      '\\' -> sb.append("\\\\")
      '\n' -> sb.append("\\n")
      '\r' -> sb.append("\\r")
      '\t' -> sb.append("\\t")
      else -> if (c < ' ') sb.append(String.format("\\u%04x", c.code)) else sb.append(c)
    }
  }
  return sb.append('"').toString()
}
