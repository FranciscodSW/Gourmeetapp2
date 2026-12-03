package mx.com.gourmeet.app.views

import android.content.Context
import android.graphics.Canvas
import mx.com.gourmeet.app.R
import android.graphics.Paint
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatTextView

class StrokeTextView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : AppCompatTextView(context, attrs) {

    override fun onDraw(canvas: Canvas) {

        val originalColor = currentTextColor

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 4f
        setTextColor(context.getColor(R.color.gm_primary))
        super.onDraw(canvas)

        paint.style = Paint.Style.FILL
        setTextColor(originalColor)
        super.onDraw(canvas)
    }
}