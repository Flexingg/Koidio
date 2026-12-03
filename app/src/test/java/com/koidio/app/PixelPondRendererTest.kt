package com.koidio.app

import com.koidio.app.model.FishLifecycleStats
import com.koidio.app.model.FishSnapshot
import com.koidio.app.model.FishVitalState
import com.koidio.app.model.HealthMetricType
import com.koidio.app.model.KoiColorPresets
import com.koidio.app.model.PondHarmonyStats
import com.koidio.app.ui.pond.PixelBuffer
import com.koidio.app.ui.pond.PixelFishPlacement
import com.koidio.app.ui.pond.PixelPondRenderer
import com.koidio.app.ui.pond.PixelRipple
import com.koidio.app.ui.pond.SpinePoint
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.util.zip.CRC32
import java.util.zip.Deflater
import kotlin.math.cos
import kotlin.math.sin

class PixelPondRendererTest {

    private fun curvedSpine(
        headX: Float,
        headY: Float,
        angleRad: Float,
        curveRad: Float,
        segLen: Float
    ): List<SpinePoint> {
        val pts = mutableListOf(SpinePoint(headX, headY))
        var cx = headX
        var cy = headY
        var a = angleRad
        for (i in 1..6) {
            a += curveRad
            cx -= cos(a) * segLen
            cy -= sin(a) * segLen
            pts.add(SpinePoint(cx, cy))
        }
        return pts
    }

    @Test
    fun rendersMinimalTopDownPixelPondCleanly() {
        val w = 86
        val h = 168
        val buffer = PixelBuffer(w, h)
        val defaults = KoiColorPresets.defaultConfigs()

        val placements = listOf(
            // Thriving glowing lavender Sleep fish (bigger + soft pixelated glow!)
            PixelFishPlacement(
                snapshot = FishSnapshot(
                    config = defaults.getValue(HealthMetricType.SLEEP),
                    currentValue = 7.3,
                    vitalState = FishVitalState.THRIVING,
                    statusReason = "Thriving!",
                    progressToGoal = 0.97f,
                    lifecycle = FishLifecycleStats(daysAlive = 8, thrivingDaysEnded = 5, sizeScale = 1.28f)
                ),
                spine = curvedSpine(24f, 44f, 3.05f, -0.09f, 3.2f),
                phaseOffset = 0.5f
            ),
            // Awake terracotta Calories fish curving downward
            PixelFishPlacement(
                snapshot = FishSnapshot(
                    config = defaults.getValue(HealthMetricType.CALORIES),
                    currentValue = 1226.0,
                    vitalState = FishVitalState.SWIMMING,
                    statusReason = "Awake",
                    progressToGoal = 0.61f,
                    lifecycle = FishLifecycleStats(daysAlive = 4, thrivingDaysEnded = 1, sizeScale = 1.06f)
                ),
                spine = curvedSpine(45f, 58f, -1.50f, -0.08f, 2.7f),
                phaseOffset = 1.2f
            ),
            // Awake rose Protein fish swimming diagonally up-right
            PixelFishPlacement(
                snapshot = FishSnapshot(
                    config = defaults.getValue(HealthMetricType.PROTEIN),
                    currentValue = 82.0,
                    vitalState = FishVitalState.SWIMMING,
                    statusReason = "Awake",
                    progressToGoal = 0.68f,
                    lifecycle = FishLifecycleStats(daysAlive = 4, thrivingDaysEnded = 0, sizeScale = 1.0f)
                ),
                spine = curvedSpine(28f, 76f, -0.65f, 0.05f, 2.6f),
                phaseOffset = 2.0f
            ),
            // Awake sage-lime Steps fish
            PixelFishPlacement(
                snapshot = FishSnapshot(
                    config = defaults.getValue(HealthMetricType.STEPS),
                    currentValue = 6406.0,
                    vitalState = FishVitalState.SWIMMING,
                    statusReason = "Awake",
                    progressToGoal = 0.64f,
                    lifecycle = FishLifecycleStats(daysAlive = 4, thrivingDaysEnded = 2, sizeScale = 1.11f)
                ),
                spine = curvedSpine(36f, 108f, 0.55f, 0.08f, 2.7f),
                phaseOffset = 2.7f
            ),
            // Sleeping sky-blue Water fish near bottom with tiny z
            PixelFishPlacement(
                snapshot = FishSnapshot(
                    config = defaults.getValue(HealthMetricType.HYDRATION),
                    currentValue = 0.2,
                    vitalState = FishVitalState.SLEEPING,
                    statusReason = "Sleeping",
                    progressToGoal = 0.07f,
                    lifecycle = FishLifecycleStats(daysAlive = 4, thrivingDaysEnded = 0, sizeScale = 1.0f)
                ),
                spine = curvedSpine(54f, 128f, 0.15f, -0.04f, 2.6f),
                phaseOffset = 3.1f
            ),
            // Dead fish at top with bold red X eye
            PixelFishPlacement(
                snapshot = FishSnapshot(
                    config = defaults.getValue(HealthMetricType.ACTIVE_CALORIES),
                    currentValue = 40.0,
                    vitalState = FishVitalState.DEAD,
                    statusReason = "Lethal debt",
                    progressToGoal = 0.1f,
                    lifecycle = FishLifecycleStats(daysAlive = 3, thrivingDaysEnded = 0, sizeScale = 1.0f)
                ),
                spine = curvedSpine(62f, 26f, 0.18f, 0.04f, 2.5f),
                phaseOffset = 4.0f
            )
        )

        val harmony = PondHarmonyStats(
            pondAgeDays = 8,
            aliveFishCount = 5,
            thrivingFishCount = 1,
            totalThrivingDaysEnded = 8,
            lilyPadCount = 1
        )

        PixelPondRenderer.render(
            buffer = buffer,
            fishPlacements = placements,
            harmonyStats = harmony,
            showLilyPads = true,
            ripples = listOf(PixelRipple(x = 64f, y = 96f, ageSec = 0.45f)),
            timeSec = 2.1f
        )

        assertTrue(buffer.pixels.toSet().size > 15)

        val outPath = System.getenv("KOIDIO_PREVIEW_OUT")
        if (!outPath.isNullOrBlank()) {
            writeUpscaledPng(buffer, scale = 6, file = File(outPath))
        }
    }

