package com.example.core.wallet

/**
 * Pure Kotlin ISO/IEC 18004 QR Code matrix generator (Versions 1..10, Error Correction L, Byte Mode).
 * Produces a boolean module grid for crisp Jetpack Compose Canvas rendering with zero external dependencies.
 */
object QrMatrixGenerator {

    data class QrMatrix(
        val size: Int,
        val modules: BooleanArray
    ) {
        fun isDark(row: Int, col: Int): Boolean = modules[row * size + col]
    }

    private data class VersionSpec(
        val version: Int,
        val totalCodewords: Int,
        val ecCodewordsPerBlock: Int,
        val blockGroups: List<Pair<Int, Int>>, // (numBlocks, dataCodewordsPerBlock)
        val alignmentCenters: IntArray
    ) {
        val totalDataCodewords: Int
            get() = blockGroups.sumOf { it.first * it.second }
    }

    // ECC Level L specifications for Versions 1..10
    private val VERSION_SPECS = listOf(
        VersionSpec(1, 26, 7, listOf(1 to 19), intArrayOf()),
        VersionSpec(2, 44, 10, listOf(1 to 34), intArrayOf(6, 18)),
        VersionSpec(3, 70, 15, listOf(1 to 55), intArrayOf(6, 22)),
        VersionSpec(4, 100, 20, listOf(1 to 80), intArrayOf(6, 26)),
        VersionSpec(5, 134, 26, listOf(1 to 108), intArrayOf(6, 30)),
        VersionSpec(6, 172, 18, listOf(2 to 68), intArrayOf(6, 34)),
        VersionSpec(7, 196, 20, listOf(2 to 78), intArrayOf(6, 22, 38)),
        VersionSpec(8, 242, 24, listOf(2 to 97), intArrayOf(6, 24, 42)),
        VersionSpec(9, 292, 30, listOf(2 to 116), intArrayOf(6, 26, 46)),
        VersionSpec(10, 346, 18, listOf(2 to 68, 2 to 69), intArrayOf(6, 28, 50))
    )

