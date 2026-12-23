package com.yochanan.pushup

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.snackbar.Snackbar
import com.yochanan.pushup.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var b: ActivityMainBinding
    private var currentId = R.id.nav_home

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)
        if (savedInstanceState == null) show(HomeFragment(), R.id.nav_home)
        autoCheckUpdate()
        b.bottomNav.setOnItemSelectedListener { item ->
            if (item.itemId != currentId) {
                show(when (item.itemId) {
                    R.id.nav_workout -> WorkoutFragment()
                    R.id.nav_calendar -> CalendarFragment()
                    R.id.nav_more -> MoreFragment()
                    else -> HomeFragment()
                }, item.itemId)
            }
            true
        }
    }

    fun goToWorkout() { b.bottomNav.selectedItemId = R.id.nav_workout }
    fun goToMore() { b.bottomNav.selectedItemId = R.id.nav_more }

    /** בדיקת עדכון שקטה בפתיחה, לכל היותר פעם ב־6 שעות, בלי להציק. */
    private fun autoCheckUpdate() {
        if (!Store.autoUpdateCheck(this)) return
        val sixHours = 6 * 60 * 60 * 1000L
        if (System.currentTimeMillis() - Store.lastUpdateCheck(this) < sixHours) return
        Updater.check(this) { info, _ ->
            if (info != null && Updater.isNewer(info.version, Updater.installedVersion(this))) {
                Snackbar.make(b.root, "יש גרסה חדשה: ${info.version}", Snackbar.LENGTH_LONG)
                    .setAction("עדכן") { goToMore() }
                    .show()
            }
        }
    }

    private fun show(fragment: Fragment, id: Int) {
        currentId = id
        supportFragmentManager.beginTransaction()
            .replace(R.id.container, fragment).commit()
    }
}
