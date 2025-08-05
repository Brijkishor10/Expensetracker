package com.example.expensetracker.ui.custom

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.util.Log
import android.view.View
import androidx.core.content.ContextCompat
import com.example.expensetracker.R
import java.text.NumberFormat // <-- Add this import
import java.util.Locale     // <-- Add this import

class DebtArrowView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var fromUserName: String = "From"
    private var toUserName: String = "To"
    private var amount: Double = 0.0

    // Paints - Text alignment will be set dynamically in onDraw
    private val textPaint = Paint().apply {
        color = ContextCompat.getColor(context, R.color.textPrimary)
        textSize = resources.getDimension(R.dimen.text_size_medium)
        isAntiAlias = true
        // textAlign will be set in onDraw for 'from' and 'to'
    }

    private val amountPaint = Paint().apply {
        color = ContextCompat.getColor(context, R.color.debtArrowAmount)
        textSize = resources.getDimension(R.dimen.text_size_large)
        isAntiAlias = true
        textAlign = Paint.Align.CENTER // Amount text remains centered
        isFakeBoldText = true
    }

    private val linePaint = Paint().apply {
        color = ContextCompat.getColor(context, R.color.debtArrowLine)
        strokeWidth = resources.getDimension(R.dimen.debt_arrow_line_width)
        isAntiAlias = true
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val arrowHeadPath = Path()

    // --- NEW: Initialize NumberFormat for Indian Rupee and comma style ---
    private val indianCurrencyFormatter: NumberFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    // --- END NEW ---

    fun setDebtData(from: String, to: String, amt: Double) {
        fromUserName = from
        toUserName = to
        amount = amt
        invalidate() // Request redraw
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (width <= 0 || height <= 0) {
            Log.d("DebtArrowView", "View has zero width or height. Width: $width, Height: $height")
            return
        }

        val centerY = height * 0.5f // Vertical center for the arrow line and names
        val horizontalEdgePadding = resources.getDimension(R.dimen.spacing_large) // Padding from left/right edges
        val textToLineHorizontalGap = resources.getDimension(R.dimen.spacing_small) // Gap between text and arrow line
        val textLineVerticalGap = resources.getDimension(R.dimen.spacing_small) // Vertical gap between names/line and amount

        // Measure actual text bounds for precise positioning
        val fromTextBounds = Rect()
        textPaint.getTextBounds(fromUserName, 0, fromUserName.length, fromTextBounds)
        val toTextBounds = Rect()
        textPaint.getTextBounds(toUserName, 0, toUserName.length, toTextBounds)
        // Note: We'll measure the formatted amount text, not just "%.2f".format(amount)
        // This is not directly needed for positioning if textAlign is CENTER, but good for debugging/precision.
        // val amountTextBounds = Rect()
        // amountPaint.getTextBounds(indianCurrencyFormatter.format(amount), 0, indianCurrencyFormatter.format(amount).length, amountTextBounds)

        val nameTextBaselineY = centerY - (fromTextBounds.height() / 2f) // Baseline to vertically center names on centerY

        Log.d("DebtArrowView", "onDraw: View Size - Width=$width, Height=$height")
        Log.d("DebtArrowView", "User Names - fromUserName='$fromUserName', toUserName='$toUserName', amount=$amount")
        Log.d("DebtArrowView", "Calculated fromTextX: $horizontalEdgePadding, nameTextBaselineY: $nameTextBaselineY")
        Log.d("DebtArrowView", "Calculated toTextX: ${width - horizontalEdgePadding}, nameTextBaselineY: $nameTextBaselineY")

        // --- Draw 'From' user name (left-aligned) ---
        textPaint.textAlign = Paint.Align.LEFT
        val fromTextX = horizontalEdgePadding
        canvas.drawText(fromUserName, fromTextX, nameTextBaselineY, textPaint)

        // --- Draw 'To' user name (right-aligned) ---
        textPaint.textAlign = Paint.Align.RIGHT
        val toTextX = width - horizontalEdgePadding
        canvas.drawText(toUserName, toTextX, nameTextBaselineY, textPaint)

        // --- Calculate Arrow Line Positions ---
        // Line starts after 'From' text and its gap
        var lineStartX = fromTextX + fromTextBounds.width() + textToLineHorizontalGap
        // Line ends before 'To' text and its gap
        var lineEndX = toTextX - toTextBounds.width() - textToLineHorizontalGap

        Log.d("DebtArrowView", "Line - lineStartX: $lineStartX, lineEndX: $lineEndX, centerY: $centerY")

        // Ensure line has a minimum length and doesn't draw backwards if names are too long
        val minLineLength = resources.getDimension(R.dimen.debt_arrow_line_min_length)
        if (lineEndX - lineStartX < minLineLength) {
            // If names are too long, center a default short line or truncate text
            val midX = width / 2f
            lineStartX = midX - minLineLength / 2
            lineEndX = midX + minLineLength / 2
            // You might want to add logic here to truncate names or reduce text size if they are too long
            Log.d("DebtArrowView", "Line fallback triggered. New lineStartX: $lineStartX, lineEndX: $lineEndX")
        }

        // --- Draw arrow line ---
        canvas.drawLine(lineStartX, centerY, lineEndX, centerY, linePaint)

        // --- Draw arrow head ---
        val arrowSize = resources.getDimension(R.dimen.debt_arrow_head_size)
        arrowHeadPath.reset()
        arrowHeadPath.moveTo(lineEndX, centerY)
        arrowHeadPath.lineTo(lineEndX - arrowSize, centerY - arrowSize / 2)
        arrowHeadPath.lineTo(lineEndX - arrowSize, centerY + arrowSize / 2)
        arrowHeadPath.close()
        canvas.drawPath(arrowHeadPath, linePaint)

        // --- Draw Amount (centered below names/line) ---
        // MODIFIED: Use indianCurrencyFormatter to format the amount
        val formattedAmountText = indianCurrencyFormatter.format(amount)
        // Recalculate text bounds for the formatted string for accurate vertical centering if needed.
        val formattedAmountTextBounds = Rect()
        amountPaint.getTextBounds(formattedAmountText, 0, formattedAmountText.length, formattedAmountTextBounds)


        val amountTextY = nameTextBaselineY + fromTextBounds.height() + textLineVerticalGap + formattedAmountTextBounds.height() / 2f
        Log.d("DebtArrowView", "Amount - amountText: '$formattedAmountText', X: ${width / 2f}, Y: $amountTextY")
        canvas.drawText(formattedAmountText, width / 2f, amountTextY, amountPaint)
    }
}