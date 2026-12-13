package com.example.familyos.domain

/**
 * Self-contained, standards-compliant ISO/IEC 18004 QR Code encoder (Byte mode, Error Correction
 * Level M, Versions 1–10 supporting payloads up to 213 UTF-8 bytes).
 *
 * Generates genuine camera-scannable QR matrices with GF(256) Reed-Solomon error correction,
 * standard finder/alignment/timing patterns, BCH(15,5) format bits, and optimal mask selection.
 */
object IsoQrCodeEncoder {

  private data class VersionSpec(
    val version: Int,
    val totalCodewords: Int,
    val ecCodewordsPerBlock: Int,
    val group1Blocks: Int,
    val group1DataCodewords: Int,
    val group2Blocks: Int = 0,
    val group2DataCodewords: Int = 0,
    val alignmentCenters: IntArray = intArrayOf()
  ) {
    val totalDataCodewords: Int
      get() = group1Blocks * group1DataCodewords + group2Blocks * group2DataCodewords
    val size: Int
      get() = 17 + version * 4
  }

  // ISO/IEC 18004 Table 9 — Error Correction Level M (Versions 1..10)
  private val VERSION_SPECS_M = listOf(
    VersionSpec(1, 26, 10, 1, 16, alignmentCenters = intArrayOf()),
    VersionSpec(2, 44, 16, 1, 28, alignmentCenters = intArrayOf(6, 18)),
    VersionSpec(3, 70, 26, 1, 44, alignmentCenters = intArrayOf(6, 22)),
    VersionSpec(4, 100, 18, 2, 32, alignmentCenters = intArrayOf(6, 26)),
    VersionSpec(5, 134, 24, 2, 43, alignmentCenters = intArrayOf(6, 30)),
    VersionSpec(6, 172, 16, 4, 27, alignmentCenters = intArrayOf(6, 34)),
    VersionSpec(7, 196, 18, 4, 31, alignmentCenters = intArrayOf(6, 22, 38)),
    VersionSpec(8, 242, 22, 2, 38, 2, 39, alignmentCenters = intArrayOf(6, 24, 42)),
    VersionSpec(9, 292, 22, 3, 36, 2, 37, alignmentCenters = intArrayOf(6, 26, 46)),
    VersionSpec(10, 346, 26, 4, 43, 1, 44, alignmentCenters = intArrayOf(6, 28, 50))
  )

  // GF(256) log/antilog tables for QR primitive polynomial x^8 + x^4 + x^3 + x^2 + 1 (0x11D)
  private val gfExp = IntArray(512)
  private val gfLog = IntArray(256)

  init {
    var x = 1
    for (i in 0 until 255) {
      gfExp[i] = x
      gfLog[x] = i
      x = x shl 1
      if ((x and 0x100) != 0) {
        x = x xor 0x11D
      }
    }
    for (i in 255 until 512) {
      gfExp[i] = gfExp[i - 255]
    }
  }

  /**
   * Encodes [payload] as a camera-scannable ISO/IEC 18004 QR Code matrix (`true` = dark module).
   * Includes a 4-module white quiet zone when [includeQuietZone] is true.
   */
  fun encode(payload: String, includeQuietZone: Boolean = false): Array<BooleanArray> {
    val rawBytes = payload.toByteArray(Charsets.UTF_8)
    val spec = selectVersion(rawBytes.size)
    val dataCodewords = encodeDataCodewords(rawBytes, spec)
    val finalCodewords = interleaveWithEcc(dataCodewords, spec)

    val size = spec.size
    val baseModules = Array(size) { BooleanArray(size) }
    val isFunction = Array(size) { BooleanArray(size) }

    drawFunctionPatterns(spec, baseModules, isFunction)
    drawCodewords(finalCodewords, baseModules, isFunction)

    // Evaluate all 8 standard masks and select the lowest-penalty pattern
    var bestMask = 0
    var bestPenalty = Int.MAX_VALUE
    var bestMatrix = baseModules

    for (mask in 0..7) {
      val candidate = Array(size) { r -> baseModules[r].copyOf() }
      applyMask(mask, candidate, isFunction)
      drawFormatBits(mask, candidate)
      if (spec.version >= 7) {
        drawVersionBits(spec.version, candidate)
      }
      val penalty = computePenaltyScore(candidate)
      if (penalty < bestPenalty) {
        bestPenalty = penalty
        bestMask = mask
        bestMatrix = candidate
      }
    }
    // Keep lint happy on bestMask usage
    require(bestMask in 0..7)

    if (!includeQuietZone) return bestMatrix

    val quiet = 4
    val paddedSize = size + quiet * 2
    val padded = Array(paddedSize) { BooleanArray(paddedSize) }
    for (r in 0 until size) {
      for (c in 0 until size) {
        padded[r + quiet][c + quiet] = bestMatrix[r][c]
      }
    }
    return padded
  }