    private val GF_EXP = IntArray(512)
    private val GF_LOG = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            GF_EXP[i] = x
            GF_LOG[x] = i
            x = x shl 1
            if ((x and 0x100) != 0) {
                x = x xor 0x11D
            }
        }
        for (i in 255 until 512) {
            GF_EXP[i] = GF_EXP[i - 255]
        }
    }

    fun encode(text: String): QrMatrix {
        val bytes = text.toByteArray(Charsets.UTF_8)
        val spec = VERSION_SPECS.firstOrNull { v ->
            val charCountBits = if (v.version <= 9) 8 else 16
            val neededBits = 4 + charCountBits + bytes.size * 8
            neededBits <= v.totalDataCodewords * 8
        } ?: throw IllegalArgumentException("Payload too long for QR matrix (${bytes.size} bytes)")

        val dataCodewords = buildDataCodewords(bytes, spec)
        val interleaved = interleaveWithEc(dataCodewords, spec)
        val size = spec.version * 4 + 17

        val baseModules = BooleanArray(size * size)
        val isFunction = BooleanArray(size * size)

        placeFinderPattern(baseModules, isFunction, size, 0, 0)
        placeFinderPattern(baseModules, isFunction, size, 0, size - 7)
        placeFinderPattern(baseModules, isFunction, size, size - 7, 0)
        placeTimingPatterns(baseModules, isFunction, size)
        placeAlignmentPatterns(baseModules, isFunction, size, spec.alignmentCenters)

        // Dark module
        setFunc(baseModules, isFunction, size, 4 * spec.version + 9, 8, true)

        // Reserve format info bits
        for (i in 0..8) {
            if (i != 6) {
                isFunction[8 * size + i] = true
                isFunction[i * size + 8] = true
            }
        }
        for (i in 0 until 8) {
            isFunction[8 * size + (size - 1 - i)] = true
        }
        for (i in 0 until 7) {
            isFunction[(size - 1 - i) * size + 8] = true
        }

        // Reserve version info if version >= 7
        if (spec.version >= 7) {
            val verBits = computeVersionBits(spec.version)
            for (i in 0 until 18) {
                val bit = ((verBits ushr i) and 1) == 1
                val a = size - 11 + (i % 3)
                val b = i / 3
                setFunc(baseModules, isFunction, size, a, b, bit)
                setFunc(baseModules, isFunction, size, b, a, bit)
            }
        }

        // Place data bits zig-zag
        placeDataBits(baseModules, isFunction, size, interleaved)

        // Evaluate 8 masks and choose lowest penalty
        var bestMask = 0
        var bestPenalty = Int.MAX_VALUE
        var bestGrid = baseModules
        for (mask in 0 until 8) {
            val candidate = applyMaskAndFormat(baseModules, isFunction, size, mask)
            val penalty = computePenalty(candidate, size)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMask = mask
                bestGrid = candidate
            }
        }

        return QrMatrix(size = size, modules = bestGrid)
    }

    private fun buildDataCodewords(bytes: ByteArray, spec: VersionSpec): IntArray {
        val bits = mutableListOf<Int>()
        fun appendBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }

        // Mode 0100 (Byte)
        appendBits(0b0100, 4)
        val countBits = if (spec.version <= 9) 8 else 16
        appendBits(bytes.size, countBits)
        for (b in bytes) {
            appendBits(b.toInt() and 0xFF, 8)
        }

        val maxBits = spec.totalDataCodewords * 8
        val terminator = minOf(4, maxBits - bits.size)
        repeat(terminator) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)

        val out = IntArray(spec.totalDataCodewords)
        val byteCount = bits.size / 8
        for (i in 0 until byteCount) {
            var v = 0
            for (b in 0 until 8) {
                v = (v shl 1) or bits[i * 8 + b]
            }
            out[i] = v
        }
        var padIdx = 0
        for (i in byteCount until spec.totalDataCodewords) {
            out[i] = if (padIdx % 2 == 0) 0xEC else 0x11
            padIdx++
        }
        return out
    }

    private fun interleaveWithEc(dataCodewords: IntArray, spec: VersionSpec): ByteArray {
        val blocksData = mutableListOf<IntArray>()
        val blocksEc = mutableListOf<IntArray>()
        val gen = rsGeneratorPoly(spec.ecCodewordsPerBlock)
        var offset = 0
        for ((numBlocks, dataPerBlock) in spec.blockGroups) {
            repeat(numBlocks) {
                val slice = dataCodewords.copyOfRange(offset, offset + dataPerBlock)
                offset += dataPerBlock
                blocksData.add(slice)
                blocksEc.add(rsComputeRemainder(slice, gen, spec.ecCodewordsPerBlock))
            }
        }

        val result = ByteArray(spec.totalCodewords)
        var idx = 0
        val maxDataLen = blocksData.maxOf { it.size }
        for (i in 0 until maxDataLen) {
            for (block in blocksData) {
                if (i < block.size) result[idx++] = block[i].toByte()
            }
        }
        for (i in 0 until spec.ecCodewordsPerBlock) {
            for (ec in blocksEc) {
                result[idx++] = ec[i].toByte()
            }
        }
        return result
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return GF_EXP[GF_LOG[a] + GF_LOG[b]]
    }

    private fun rsGeneratorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val next = IntArray(poly.size + 1)
            val root = GF_EXP[i]
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMul(poly[j], root)
            }
            poly = next
        }
        return poly
    }

    private fun rsComputeRemainder(data: IntArray, gen: IntArray, ecLen: Int): IntArray {
        val rem = IntArray(ecLen)
        for (d in data) {
            val factor = d xor rem[0]
            System.arraycopy(rem, 1, rem, 0, ecLen - 1)
            rem[ecLen - 1] = 0
            for (j in 0 until ecLen) {
                rem[j] = rem[j] xor gfMul(gen[j + 1], factor)
            }
        }
        return rem
    }

    private fun setFunc(modules: BooleanArray, isFunc: BooleanArray, size: Int, r: Int, c: Int, v: Boolean) {
        modules[r * size + c] = v
        isFunc[r * size + c] = true
    }

    private fun placeFinderPattern(modules: BooleanArray, isFunc: BooleanArray, size: Int, top: Int, left: Int) {
        for (dr in -1..7) {
            for (dc in -1..7) {
                val r = top + dr
                val c = left + dc
                if (r in 0 until size && c in 0 until size) {
                    val dist = maxOf(kotlin.math.abs(dr - 3), kotlin.math.abs(dc - 3))
                    val dark = dr in 0..6 && dc in 0..6 && (dist == 0 || dist == 1 || dist == 3)
                    setFunc(modules, isFunc, size, r, c, dark)
                }
            }
        }
    }

    private fun placeTimingPatterns(modules: BooleanArray, isFunc: BooleanArray, size: Int) {
        for (i in 8 until size - 8) {
            val dark = (i % 2 == 0)
            if (!isFunc[6 * size + i]) setFunc(modules, isFunc, size, 6, i, dark)
            if (!isFunc[i * size + 6]) setFunc(modules, isFunc, size, i, 6, dark)
        }
    }

    private fun placeAlignmentPatterns(modules: BooleanArray, isFunc: BooleanArray, size: Int, centers: IntArray) {
        for (rCenter in centers) {
            for (cCenter in centers) {
                if ((rCenter == 6 && cCenter == 6) ||
                    (rCenter == 6 && cCenter == size - 7) ||
                    (rCenter == size - 7 && cCenter == 6)
                ) continue
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        val dist = maxOf(kotlin.math.abs(dr), kotlin.math.abs(dc))
                        setFunc(modules, isFunc, size, rCenter + dr, cCenter + dc, dist != 1)
                    }
                }
            }
        }
    }

    private fun placeDataBits(modules: BooleanArray, isFunc: BooleanArray, size: Int, codewords: ByteArray) {
        var bitIndex = 0
        val totalBits = codewords.size * 8
        var col = size - 1
        var upward = true
        while (col > 0) {
            if (col == 6) col--
            for (step in 0 until size) {
                val row = if (upward) size - 1 - step else step
                for (dx in 0..1) {
                    val c = col - dx
                    val idx = row * size + c
                    if (!isFunc[idx]) {
                        val bit = if (bitIndex < totalBits) {
                            ((codewords[bitIndex / 8].toInt() ushr (7 - (bitIndex % 8))) and 1) == 1
                        } else {
                            false
                        }
                        modules[idx] = bit
                        bitIndex++
                    }
                }
            }
            col -= 2
            upward = !upward
        }
    }

    private fun applyMaskAndFormat(base: BooleanArray, isFunc: BooleanArray, size: Int, mask: Int): BooleanArray {
        val out = base.copyOf()
        for (r in 0 until size) {
            for (c in 0 until size) {
                val idx = r * size + c
                if (!isFunc[idx]) {
                    val invert = when (mask) {
                        0 -> (r + c) % 2 == 0
                        1 -> r % 2 == 0
                        2 -> c % 3 == 0
                        3 -> (r + c) % 3 == 0
                        4 -> (r / 2 + c / 3) % 2 == 0
                        5 -> (r * c) % 2 + (r * c) % 3 == 0
                        6 -> ((r * c) % 2 + (r * c) % 3) % 2 == 0
                        else -> ((r + c) % 2 + (r * c) % 3) % 2 == 0
                    }
                    if (invert) out[idx] = !out[idx]
                }
            }
        }

        // Format info for ECC Level L (bits 01) + mask (3 bits)
        val data = (0b01 shl 3) or mask
        var rem = data shl 10
        for (i in 4 downTo 0) {
            if ((rem ushr (i + 10)) and 1 != 0) {
                rem = rem xor (0x537 shl i)
            }
        }
        val formatBits = ((data shl 10) or rem) xor 0x5412

        // Place format info
        for (i in 0..5) out[8 * size + i] = ((formatBits ushr i) and 1) == 1
        out[8 * size + 7] = ((formatBits ushr 6) and 1) == 1
        out[8 * size + 8] = ((formatBits ushr 7) and 1) == 1
        out[7 * size + 8] = ((formatBits ushr 8) and 1) == 1
        for (i in 9..14) out[(14 - i) * size + 8] = ((formatBits ushr i) and 1) == 1

        for (i in 0..7) out[(size - 1 - i) * size + 8] = ((formatBits ushr i) and 1) == 1
        for (i in 8..14) out[8 * size + (size - 15 + i)] = ((formatBits ushr i) and 1) == 1

        return out
    }

    private fun computeVersionBits(version: Int): Int {
        var rem = version shl 12
        for (i in 5 downTo 0) {
            if ((rem ushr (i + 12)) and 1 != 0) {
                rem = rem xor (0x1F25 shl i)
            }
        }
        return (version shl 12) or rem
    }

    private fun computePenalty(grid: BooleanArray, size: Int): Int {
        var penalty = 0
        // Rule 1: adjacent same-color modules in row/col
        for (r in 0 until size) {
            var runLen = 1
            var prev = grid[r * size]
            for (c in 1 until size) {
                val cur = grid[r * size + c]
                if (cur == prev) runLen++ else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    prev = cur
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }
        for (c in 0 until size) {
            var runLen = 1
            var prev = grid[c]
            for (r in 1 until size) {
                val cur = grid[r * size + c]
                if (cur == prev) runLen++ else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    prev = cur
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }
        // Rule 2: 2x2 blocks
        for (r in 0 until size - 1) {
            for (c in 0 until size - 1) {
                val v = grid[r * size + c]
                if (v == grid[r * size + c + 1] &&
                    v == grid[(r + 1) * size + c] &&
                    v == grid[(r + 1) * size + c + 1]
                ) {
                    penalty += 3
                }
            }
        }
        return penalty
    }
}