    private fun writeUpscaledPng(buffer: PixelBuffer, scale: Int, file: File) {
        val outW = buffer.width * scale
        val outH = buffer.height * scale
        val raw = ByteArrayOutputStream(outH * (1 + outW * 4))
        for (y in 0 until outH) {
            raw.write(0)
            val srcY = y / scale
            for (x in 0 until outW) {
                val argb = buffer.pixels[srcY * buffer.width + (x / scale)]
                raw.write((argb ushr 16) and 0xFF)
                raw.write((argb ushr 8) and 0xFF)
                raw.write(argb and 0xFF)
                raw.write((argb ushr 24) and 0xFF)
            }
        }

        val deflater = Deflater()
        deflater.setInput(raw.toByteArray())
        deflater.finish()
        val compressed = ByteArrayOutputStream()
        val tmp = ByteArray(8192)
        while (!deflater.finished()) {
            val n = deflater.deflate(tmp)
            compressed.write(tmp, 0, n)
        }
        deflater.end()

        file.parentFile?.mkdirs()
        DataOutputStream(file.outputStream()).use { out ->
            out.write(byteArrayOf(137.toByte(), 80, 78, 71, 13, 10, 26, 10))
            val ihdr = ByteArrayOutputStream()
            DataOutputStream(ihdr).apply {
                writeInt(outW)
                writeInt(outH)
                writeByte(8)
                writeByte(6)
                writeByte(0)
                writeByte(0)
                writeByte(0)
            }
            writeChunk(out, "IHDR", ihdr.toByteArray())
            writeChunk(out, "IDAT", compressed.toByteArray())
            writeChunk(out, "IEND", ByteArray(0))
        }
    }

    private fun writeChunk(out: DataOutputStream, type: String, data: ByteArray) {
        val typeBytes = type.toByteArray(Charsets.US_ASCII)
        out.writeInt(data.size)
        out.write(typeBytes)
        out.write(data)
        val crc = CRC32()
        crc.update(typeBytes)
        crc.update(data)
        out.writeInt(crc.value.toInt())
    }
}