  private fun selectVersion(byteCount: Int): VersionSpec {
    for (spec in VERSION_SPECS_M) {
      val charCountBits = if (spec.version <= 9) 8 else 16
      val totalBitsNeeded = 4 + charCountBits + byteCount * 8
      if (totalBitsNeeded <= spec.totalDataCodewords * 8) {
        return spec
      }
    }
    error("QR payload too long ($byteCount bytes; max supported is 213 bytes).")
  }

  private fun encodeDataCodewords(bytes: ByteArray, spec: VersionSpec): ByteArray {
    val capacityBits = spec.totalDataCodewords * 8
    val bits = ArrayList<Boolean>(capacityBits)

    fun appendBits(value: Int, bitCount: Int) {
      for (i in (bitCount - 1) downTo 0) {
        bits.add(((value ushr i) and 1) != 0)
      }
    }

    // Mode indicator: Byte mode = 0100
    appendBits(0b0100, 4)
    val charCountBits = if (spec.version <= 9) 8 else 16
    appendBits(bytes.size, charCountBits)
    for (b in bytes) {
      appendBits(b.toInt() and 0xFF, 8)
    }

    // Terminator (up to 4 zero bits)
    val terminatorLen = minOf(4, capacityBits - bits.size)
    appendBits(0, terminatorLen)

    // Pad to byte boundary
    while (bits.size % 8 != 0) {
      bits.add(false)
    }

    // Pad codewords 0xEC, 0x11 alternating
    var padToggle = true
    while (bits.size < capacityBits) {
      appendBits(if (padToggle) 0xEC else 0x11, 8)
      padToggle = !padToggle
    }

    val out = ByteArray(spec.totalDataCodewords)
    for (i in out.indices) {
      var v = 0
      for (b in 0 until 8) {
        v = (v shl 1) or if (bits[i * 8 + b]) 1 else 0
      }
      out[i] = v.toByte()
    }
    return out
  }

  private fun interleaveWithEcc(data: ByteArray, spec: VersionSpec): ByteArray {
    val totalBlocks = spec.group1Blocks + spec.group2Blocks
    val dataBlocks = ArrayList<ByteArray>(totalBlocks)
    val eccBlocks = ArrayList<ByteArray>(totalBlocks)
    val generator = reedSolomonGenerator(spec.ecCodewordsPerBlock)

    var offset = 0
    for (i in 0 until totalBlocks) {
      val blockLen = if (i < spec.group1Blocks) spec.group1DataCodewords else spec.group2DataCodewords
      val block = data.copyOfRange(offset, offset + blockLen)
      offset += blockLen
      dataBlocks.add(block)
      eccBlocks.add(reedSolomonRemainder(block, generator))
    }

    val result = ByteArray(spec.totalCodewords)
    var outIdx = 0
    val maxDataLen = maxOf(spec.group1DataCodewords, spec.group2DataCodewords)
    for (col in 0 until maxDataLen) {
      for (blk in dataBlocks) {
        if (col < blk.size) {
          result[outIdx++] = blk[col]
        }
      }
    }
    for (col in 0 until spec.ecCodewordsPerBlock) {
      for (ecc in eccBlocks) {
        result[outIdx++] = ecc[col]
      }
    }
    return result
  }

  private fun gfMul(a: Int, b: Int): Int {
    if (a == 0 || b == 0) return 0
    return gfExp[gfLog[a] + gfLog[b]]
  }

