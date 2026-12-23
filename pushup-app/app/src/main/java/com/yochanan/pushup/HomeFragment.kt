package com.yochanan.pushup

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.yochanan.pushup.databinding.FragmentHomeBinding
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

class HomeFragment : Fragment() {
    private var _b: FragmentHomeBinding? = null
    private val b get() = _b!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = FragmentHomeBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        b.minusBtn.setOnClickListener { Store.addToday(requireContext(), -1); refresh() }
        b.plus1Btn.setOnClickListener { Store.addToday(requireContext(), 1); refresh() }
        b.plus5Btn.setOnClickListener { Store.addToday(requireContext(), 5); refresh() }
        b.plus10Btn.setOnClickListener { Store.addToday(requireContext(), 10); refresh() }
        b.startWorkoutBtn.setOnClickListener { (activity as? MainActivity)?.goToWorkout() }
    }

    override fun onResume() { super.onResume(); refresh() }
    override fun onDestroyView() { super.onDestroyView(); _b = null }

    private fun refresh() {
        val ctx = requireContext()
        val today = LocalDate.now()
        val target = Challenge.todayTarget()
        val done = Store.countFor(ctx, today)
        val day = Challenge.dayNumber(today)
        b.greeting.text = "שלום ${Store.name(ctx)} 💪"
        b.dayInfo.text = when {
            day < 1 -> "האתגר מתחיל ב־1.1.2027 · עוד ${1 - day} ימים · היום אימון"
            day > 365 -> "האתגר הסתיים · כל הכבוד!"
            else -> "יום $day מתוך 365 · ${today.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))}"
        }
        b.ring.accent = Store.accent(ctx)
        b.ring.fraction = if (target == 0) 1f else done.toFloat() / target
        b.ring.centerText = "$done"
        b.ring.subText = "מתוך $target"
        b.status.text = when {
            done >= target -> "היעד הושג להיום! ✓"
            done == 0 -> "עוד לא התחלת היום. שכיבה אחת וזה מתחיל."
            else -> "עוד ${target - done} וסיימת להיום"
        }
        b.stats.text = "🔥 רצף: ${Challenge.streak(ctx)} ימים   ·   סה״כ: ${Challenge.totalDone(ctx)} שכיבות"
        buildWeekStrip(today)
    }

    private fun buildWeekStrip(today: LocalDate) {
        val ctx = requireContext()
        b.weekStrip.removeAllViews()
        val sunday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
        val names = listOf("א׳", "ב׳", "ג׳", "ד׳", "ה׳", "ו׳", "ש׳")
        for (i in 0..6) {
            val date = sunday.plusDays(i.toLong())
            val done = Store.countFor(ctx, date)
            val target = Challenge.targetFor(date)
            val cell = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins(4, 0, 4, 0)
                }
                setPadding(4, 12, 4, 12)
                background = android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                    cornerRadius = 16f
                    setColor(when {
                        date == today -> Color.parseColor("#1C2A38")
                        else -> Color.TRANSPARENT
                    })
                }
            }
            cell.addView(TextView(ctx).apply {
                text = names[i]; gravity = Gravity.CENTER; textSize = 13f
                setTextColor(Color.parseColor("#9AA7B4"))
            })
            cell.addView(TextView(ctx).apply {
                text = when {
                    done >= target && done > 0 -> "✓"
                    done > 0 -> "$done"
                    date.isAfter(today) -> "·"
                    else -> "—"
                }
                gravity = Gravity.CENTER; textSize = 17f; typeface = Typeface.DEFAULT_BOLD
                setTextColor(when {
                    done >= target && done > 0 -> Store.accent(ctx)
                    done > 0 -> Color.WHITE
                    else -> Color.parseColor("#5A6B7A")
                })
            })
            cell.addView(TextView(ctx).apply {
                text = "${date.dayOfMonth}"; gravity = Gravity.CENTER; textSize = 11f
                setTextColor(Color.parseColor("#5A6B7A"))
            })
            b.weekStrip.addView(cell)
        }
    }
}
