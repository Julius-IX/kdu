package com.salad

enum class SizeUnit(val bytes: Long) {
  KB(1_000L),
  MB(1_000_000L),
  GB(1_000_000_000L),
  TB(1_000_000_000_000L)
}

data class FileSize(val amount: Double, val unit: SizeUnit) {

  fun to(target: SizeUnit): FileSize =
    FileSize(amount * unit.bytes / target.bytes, target)

  override fun toString() = "$amount ${unit.name}"
}

val Number.kb get() = FileSize(toDouble(), SizeUnit.KB)
val Number.mb get() = FileSize(toDouble(), SizeUnit.MB)
val Number.gb get() = FileSize(toDouble(), SizeUnit.GB)
val Number.tb get() = FileSize(toDouble(), SizeUnit.TB)