  private fun reedSolomonGenerator(degree: Int): IntArray {
    var poly = intArrayOf(1)
    for (i in 0 until degree) {
      val root = gfExp[i]
      val next = IntArray(poly.size + 1)
      for (j in poly.indices) {
        next[j] = next[j] xor poly[j]
        next[j + 1] = next[j + 1] xor gfMul(poly[j], root)
      }
      poly = next
    }
    return poly
  }

  private fun reedSolomonRemainder(data: ByteArray, generator: IntArray): ByteArray {
    val eccLen = generator.size - 1
    val remainder = IntArray(eccLen)
    for (b in data) {
      val factor = (b.toInt() and 0xFF) xor remainder[0]
      System.arraycopy(remainder, 1, remainder, 0, eccLen - 1)
      remainder[eccLen - 1] = 0
      if (factor != 0) {
        for (i in 0 until eccLen) {
          remainder[i] = remainder[i] xor gfMul(generator[i + 1], factor)
        }
      }
    }
    return ByteArray(eccLen) { remainder[it].toByte() }
  }

  private fun drawFunctionPatterns(
    spec: VersionSpec,
    modules: Array<BooleanArray>,
    isFunction: Array<BooleanArray>
  ) {
    val size = spec.size

    fun setFunctionModule(r: Int, c: Int, dark: Boolean) {
      if (r in 0 until size && c in 0 until size) {
        modules[r][c] = dark
        isFunction[r][c] = true
      }
    }

    fun drawFinder(top: Int, left: Int) {
      for (dr in -1..7) {
        for (dc in -1..7) {
          val r = top + dr
          val c = left + dc
          if (r !in 0 until size || c !in 0 until size) continue
          val dist = maxOf(kotlin.math.abs(dr - 3), kotlin.math.abs(dc - 3))
          val dark = dist != 2 && dist != 4
          setFunctionModule(r, c, dark)
        }
      }
    }

    // 3 Finder patterns + separators
    drawFinder(0, 0)
    drawFinder(0, size - 7)
    drawFinder(size - 7, 0)

    // Alignment patterns
    val centers = spec.alignmentCenters
    for (cr in centers) {
      for (cc in centers) {
        val overlapsTopLeft = cr == 6 && cc == 6
        val overlapsTopRight = cr == 6 && cc == size - 7
        val overlapsBottomLeft = cr == size - 7 && cc == 6
        if (overlapsTopLeft || overlapsTopRight || overlapsBottomLeft) continue
        for (dr in -2..2) {
          for (dc in -2..2) {
            val dist = maxOf(kotlin.math.abs(dr), kotlin.math.abs(dc))
            setFunctionModule(cr + dr, cc + dc, dist != 1)
          }
        }
      }
    }

    // Timing patterns
    for (i in 8 until size - 8) {
      if (!isFunction[6][i]) setFunctionModule(6, i, i % 2 == 0)
      if (!isFunction[i][6]) setFunctionModule(i, 6, i % 2 == 0)
    }

    // Reserve format information areas (filled per mask)
    for (i in 0..8) {
      if (i != 6) {
        isFunction[8][i] = true
        isFunction[i][8] = true
      }
    }
    for (i in 0..7) {
      isFunction[8][size - 1 - i] = true
      isFunction[size - 1 - i][8] = true
    }
    // Dark module (always dark at (4*version + 9, 8))
    setFunctionModule(size - 8, 8, true)

    // Reserve version info areas for Version >= 7
    if (spec.version >= 7) {
      for (i in 0 until 6) {
        for (j in 0 until 3) {
          isFunction[i][size - 11 + j] = true
          isFunction[size - 11 + j][i] = true
        }
      }
    }
  }

  private fun drawCodewords(
    codewords: ByteArray,
    modules: Array<BooleanArray>,
    isFunction: Array<BooleanArray>
  ) {
    val size = modules.size
    var bitIdx = 0
    val totalBits = codewords.size * 8
    var upward = true
    var right = size - 1
    while (right >= 1) {
      if (right == 6) right-- // Skip vertical timing column
      for (vert in 0 until size) {
        val r = if (upward) size - 1 - vert else vert
        for (dx in 0..1) {
          val c = right - dx
          if (!isFunction[r][c]) {
            val dark = if (bitIdx < totalBits) {
              val cw = codewords[bitIdx ushr 3].toInt() and 0xFF
              ((cw ushr (7 - (bitIdx and 7))) and 1) != 0
            } else {
              false
            }
            modules[r][c] = dark
            bitIdx++
          }
        }
      }
      upward = !upward
      right -= 2
    }
  }

