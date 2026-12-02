package com.koidio.app

import com.koidio.app.model.FishSnapshot
import com.koidio.app.model.FishStreakStats
import com.koidio.app.model.FishVitalState
import com.koidio.app.model.HealthMetricType
import com.koidio.app.model.KoiColorPresets
import com.koidio.app.model.KoiMaturityStage
import com.koidio.app.model.PondHarmonyStats
import com.koidio.app.ui.pond.PixelBuffer
import com.koidio.app.ui.pond.PixelFishPlacement
import com.koidio.app.ui.pond.PixelPondRenderer
import com.koidio.app.ui.pond.PixelRipple
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.util.zip.CRC32
import java.util.zip.Deflater

class PixelPondRendererTest {

    @Test
    fun rendersAllFishStatesCleanlyOnUnifiedPixelGrid() {
        val w = 144
        val h = 288
        val buffer = PixelBuffer(w, h)
        val defaults = KoiColorPresets.defaultConfigs()

        val surfaceY = PixelPondRenderer.surfaceYFor(h).toFloat()
        val floorY = PixelPondRenderer.floorYFor(h).toFloat()

        val placements = listOf(
            // Dead fish floating belly-up at surface with red X eye
            PixelFishPlacement(
                snapshot = FishSnapshot(
                    config = defaults.getValue(HealthMetricType.CALORIES),
                    currentValue = 2680.0,
                    vitalState = FishVitalState.DEAD,
                    statusReason = "Over limit",
                    progressToGoal = 1f,
                    streakStats = FishStreakStats(maturityStage = KoiMaturityStage.ADULT)
                ),
                x = 58f,
                y = surfaceY + 9f,
                facingRight = true,
                phaseOffset = 0.5f
            ),
            // Thriving glowing koi in upper-mid water
            PixelFishPlacement(
                snapshot = FishSnapshot(
                    config = defaults.getValue(HealthMetricType.STEPS),
                    currentValue = 10450.0,
                    vitalState = FishVitalState.THRIVING,
                    statusReason = "Thriving!",
                    progressToGoal = 1f,
                    streakStats = FishStreakStats(
                        currentAliveStreak = 24,
                        maturityStage = KoiMaturityStage.ELDER_KOI
                    )
                ),
                x = 92f,
                y = surfaceY + 52f,
                facingRight = false,
                phaseOffset = 1.2f
            ),
            // Dragon Koi thriving in mid water
            PixelFishPlacement(
                snapshot = FishSnapshot(
                    config = defaults.getValue(HealthMetricType.SLEEP),
                    currentValue = 7.8,
                    vitalState = FishVitalState.THRIVING,
                    statusReason = "Thriving!",
                    progressToGoal = 0.98f,
                    streakStats = FishStreakStats(
                        currentAliveStreak = 48,
                        maturityStage = KoiMaturityStage.DRAGON_KOI
                    )
                ),
                x = 46f,
                y = surfaceY + 95f,
                facingRight = true,
                phaseOffset = 2.1f
            ),
            // Normal swimming koi
            PixelFishPlacement(
                snapshot = FishSnapshot(
                    config = defaults.getValue(HealthMetricType.ACTIVE_CALORIES),
                    currentValue = 290.0,
                    vitalState = FishVitalState.SWIMMING,
                    statusReason = "Swimming",
                    progressToGoal = 0.6f,
                    streakStats = FishStreakStats(maturityStage = KoiMaturityStage.ADULT)
                ),
                x = 98f,
                y = surfaceY + 130f,
                facingRight = true,
                phaseOffset = 3.0f
            ),
            // Sleeping hydration fish resting on pond floor with Zzz
            PixelFishPlacement(
                snapshot = FishSnapshot(
                    config = defaults.getValue(HealthMetricType.HYDRATION),
                    currentValue = 12.0,
                    vitalState = FishVitalState.SLEEPING,
                    statusReason = "Sleeping",
                    progressToGoal = 0.1f,
                    streakStats = FishStreakStats(maturityStage = KoiMaturityStage.ADULT)
                ),
                x = 56f,
                y = floorY - 7f,
                facingRight = true,
                phaseOffset = 0.9f
            )
        )

        val harmony = PondHarmonyStats(
            pondLevel = 5,
            harmonyStreakDays = 14,
            totalHealthyDays = 22,
            lilyPadCount = 5,
            lotusBloomCount = 3,
            waterClarity = 0.95f
        )

        PixelPondRenderer.render(
            buffer = buffer,
            fishPlacements = placements,
            harmonyStats = harmony,
            showLilyPads = true,
            showFloatingPetals = true,
            ripples = listOf(PixelRipple(x = 76f, y = surfaceY + 34f, ageSec = 0.55f)),
            timeSec = 2.4f
        )

        val distinctColors = buffer.pixels.toSet().size
        assertTrue("Expected rich pixel palette, got $distinctColors", distinctColors > 25)

        val outPath = System.getenv("KOIDIO_PREVIEW_OUT")
        if (!outPath.isNullOrBlank()) {
            writeUpscaledPng(buffer, scale = 4, file = File(outPath))
        }
    }

    private fun writeUpscaledPng(buffer: PixelBuffer, scale: Int, file: File) {
        val outW = buffer.width * scale
        val outH = buffer.height * scale
        val raw = ByteArrayOutputStream(outH * (1 + outW * 4))
        for (y in 0 until outH) {
            raw.write(0) // PNG filter None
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
                writeByte(8) // bit depth
                writeByte(6) // RGBA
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
