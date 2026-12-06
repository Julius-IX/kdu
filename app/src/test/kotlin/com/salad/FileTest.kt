package com.salad

import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.jupiter.api.Timeout
import java.util.concurrent.TimeUnit

class FileSizeTest {

  private fun assertSize(expectedAmount: Double, expectedUnit: SizeUnit, actual: FileSize) {
    assertEquals(expectedUnit, actual.unit)
    assertEquals(expectedAmount, actual.amount, 1e-9)
  }

  // Parses the result so floating point noise (e.g. 50.00000000000001) doesn't break string comparison
  private fun assertHuman(expectedAmount: Double, expectedUnit: SizeUnit, actual: String) {
    val (amount, unit) = actual.split(" ")
    assertEquals(expectedUnit.name, unit)
    assertEquals(expectedAmount, amount.toDouble(), 1e-9)
  }

  // SECTION: Number.kb / mb / gb / tb constructors

  @Test
  fun `extension properties create the right unit`() {
    assertSize(5.0, SizeUnit.KB, 5.kb)
    assertSize(5.0, SizeUnit.MB, 5.mb)
    assertSize(5.0, SizeUnit.GB, 5.gb)
    assertSize(5.0, SizeUnit.TB, 5.tb)
  }

  @Test
  fun `extension properties accept decimals`() {
    assertSize(1.5, SizeUnit.GB, 1.5.gb)
  }

  // SECTION: to() converting between arbitrary units

  @Test
  fun `to converts to a smaller unit`() {
    assertSize(1000.0, SizeUnit.KB, 1.mb.to(SizeUnit.KB))
    assertSize(1_000_000.0, SizeUnit.B, 1.mb.to(SizeUnit.B))
  }

  @Test
  fun `to converts to a larger unit`() {
    assertSize(1.5, SizeUnit.MB, 1500.kb.to(SizeUnit.MB))
    assertSize(0.001, SizeUnit.TB, 1.gb.to(SizeUnit.TB))
  }

  @Test
  fun `to same unit returns same amount`() {
    assertSize(42.0, SizeUnit.MB, 42.mb.to(SizeUnit.MB))
  }

  @Test
  fun `to round trips`() {
    assertSize(3.0, SizeUnit.GB, 3.gb.to(SizeUnit.KB).to(SizeUnit.GB))
  }

  @Test
  fun `to handles zero`() {
    assertSize(0.0, SizeUnit.B, 0.mb.to(SizeUnit.B))
  }

  // SECTION: toGreater() stepping up one unit

  @Test
  fun `toGreater moves up one unit`() {
    assertSize(2.0, SizeUnit.KB, FileSize(2000.0, SizeUnit.B).toGreater())
    assertSize(2.0, SizeUnit.MB, 2000.kb.toGreater())
    assertSize(2.0, SizeUnit.GB, 2000.mb.toGreater())
    assertSize(2.0, SizeUnit.TB, 2000.gb.toGreater())
  }

  @Test
  fun `toGreater on TB is a no-op`() {
    assertSize(5.0, SizeUnit.TB, 5.tb.toGreater())
  }

  // SECTION: toLesser() stepping down one unit

  @Test
  fun `toLesser moves down one unit`() {
    assertSize(1000.0, SizeUnit.B, 1.kb.toLesser())
    assertSize(1000.0, SizeUnit.KB, 1.mb.toLesser())
    assertSize(1000.0, SizeUnit.MB, 1.gb.toLesser())
    assertSize(1000.0, SizeUnit.GB, 1.tb.toLesser())
  }

  @Test
  fun `toLesser on B is a no-op`() {
    assertSize(5.0, SizeUnit.B, FileSize(5.0, SizeUnit.B).toLesser())
  }

  // SECTION: toHumanReadable() auto-scaling to a sensible unit

  @Test
  @Timeout(value = 1, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
  fun `toHumanReadable leaves reasonable values alone`() {
    assertHuman(500.0, SizeUnit.KB, 500.kb.toHumanReadable())
    assertHuman(1.0, SizeUnit.MB, 1.mb.toHumanReadable())
    assertHuman(0.5, SizeUnit.MB, 0.5.mb.toHumanReadable())
  }

  @Test
  @Timeout(value = 1, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
  fun `toHumanReadable scales up large values`() {
    assertHuman(1.5, SizeUnit.MB, 1500.kb.toHumanReadable())
    assertHuman(1.5, SizeUnit.KB, FileSize(1500.0, SizeUnit.B).toHumanReadable())
  }

  @Test
  @Timeout(value = 1, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
  fun `toHumanReadable scales up across multiple units`() {
    assertHuman(2.0, SizeUnit.GB, 2_000_000.kb.toHumanReadable())
    assertHuman(3.0, SizeUnit.TB, 3_000_000_000.kb.toHumanReadable())
  }

  @Test
  @Timeout(value = 1, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
  fun `toHumanReadable scales down small values`() {
    assertHuman(50.0, SizeUnit.KB, 0.05.mb.toHumanReadable())
    assertHuman(20.0, SizeUnit.MB, 0.02.gb.toHumanReadable())
  }

  @Test
  @Timeout(value = 1, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
  fun `toHumanReadable stops at TB`() {
    assertHuman(5000.0, SizeUnit.TB, 5000.tb.toHumanReadable())
  }

  @Test
  @Timeout(value = 1, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
  fun `toHumanReadable stops at B`() {
    assertHuman(0.0, SizeUnit.B, 0.kb.toHumanReadable())
    assertHuman(0.05, SizeUnit.B, FileSize(0.05, SizeUnit.B).toHumanReadable())
  }

  @Test
  @Timeout(value = 1, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
  fun `toHumanReadable scales up at exactly 1000`() {
    assertHuman(1.0, SizeUnit.MB, 1000.kb.toHumanReadable())
  }

  @Test
  @Timeout(value = 1, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
  fun `toHumanReadable does not scale up just below 1000`() {
    assertHuman(999.0, SizeUnit.KB, 999.kb.toHumanReadable())
  }

  @Test
  @Timeout(value = 1, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
  fun `toHumanReadable scales down at exactly 0_1`() {
    assertHuman(100.0, SizeUnit.KB, 0.1.mb.toHumanReadable())
  }

  @Test
  @Timeout(value = 1, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
  fun `toHumanReadable does not scale down just above 0_1`() {
    assertHuman(0.11, SizeUnit.MB, 0.11.mb.toHumanReadable())
  }

  // SECTION: toString() formatting

  @Test
  fun `toString formats amount and unit name`() {
    assertEquals("1.5 GB", 1.5.gb.toString())
    assertEquals("10.0 B", FileSize(10.0, SizeUnit.B).toString())
  }
}