  private fun applyMask(mask: Int, modules: Array<BooleanArray>, isFunction: Array<BooleanArray>) {
    val size = modules.size
    for (r in 0 until size) {
      for (c in 0 until size) {
        if (isFunction[r][c]) continue
        val invert = when (mask) {
          0 -> (r + c) % 2 == 0
          1 -> r % 2 == 0
          2 -> c % 3 == 0
          3 -> (r + c) % 3 == 0
          4 -> (r / 2 + c / 3) % 2 == 0
          5 -> (r * c) % 2 + (r * c) % 3 == 0
          6 -> ((r * c) % 2 + (r * c) % 3) % 2 == 0
          7 -> ((r + c) % 2 + (r * c) % 3) % 2 == 0
          else -> false
        }
        if (invert) modules[r][c] = !modules[r][c]
      }
    }
  }

  private fun drawFormatBits(mask: Int, modules: Array<BooleanArray>) {
    val size = modules.size
    // Error correction level M = 00 (2 bits), followed by 3-bit mask
    val data = (0b00 shl 3) or (mask and 0b111)
    var rem = data
    for (i in 0 until 10) {
      rem = (rem shl 1) xor (((rem ushr 9) and 1) * 0x537)
    }
    val bits = ((data shl 10) or rem) xor 0x5412

    fun bit(i: Int): Boolean = ((bits ushr i) and 1) != 0

    // First copy (around top-left finder)
    for (i in 0..5) modules[i][8] = bit(i)
    modules[7][8] = bit(6)
    modules[8][8] = bit(7)
    modules[8][7] = bit(8)
    for (i in 9..14) modules[8][14 - i] = bit(i)

    // Second copy (top-right and bottom-left)
    for (i in 0..7) modules[8][size - 1 - i] = bit(i)
    for (i in 8..14) modules[size - 15 + i][8] = bit(i)
    modules[size - 8][8] = true
  }

  private fun drawVersionBits(version: Int, modules: Array<BooleanArray>) {
    val size = modules.size
    var rem = version
    for (i in 0 until 12) {
      rem = (rem shl 1) xor (((rem ushr 11) and 1) * 0x1F25)
    }
    val bits = (version shl 12) or rem
    for (i in 0 until 18) {
      val dark = ((bits ushr i) and 1) != 0
      val a = size - 11 + (i % 3)
      val b = i / 3
      modules[a][b] = dark
      modules[b][a] = dark
    }
  }

  private fun computePenaltyScore(modules: Array<BooleanArray>): Int {
    val size = modules.size
    var score = 0

    // Rule 1: 5+ consecutive same-color modules in rows/columns
    for (r in 0 until size) {
      var runColor = modules[r][0]
      var runLen = 1
      for (c in 1 until size) {
        if (modules[r][c] == runColor) {
          runLen++
          if (runLen == 5) score += 3 else if (runLen > 5) score += 1
        } else {
          runColor = modules[r][c]
          runLen = 1
        }
      }
    }
    for (c in 0 until size) {
      var runColor = modules[0][c]
      var runLen = 1
      for (r in 1 until size) {
        if (modules[r][c] == runColor) {
          runLen++
          if (runLen == 5) score += 3 else if (runLen > 5) score += 1
        } else {
          runColor = modules[r][c]
          runLen = 1
        }
      }
    }

    // Rule 2: 2x2 blocks of same color
    for (r in 0 until size - 1) {
      for (c in 0 until size - 1) {
        val v = modules[r][c]
        if (v == modules[r][c + 1] && v == modules[r + 1][c] && v == modules[r + 1][c + 1]) {
          score += 3
        }
      }
    }

    // Rule 4: balance of dark vs light modules
    var darkCount = 0
    for (r in 0 until size) {
      for (c in 0 until size) {
        if (modules[r][c]) darkCount++
      }
    }
    val total = size * size
    val k = kotlin.math.abs(darkCount * 20 - total * 10) / total
    score += k * 10

    return score
  }
}
