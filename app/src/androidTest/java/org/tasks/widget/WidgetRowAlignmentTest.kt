package org.tasks.widget

import android.content.Context
import android.util.TypedValue
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.RemoteViews
import android.widget.TextView
import androidx.test.annotation.UiThreadTest
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.tasks.R
import kotlin.math.abs
import kotlin.math.roundToInt

@RunWith(AndroidJUnit4::class)
class WidgetRowAlignmentTest {
    @Test
    @UiThreadTest
    fun firstLineIsCenteredWithCheckboxAcrossFontSizesAndSpacing() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val density = context.resources.displayMetrics.density
        for (size in 10..22) {
            for (spacing in listOf(0, 6, 12, 24)) {
                for (multiline in listOf(false, true)) {
                    val padding = (spacing * density).roundToInt()
                    val row = createRow(context, size, padding, multiline, true)
                    val anchor = row.findViewById<TextView>(R.id.widget_title_line)
                    val title = row.findViewById<TextView>(R.id.widget_text)
                    val checkbox = row.findViewById<ImageView>(R.id.widget_complete_box)
                    val content = row.findViewById<View>(R.id.widget_row_content)
                    val label = "font=$size spacing=$spacing multiline=$multiline"

                    assertEquals(label, anchor.top + anchor.baseline, title.top + title.baseline)
                    assertEquals(label, anchor.top, checkbox.top)
                    assertEquals(label, anchor.bottom, checkbox.bottom)
                    val firstLineCenter = title.top + title.totalPaddingTop +
                        (title.layout.getLineTop(0) + title.layout.getLineBottom(0)) / 2f
                    val checkboxCenter = (checkbox.top + checkbox.bottom) / 2f
                    assertTrue(label, abs(firstLineCenter - checkboxCenter) <= 2f)
                    assertEquals(label, padding, content.paddingTop)
                    assertEquals(label, padding, content.paddingBottom)
                    assertEquals(label, if (multiline) 2 else 1, title.lineCount)
                }
            }
        }
    }

    @Test
    @UiThreadTest
    fun hiddenCheckboxDoesNotReserveExtraHeight() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val row = createRow(context, 10, 0, false, false)
        val anchor = row.findViewById<TextView>(R.id.widget_title_line)
        val title = row.findViewById<TextView>(R.id.widget_text)
        val content = row.findViewById<View>(R.id.widget_row_content)
        assertEquals(title.height, anchor.height)
        assertEquals(title.height, content.height)
    }

    private fun createRow(
        context: Context,
        size: Int,
        padding: Int,
        multiline: Boolean,
        showCheckbox: Boolean,
    ): View {
        val icon = if (showCheckbox) R.drawable.ic_outline_check_box_outline_blank_24px else 0
        val hPad = context.resources.getDimensionPixelSize(R.dimen.widget_padding)
        val row = RemoteViews(context.packageName, R.layout.widget_row).apply {
            setTextViewTextSize(R.id.widget_title_line, TypedValue.COMPLEX_UNIT_SP, size.toFloat())
            setTextViewTextSize(R.id.widget_text, TypedValue.COMPLEX_UNIT_SP, size.toFloat())
            setTextViewText(R.id.widget_text, if (multiline) "Hx first line\nHx second line" else "Hx")
            setInt(R.id.widget_text, "setMaxLines", if (multiline) Int.MAX_VALUE else 1)
            setTextViewCompoundDrawables(R.id.widget_title_line, icon, 0, 0, 0)
            setImageViewResource(R.id.widget_complete_box, icon)
            setViewPadding(R.id.widget_complete_box, hPad, 0, if (showCheckbox) hPad else 0, 0)
            if (!showCheckbox) {
                setInt(R.id.widget_complete_box, "setBackgroundResource", 0)
            }
            setViewPadding(R.id.widget_text, 0, 0, hPad, 0)
            setViewPadding(R.id.widget_row_content, 0, padding, 0, padding)
            setViewVisibility(R.id.widget_description, View.GONE)
            setViewVisibility(R.id.widget_due_end, View.GONE)
            setViewVisibility(R.id.widget_due_bottom, View.GONE)
            setViewVisibility(R.id.divider, View.GONE)
        }.apply(context, FrameLayout(context))

        val width = (600 * context.resources.displayMetrics.density).roundToInt()
        row.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        row.layout(0, 0, row.measuredWidth, row.measuredHeight)
        return row
    }
}
