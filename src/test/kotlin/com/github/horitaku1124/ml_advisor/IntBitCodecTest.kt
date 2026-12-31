package com.github.horitaku1124.ml_advisor

import com.github.horitaku1124.blog_manager.util.IntBitCodec
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.util.Base64
import kotlin.random.Random

class IntBitCodecTest {
  @Test
  fun packsFromLeftAcrossByteBoundaries() {
    // 101 010 111 -> 10101011 1(0000000)
    assertArrayEquals(byteArrayOf(0xAB.toByte(), 0x80.toByte()), IntBitCodec(3).encode(listOf(5, 2, 7)))
    assertArrayEquals(
      byteArrayOf(0xAB.toByte(), 0xC1.toByte(), 0x23),
      IntBitCodec(12).encode(listOf(0xABC, 0x123))
    )
  }

  @Test
  fun sixBitsMatchesBase64() {
    val alphabet = ('A'..'Z') + ('a'..'z') + ('0'..'9') + '+' + '/'
    val values = "TWFuTWE".map { alphabet.indexOf(it) }
    assertArrayEquals(Base64.getDecoder().decode("TWFuTWE="), IntBitCodec(6).encode(values).copyOf(5))
  }

  @Test
  fun restoresValuesForEveryBitSize() {
    val random = Random(1)
    for (n in 1..32) {
      val codec = IntBitCodec(n)
      for (count in 0..20) {
        val values = List(count) { if (n == 32) random.nextInt() else random.nextLong(1L shl n).toInt() }
        val bytes = codec.encode(values)
        assertEquals((count * n + 7) / 8, bytes.size)
        assertEquals(values, codec.decode(bytes, count))
      }
      val edges = listOf(0, (-1 ushr (32 - n)), 0)
      assertEquals(edges, codec.decode(codec.encode(edges), 3))
    }
  }

  @Test
  fun doesNotConfusePaddingWithZeroValues() {
    val codec = IntBitCodec(3)
    assertEquals(listOf(5), codec.decode(codec.encode(listOf(5)), 1))
    assertEquals(listOf(5, 0), codec.decode(codec.encode(listOf(5, 0)), 2))
  }

  @Test
  fun dropsUpperBitsWhenOutOfRange() {
    val codec = IntBitCodec(12)
    assertEquals(listOf(0, 1, 4095), codec.decode(codec.encode(listOf(4096, 4097, -1)), 3))
  }

  @Test
  fun rejectsInvalidArguments() {
    assertThrows(IllegalArgumentException::class.java) { IntBitCodec(0) }
    assertThrows(IllegalArgumentException::class.java) { IntBitCodec(33) }
    assertThrows(IllegalArgumentException::class.java) { IntBitCodec(12).decode(ByteArray(3), 3) }
    assertThrows(IllegalArgumentException::class.java) { IntBitCodec(12).decode(ByteArray(0), -1) }
  }

  @Test
  fun calculatesRequiredBitSize() {
    val expected = mapOf(0 to 1, 1 to 1, 2 to 2, 255 to 8, 256 to 9, 4095 to 12, 4096 to 13, -1 to 32)
    expected.forEach { (value, size) -> assertEquals(size, IntBitCodec.requiredBitSize(value)) }
  }
}
