package com.salad

import java.io.File
import java.io.IOException
import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.fileSize
import kotlin.io.path.isDirectory

enum class SizeUnit(val bytes: Long) {
  B(1),
  KB(1_000L),
  MB(1_000_000L),
  GB(1_000_000_000L),
  TB(1_000_000_000_000L)
}

data class FileSize(val amount: Double, val unit: SizeUnit) : Comparable<FileSize> {

  // Convert to specified unit
  fun to(target: SizeUnit): FileSize =
    FileSize(amount * unit.bytes / target.bytes, target)

  // Convert to greater unit
  fun toGreater(): FileSize =
    when (unit) {
      SizeUnit.B -> this.to(SizeUnit.KB)
      SizeUnit.KB -> this.to(SizeUnit.MB)
      SizeUnit.MB -> this.to(SizeUnit.GB)
      SizeUnit.GB -> this.to(SizeUnit.TB)
      SizeUnit.TB -> this
    }

  // Convert to lesser unit
  fun toLesser(): FileSize =
    when (unit) {
      SizeUnit.B -> this
      SizeUnit.KB -> this.to(SizeUnit.B)
      SizeUnit.MB -> this.to(SizeUnit.KB)
      SizeUnit.GB -> this.to(SizeUnit.MB)
      SizeUnit.TB -> this.to(SizeUnit.GB)
    }

  fun toHumanReadableString(): String {
    return toHumanReadable().toString()
  }

  fun toHumanReadable(): FileSize {
    var file = this

    while (file.amount >= 1000 && file.unit != SizeUnit.TB) file = file.toGreater()
    while (file.amount <= 0.1 && file.unit != SizeUnit.B) file = file.toLesser()

    return file
  }

  // Size expressed in plain bytes, used as the common ground for operators
  private val totalBytes: Double get() = amount * unit.bytes

  // Result keeps the unit of the left operand
  operator fun plus(other: FileSize): FileSize =
    FileSize(amount + other.to(unit).amount, unit)

  operator fun minus(other: FileSize): FileSize =
    FileSize(amount - other.to(unit).amount, unit)

  operator fun times(factor: Number): FileSize =
    FileSize(amount * factor.toDouble(), unit)

  operator fun div(divisor: Number): FileSize =
    FileSize(amount / divisor.toDouble(), unit)

  // Size / size gives a unitless ratio, e.g. 1.gb / 250.mb == 4.0
  operator fun div(other: FileSize): Double =
    totalBytes / other.totalBytes

  // Enables <, >, <=, >= across units, e.g. 1.mb > 999.kb
  override fun compareTo(other: FileSize): Int =
    totalBytes.compareTo(other.totalBytes)

  override fun toString() = String.format("%.2f %s", amount, unit.name)
}

val Number.b get() = FileSize(toDouble(), SizeUnit.B)
val Number.kb get() = FileSize(toDouble(), SizeUnit.KB)
val Number.mb get() = FileSize(toDouble(), SizeUnit.MB)
val Number.gb get() = FileSize(toDouble(), SizeUnit.GB)
val Number.tb get() = FileSize(toDouble(), SizeUnit.TB)
val String.fileSize: FileSize
  get() {
    val s = trim()
    val number = s.takeWhile { it.isDigit() || it == '.' }
    // No unit given (e.g. "5") defaults to MB, matching the --min-size help text
    val unitText = s.drop(number.length).trim().ifEmpty { "MB" }

    val value = number.toDoubleOrNull()
      ?: throw IllegalArgumentException("Invalid file size: '$this'")

    // Accepts "MB", "mb", and the short form "M" (also K, G, T). "B" matches directly.
    val unit = SizeUnit.entries.firstOrNull {
      it.name.equals(unitText, ignoreCase = true) ||
        it.name.equals(unitText + "B", ignoreCase = true)
    } ?: throw IllegalArgumentException("Unknown unit: '$unitText'")

    return FileSize(value, unit)
  }

sealed interface KduEntry {
  val path: Path
  val size: FileSize
}

data class KduFile(override val path: Path, override val size: FileSize) : KduEntry

data class KduDirectory(
  override val path: Path,
  override val size: FileSize,
  val childDirectories: HashMap<Path, KduDirectory> = HashMap(),
  val childFiles: MutableList<KduFile> = mutableListOf()
) : KduEntry {

  fun getTop(count: Int): List<KduEntry> =
    (childFiles + childDirectories.values)
      .sortedByDescending { it.size }
      .take(count)

  // TODO: rework this to multi-threaded model
  companion object {
    fun sumContents(directory: File, minIncludeSize: FileSize): KduDirectory {
      if (!directory.isDirectory) return KduDirectory(Path(directory.path), 0.b)

      val entries = directory.listFiles()
        ?: throw IOException("Could not list contents of ${directory.path}")

      val dirChildren = HashMap<Path, KduDirectory>()
      val fileChildren = mutableListOf<KduFile>()
      var totalSize = 0.b

      for (entry in entries) {
        val path = entry.toPath()

        if (entry.isDirectory) {
          // TODO: optimize this branch after multi-threading is implemented
          val dir = sumContents(entry, minIncludeSize)
          totalSize += dir.size
          if (dir.size >= minIncludeSize) dirChildren[path] = dir
        } else {
          val size = FileSize(path.fileSize().toDouble(), SizeUnit.B).toHumanReadable()
          totalSize += size
          if (size >= minIncludeSize) fileChildren += KduFile(path, size)
        }
      }

      return KduDirectory(Path(directory.path), totalSize, dirChildren, fileChildren)
    }
  }
}
