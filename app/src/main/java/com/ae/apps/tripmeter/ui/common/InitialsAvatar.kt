package com.ae.apps.tripmeter.ui.common

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.annotation.Px

/** Initials for an avatar: the first letters of the first and last words of a name. */
object Initials {

    fun of(name: String): String {
        val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return "?"
        val first = firstLetter(words.first())
        val last = if (words.size > 1) firstLetter(words.last()) else ""
        return (first + last).uppercase()
    }

    // The first character, keeping letters outside the Basic Multilingual Plane whole
    private fun firstLetter(word: String) = String(Character.toChars(word.codePointAt(0)))
}

/**
 * A coloured circle with a member's initials. The colour is picked from the name, so a member
 * has the same colour everywhere.
 */
class InitialsDrawable(name: String, @Px private val size: Int) : Drawable() {

    private val initials = Initials.of(name)

    private val circle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLORS[Math.floorMod(name.trim().lowercase().hashCode(), COLORS.size)]
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = TEXT_COLOR
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }

    override fun draw(canvas: Canvas) {
        val bounds = bounds
        val radius = minOf(bounds.width(), bounds.height()) / 2f
        canvas.drawCircle(bounds.exactCenterX(), bounds.exactCenterY(), radius, circle)

        text.textSize = radius * if (initials.length > 1) 0.8f else 1f
        val baseline = bounds.exactCenterY() - (text.descent() + text.ascent()) / 2
        canvas.drawText(initials, bounds.exactCenterX(), baseline, text)
    }

    override fun getIntrinsicWidth() = size

    override fun getIntrinsicHeight() = size

    override fun setAlpha(alpha: Int) {
        circle.alpha = alpha
        text.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        circle.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT

    private companion object {
        const val TEXT_COLOR = 0xFFFFFFFF.toInt()

        // Material 700 shades, all with enough contrast for white text
        val COLORS = intArrayOf(
            0xFFD32F2F.toInt(), // red
            0xFFC2185B.toInt(), // pink
            0xFF7B1FA2.toInt(), // purple
            0xFF512DA8.toInt(), // deep purple
            0xFF303F9F.toInt(), // indigo
            0xFF1976D2.toInt(), // blue
            0xFF0097A7.toInt(), // cyan
            0xFF00796B.toInt(), // teal
            0xFF388E3C.toInt(), // green
            0xFF5D4037.toInt(), // brown
            0xFF455A64.toInt(), // blue grey
            0xFFE64A19.toInt() // deep orange
        )
    }
}

/** Shows [name]'s initials in a circle [size] pixels across. */
fun ImageView.showInitials(name: String, @Px size: Int) {
    setImageDrawable(InitialsDrawable(name, size))
    contentDescription = name
}
