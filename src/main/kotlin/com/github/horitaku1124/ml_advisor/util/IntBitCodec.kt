package com.github.horitaku1124.blog_manager.util

/**
 * Intを下位Nビットに切り詰め、バイト境界をまたいで左詰めしたバイト配列に変換する
 *
 * BASE64が6ビット単位で区切るのと同じ並びで、最後のバイトの余りは0で埋める。
 * Nビットに収まらない値は上位ビットが失われ、元の値には戻らない。
 * デコード結果は符号なしとして扱うので、元に戻せるのは 0 以上 2^N 未満の値。
 * N=32 の場合は負数を含むすべてのIntを元に戻せる。
 */
class IntBitCodec(val bitSize: Int) {
  init {
    require(bitSize in 1..Int.SIZE_BITS) { "bitSize must be 1 to 32: $bitSize" }
  }

  private val mask = (1L shl bitSize) - 1

  fun encode(values: List<Int>): ByteArray {
    val bytes = ByteArray(byteLength(values.size))
    var pos = 0
    var pending = 0L
    var pendingBits = 0
    for (value in values) {
      pending = (pending shl bitSize) or (value.toLong() and mask)
      pendingBits += bitSize
      while (pendingBits >= 8) {
        pendingBits -= 8
        bytes[pos++] = (pending ushr pendingBits).toByte()
      }
    }
    if (pendingBits > 0) {
      bytes[pos] = (pending shl (8 - pendingBits)).toByte()
    }
    return bytes
  }

  /**
   * @param count エンコードした値の個数。末尾の0埋めと値の0は区別できないため、呼び出し側で指定する
   */
  fun decode(bytes: ByteArray, count: Int): List<Int> {
    require(count >= 0) { "count must not be negative: $count" }
    require(bytes.size == byteLength(count)) {
      "$count values need ${byteLength(count)} bytes: ${bytes.size}"
    }
    var pos = 0
    var pending = 0L
    var pendingBits = 0
    return List(count) {
      while (pendingBits < bitSize) {
        pending = (pending shl 8) or (bytes[pos++].toLong() and 0xFF)
        pendingBits += 8
      }
      pendingBits -= bitSize
      ((pending ushr pendingBits) and mask).toInt()
    }
  }

  private fun byteLength(count: Int): Int = Math.toIntExact((count.toLong() * bitSize + 7) / 8)

  companion object {
    /**
     * 値を切り詰めずに表せる最小のビット数
     */
    fun requiredBitSize(maxValue: Int): Int =
      maxOf(1, Int.SIZE_BITS - maxValue.countLeadingZeroBits())
  }
}
