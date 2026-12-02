package com.koidio.app.ui.pond

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Lightweight, zero-allocation-per-pixel ARGB pixel buffer locked to a single integer
 * virtual resolution so every stone, water dither, lotus, and koi fish shares the exact
 * same crisp pixel grid.
 */
class PixelBuffer(val width: Int, val height: Int) {
    val pixels = IntArray(width * height)

    fun clear(argb: Int) {
        pixels.fill(argb)
    }

    fun setPixel(x: Int, y: Int, argb: Int) {
        if (x < 0 || x >= width || y < 0 || y >= height) return
        val a = (argb ushr 24) and 0xFF
        if (a == 0) return
        if (a == 255) {
            pixels[y * width + x] = argb
        } else {
            blendPixel(x, y, argb, a)
        }
    }

    fun blendPixel(x: Int, y: Int, argb: Int, alphaOverride: Int = ((argb ushr 24) and 0xFF)) {
        if (x < 0 || x >= width || y < 0 || y >= height) return
        val a = alphaOverride.coerceIn(0, 255)
        if (a == 0) return
        val idx = y * width + x
        if (a == 255) {
            pixels[idx] = (0xFF shl 24) or (argb and 0x00FFFFFF)
            return
        }
        val dst = pixels[idx]
        val invA = 255 - a
        val sr = (argb ushr 16) and 0xFF
        val sg = (argb ushr 8) and 0xFF
        val sb = argb and 0xFF

        val dr = (dst ushr 16) and 0xFF
        val dg = (dst ushr 8) and 0xFF
        val db = dst and 0xFF

        val r = (sr * a + dr * invA) / 255
        val g = (sg * a + dg * invA) / 255
        val b = (sb * a + db * invA) / 255
        pixels[idx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    fun fillRect(x: Int, y: Int, w: Int, h: Int, argb: Int) {
        val x0 = x.coerceAtLeast(0)
        val y0 = y.coerceAtLeast(0)
        val x1 = (x + w).coerceAtMost(width)
        val y1 = (y + h).coerceAtMost(height)
        for (py in y0 until y1) {
            for (px in x0 until x1) {
                setPixel(px, py, argb)
            }
        }
    }

    fun fillEllipse(cx: Int, cy: Int, rx: Int, ry: Int, argb: Int) {
        if (rx <= 0 || ry <= 0) return
        val rx2 = (rx * rx).toFloat()
        val ry2 = (ry * ry).toFloat()
        for (dy in -ry..ry) {
            for (dx in -rx..rx) {
                val dist = (dx * dx) / rx2 + (dy * dy) / ry2
                if (dist <= 1.0f) {
                    setPixel(cx + dx, cy + dy, argb)
                }
            }
        }
    }

    fun drawEllipseOutline(cx: Int, cy: Int, rx: Int, ry: Int, argb: Int) {
        if (rx <= 0 || ry <= 0) return
        val rx2 = (rx * rx).toFloat()
        val ry2 = (ry * ry).toFloat()
        val innerRx = (rx - 1).coerceAtLeast(0)
        val innerRy = (ry - 1).coerceAtLeast(0)
        val innerRx2 = (innerRx * innerRx).toFloat().coerceAtLeast(1f)
        val innerRy2 = (innerRy * innerRy).toFloat().coerceAtLeast(1f)
        for (dy in -ry..ry) {
            for (dx in -rx..rx) {
                val outer = (dx * dx) / rx2 + (dy * dy) / ry2
                val inner = if (innerRx > 0 && innerRy > 0) {
                    (dx * dx) / innerRx2 + (dy * dy) / innerRy2
                } else {
                    2f
                }
                if (outer <= 1.0f && inner > 0.85f) {
                    setPixel(cx + dx, cy + dy, argb)
                }
            }
        }
    }

    fun drawLine(x0: Int, y0: Int, x1: Int, y1: Int, argb: Int) {
        var cx = x0
        var cy = y0
        val dx = abs(x1 - x0)
        val dy = abs(y1 - y0)
        val sx = if (x0 < x1) 1 else -1
        val sy = if (y0 < y1) 1 else -1
        var err = dx - dy
        while (true) {
            setPixel(cx, cy, argb)
            if (cx == x1 && cy == y1) break
            val e2 = 2 * err
            if (e2 > -dy) {
                err -= dy
                cx += sx
            }
            if (e2 < dx) {
                err += dx
                cy += sy
            }
        }
    }

    companion object {
        // 4x4 Bayer ordered dithering matrix (0..15)
        private val BAYER_4X4 = intArrayOf(
            0, 8, 2, 10,
            12, 4, 14, 6,
            3, 11, 1, 9,
            15, 7, 13, 5
        )

        fun bayerThreshold(x: Int, y: Int): Float {
            val bx = ((x % 4) + 4) % 4
            val by = ((y % 4) + 4) % 4
            return (BAYER_4X4[by * 4 + bx] + 0.5f) / 16f
        }

        fun lerpColor(c1: Int, c2: Int, t: Float): Int {
            val f = t.coerceIn(0f, 1f)
            val r1 = (c1 ushr 16) and 0xFF
            val g1 = (c1 ushr 8) and 0xFF
            val b1 = c1 and 0xFF
            val r2 = (c2 ushr 16) and 0xFF
            val g2 = (c2 ushr 8) and 0xFF
            val b2 = c2 and 0xFF
            val r = (r1 + (r2 - r1) * f).roundToInt().coerceIn(0, 255)
            val g = (g1 + (g2 - g1) * f).roundToInt().coerceIn(0, 255)
            val b = (b1 + (b2 - b1) * f).roundToInt().coerceIn(0, 255)
            return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }

        fun withAlpha(rgb: Int, alpha: Int): Int {
            return ((alpha.coerceIn(0, 255)) shl 24) or (rgb and 0x00FFFFFF)
        }
    }
}
