package fyi.punkdev.thymian.picture

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.round

/**
 * The top of an invented phone for the README's picture: a wallpaper, a status
 * bar and a row of icons that belong to no real app. All of it is drawn here;
 * only the widget placed on it is Thymian's. Sizes are in dp of that phone.
 */
object DrawnHomeScreen {
    const val WIDTH_PIXELS = 1400
    const val HEIGHT_PIXELS = 860
    const val DENSITY = 3.3f

    private const val BEZEL_PIXELS = 22f
    private const val SCREEN_WIDTH_DP = (WIDTH_PIXELS - 2 * BEZEL_PIXELS) / DENSITY
    private const val SCREEN_HEIGHT_DP = (HEIGHT_PIXELS - BEZEL_PIXELS) / DENSITY

    /** Where the widget goes: five cells wide and one high, in whole pixels of the picture. */
    val widgetBounds: RectF = pixels(RectF(14f, 46f, SCREEN_WIDTH_DP - 14f, 148f))

    fun draw(time: String): Bitmap {
        val picture = Bitmap.createBitmap(WIDTH_PIXELS, HEIGHT_PIXELS, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(picture)
        // The phone goes on past the bottom of the picture, so only its top corners are round.
        val body = RectF(0f, 0f, WIDTH_PIXELS.toFloat(), HEIGHT_PIXELS + 200f)
        canvas.drawRoundRect(body, 130f, 130f, filled(Color.rgb(16, 17, 24)))
        canvas.save()
        canvas.clipPath(
            Path().apply {
                addRoundRect(
                    RectF(BEZEL_PIXELS, BEZEL_PIXELS, WIDTH_PIXELS - BEZEL_PIXELS, HEIGHT_PIXELS + 200f),
                    108f,
                    108f,
                    Path.Direction.CW,
                )
            },
        )
        canvas.translate(BEZEL_PIXELS, BEZEL_PIXELS)
        canvas.scale(DENSITY, DENSITY)
        drawWallpaper(canvas)
        drawStatusBar(canvas, time)
        drawIcons(canvas)
        canvas.restore()
        return picture
    }

    /** A sun and sharp ridges cross the widget's place, so anything behind the text would be seen to hide them. */
    private fun drawWallpaper(canvas: Canvas) {
        val sky =
            LinearGradient(
                0f,
                0f,
                0f,
                190f,
                intArrayOf(Color.rgb(38, 42, 104), Color.rgb(112, 72, 148), Color.rgb(226, 112, 128), Color.rgb(250, 176, 120)),
                floatArrayOf(0f, 0.38f, 0.75f, 1f),
                Shader.TileMode.CLAMP,
            )
        canvas.drawRect(0f, 0f, SCREEN_WIDTH_DP, SCREEN_HEIGHT_DP, Paint().apply { shader = sky })
        val glow = intArrayOf(Color.argb(150, 255, 214, 150), Color.argb(0, 255, 190, 140))
        canvas.drawCircle(
            SUN_X,
            SUN_Y,
            105f,
            Paint().apply { shader = RadialGradient(SUN_X, SUN_Y, 105f, glow, null, Shader.TileMode.CLAMP) },
        )
        canvas.drawCircle(SUN_X, SUN_Y, 34f, filled(Color.rgb(255, 218, 150)))
        drawRidge(
            canvas,
            Color.rgb(128, 78, 140),
            0f to 104f,
            52f to 62f,
            96f to 98f,
            148f to 82f,
            214f to 128f,
            290f to 74f,
            352f to 112f,
            411f to 84f,
        )
        drawRidge(
            canvas,
            Color.rgb(84, 56, 116),
            0f to 138f,
            70f to 108f,
            128f to 142f,
            196f to 118f,
            262f to 148f,
            330f to 112f,
            411f to 140f,
        )
        drawRidge(canvas, Color.rgb(48, 38, 82), 0f to 166f, 90f to 176f, 168f to 152f, 250f to 178f, 340f to 156f, 411f to 172f)
    }

    private fun drawRidge(
        canvas: Canvas,
        colour: Int,
        vararg peaks: Pair<Float, Float>,
    ) {
        val ridge = Path()
        ridge.moveTo(0f, SCREEN_HEIGHT_DP)
        for ((x, y) in peaks) ridge.lineTo(x, y)
        ridge.lineTo(SCREEN_WIDTH_DP, SCREEN_HEIGHT_DP)
        ridge.close()
        canvas.drawPath(ridge, filled(colour))
    }

    private fun drawStatusBar(
        canvas: Canvas,
        time: String,
    ) {
        val white = filled(Color.WHITE)
        canvas.drawText(time, 28f, 26f, filled(Color.WHITE).apply { textSize = 14f })
        canvas.drawCircle(SCREEN_WIDTH_DP / 2, 21f, 7f, filled(Color.rgb(16, 17, 24)))
        canvas.drawRoundRect(RectF(SCREEN_WIDTH_DP - 38f, 14.5f, SCREEN_WIDTH_DP - 28f, 28f), 2f, 2f, white)
        canvas.drawRect(RectF(SCREEN_WIDTH_DP - 35f, 12.5f, SCREEN_WIDTH_DP - 31f, 14.5f), white)
    }

    private fun drawIcons(canvas: Canvas) {
        val tiles =
            listOf(
                Color.rgb(246, 196, 92),
                Color.rgb(104, 190, 168),
                Color.rgb(240, 130, 130),
                Color.rgb(118, 152, 232),
                Color.rgb(186, 140, 220),
            )
        val spacing = SCREEN_WIDTH_DP / tiles.size
        for ((index, colour) in tiles.withIndex()) {
            val centreX = spacing * (index + 0.5f)
            canvas.drawRoundRect(RectF(centreX - 27f, ICONS_Y - 27f, centreX + 27f, ICONS_Y + 27f), 16f, 16f, filled(colour))
            drawMark(canvas, index, centreX)
        }
    }

    private fun drawMark(
        canvas: Canvas,
        index: Int,
        centreX: Float,
    ) {
        val white = filled(Color.argb(235, 255, 255, 255))
        when (index) {
            0 -> {
                canvas.drawCircle(centreX, ICONS_Y, 11f, white)
            }

            1 -> {
                canvas.drawRoundRect(RectF(centreX - 11f, ICONS_Y - 11f, centreX + 11f, ICONS_Y + 11f), 5f, 5f, white)
            }

            2 -> {
                canvas.drawPath(polygon(centreX to ICONS_Y - 12f, centreX + 13f to ICONS_Y + 10f, centreX - 13f to ICONS_Y + 10f), white)
            }

            3 -> {
                for (bar in -1..1) {
                    canvas.drawRoundRect(
                        RectF(
                            centreX - 12f,
                            ICONS_Y + bar * 8f - 2f,
                            centreX + 12f,
                            ICONS_Y + bar * 8f + 2f,
                        ),
                        2f,
                        2f,
                        white,
                    )
                }
            }

            else -> {
                canvas.drawPath(
                    polygon(
                        centreX to ICONS_Y - 14f,
                        centreX + 14f to ICONS_Y,
                        centreX to ICONS_Y + 14f,
                        centreX - 14f to ICONS_Y,
                    ),
                    white,
                )
            }
        }
    }

    private fun polygon(vararg corners: Pair<Float, Float>): Path =
        Path().apply {
            moveTo(corners.first().first, corners.first().second)
            for ((x, y) in corners.drop(1)) lineTo(x, y)
            close()
        }

    private fun filled(colour: Int): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colour }

    private fun pixels(dp: RectF): RectF =
        RectF(
            round(BEZEL_PIXELS + dp.left * DENSITY),
            round(BEZEL_PIXELS + dp.top * DENSITY),
            round(BEZEL_PIXELS + dp.right * DENSITY),
            round(BEZEL_PIXELS + dp.bottom * DENSITY),
        )

    private const val SUN_X = 200f
    private const val SUN_Y = 92f
    private const val ICONS_Y = 208f
}
