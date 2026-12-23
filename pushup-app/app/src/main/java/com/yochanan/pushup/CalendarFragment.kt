package com.yochanan.pushup

import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.yochanan.pushup.databinding.FragmentCalendarBinding
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class CalendarFragment : Fragment() {
    private var _b: FragmentCalendarBinding? = null
    private val b get() = _b!!
    private var month: YearMonth = YearMonth.from(
        if (LocalDate.now().isBefore(Challenge.START)) Challenge.START else LocalDate.now())

    private val monthNames = listOf("ינואר", "פברואר", "מרץ", "אפריל", "מאי", "יוני",
        "יולי", "אוגוסט", "ספטמבר", "אוקטובר", "נובמבר", "דצמבר")

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = FragmentCalendarBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        b.prevMonthBtn.setOnClickListener { month = month.minusMonths(1); render() }
        b.nextMonthBtn.setOnClickListener { month = month.plusMonths(1); render() }
        render()
    }

    override fun onResume() { super.onResume(); if (_b != null) render() }
    override fun onDestroyView() { super.onDestroyView(); _b = null }

    private fun render() {
        val ctx = requireContext()
        val today = LocalDate.now()
        b.monthTitle.text = "${monthNames[month.monthValue - 1]} ${month.year}"
        var doneDays = 0; var total = 0
        for (d in 1..month.lengthOfMonth()) {
            val date = month.atDay(d)
            total += Store.countFor(ctx, date)
            if (Challenge.isDone(ctx, date)) doneDays++
        }
        b.monthSummary.text = "הושלמו $doneDays ימים · סה״כ $total שכיבות החודש"

        b.weekdayHeader.removeAllViews()
        for (name in listOf("א׳", "ב׳", "ג׳", "ד׳", "ה׳", "ו׳", "ש׳")) {
            b.weekdayHeader.addView(TextView(ctx).apply {
                text = name; gravity = Gravity.CENTER; textSize = 13f
                setTextColor(Color.parseColor("#9AA7B4"))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
        }

        b.grid.removeAllViews()
        val first = month.atDay(1)
        val startOffset = first.dayOfWeek.value % 7 // ראשון=0
        var row: LinearLayout? = null
        var col = 0
        fun newRow(): LinearLayout {
            val r = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = 8
                }
            }
            b.grid.addView(r); return r
        }
        row = newRow()
        repeat(startOffset) {
            row!!.addView(View(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
            }); col++
        }
        for (d in 1..month.lengthOfMonth()) {
            if (col == 7) { row = newRow(); col = 0 }
            val date = month.atDay(d)
            val done = Store.countFor(ctx, date)
            val target = Challenge.targetFor(date)
            val isDone = done > 0 && done >= target
            val inChallenge = !date.isBefore(Challenge.START) && !date.isAfter(Challenge.END)
            val cell = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = 4; marginEnd = 4
                }
                setPadding(4, 12, 4, 12)
                background = android.graphics.drawable.GradientDrawable().apply {
                    cornerRadius = 16f
                    setColor(when {
                        isDone -> Color.parseColor("#0F261E")
                        done > 0 -> Color.parseColor("#262214")
                        else -> Color.parseColor("#151D27")
                    })
                }
                if (date == today) {
                    background = android.graphics.drawable.GradientDrawable().apply {
                        cornerRadius = 16f
                        setColor(when {
                            isDone -> Color.parseColor("#0F261E")
                            done > 0 -> Color.parseColor("#262214")
                            else -> Color.parseColor("#151D27")
                        })
                        setStroke(3, Color.parseColor("#00E5A0"))
                    }
                }
                isClickable = true
                setOnClickListener { editDay(date) }
            }
            cell.addView(TextView(ctx).apply {
                text = "$d"; gravity = Gravity.CENTER; textSize = 15f
                typeface = if (date == today) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setTextColor(if (inChallenge || date == today) Color.WHITE else Color.parseColor("#9AA7B4"))
            })
            cell.addView(TextView(ctx).apply {
                text = when {
                    isDone -> "✓"
                    done > 0 -> "$done/$target"
                    inChallenge && !date.isAfter(today) -> "—"
                    inChallenge -> "$target"
                    else -> ""
                }
                gravity = Gravity.CENTER; textSize = 11f; typeface = Typeface.DEFAULT_BOLD
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = 4
                }
                setTextColor(when {
                    isDone -> Color.parseColor("#00E5A0")
                    done > 0 -> Color.parseColor("#FFC857")
                    else -> Color.parseColor("#9AA7B4")
                })
            })
            row!!.addView(cell); col++
        }
        while (col in 1..6) {
            row!!.addView(View(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
            }); col++
        }
    }

    private fun editDay(date: LocalDate) {
        val ctx = requireContext()
        val target = Challenge.targetFor(date)
        val countInput = EditText(ctx).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText("${Store.countFor(ctx, date)}")
            hint = "כמה שכיבות עשית (יעד: $target)"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#9AA7B4"))
            setPadding(32, 28, 32, 28)
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = 16f
                setColor(Color.parseColor("#0B0F14"))
                setStroke(2, Color.parseColor("#263544"))
            }
        }
        val noteInput = EditText(ctx).apply {
            setText(Store.noteFor(ctx, date)); hint = "הערה (לא חובה)"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#9AA7B4"))
            setPadding(32, 28, 32, 28)
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = 16f
                setColor(Color.parseColor("#0B0F14"))
                setStroke(2, Color.parseColor("#263544"))
            }
        }
        val box = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL; setPadding(48, 24, 48, 24)
            addView(countInput)
            addView(noteInput, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 16
            })
        }
        val dialog = AlertDialog.Builder(ctx, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle("רישום ${date.dayOfMonth}/${date.monthValue}/${date.year}")
            .setView(box)
            .setPositiveButton("שמירה") { _, _ ->
                Store.setCount(ctx, date, countInput.text.toString().toIntOrNull() ?: 0)
                Store.setNote(ctx, date, noteInput.text.toString())
                render()
            }
            .setNegativeButton("ביטול", null)
            .show()
        
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setTextColor(Color.parseColor("#00E5A0"))
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor(Color.parseColor("#9AA7B4"))
    }
}
