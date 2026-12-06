package com.salad

enum class SizeUnit(val bytes: Long) {
  B(1),
  KB(1_000L),
  MB(1_000_000L),
  GB(1_000_000_000L),
  TB(1_000_000_000_000L)
}

data class FileSize(val amount: Double, val unit: SizeUnit) {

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

  fun toHumanReadable(): String {
    var file = this

    while (file.amount >= 1000 && file.unit != SizeUnit.TB) file = file.toGreater()
    while (file.amount <= 0.1 && file.unit != SizeUnit.B) file = file.toLesser()

    return file.toString()
  }

  override fun toString() = "$amount ${unit.name}"
}

val Number.kb get() = FileSize(toDouble(), SizeUnit.KB)
val Number.mb get() = FileSize(toDouble(), SizeUnit.MB)
val Number.gb get() = FileSize(toDouble(), SizeUnit.GB)
val Number.tb get() = FileSize(toDouble(), SizeUnit.TB)
