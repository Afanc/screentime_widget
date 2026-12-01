package com.example.screentimerbar

import android.app.Activity
import android.app.AppOpsManager
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var goalInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 36, 28, 24)
        }
        root.addView(TextView(this).apply {
            text = "Screen Time Bar"
            textSize = 24f
        })
        root.addView(TextView(this).apply {
            text = "A single bar showing today's total screen usage."
            textSize = 15f
            setPadding(0, 8, 0, 24)
        })

        root.addView(TextView(this).apply {
            text = "Daily goal (hours)"
            textSize = 16f
        })
        goalInput = EditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(prefs.getFloat(KEY_GOAL_HOURS, 4f).toString().removeSuffix(".0"))
            hint = "4"
        }
        root.addView(goalInput, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        root.addView(TextView(this).apply {
            text = "Colour thresholds: green below 75%, yellow 75–100%, red above 100%."
            textSize = 13f
            setPadding(0, 8, 0, 24)
        })

        root.addView(Button(this).apply {
            text = "Save goal"
            setOnClickListener {
                val hours = goalInput.text.toString().toFloatOrNull()
                if (hours == null || hours <= 0f || hours > 24f) {
                    Toast.makeText(this@MainActivity, "Enter a goal between 0 and 24 hours.", Toast.LENGTH_SHORT).show()
                } else {
                    prefs.edit().putFloat(KEY_GOAL_HOURS, hours).apply()
                    ScreenTimeWidgetProvider.updateAll(this@MainActivity)
                    Toast.makeText(this@MainActivity, "Goal saved.", Toast.LENGTH_SHORT).show()
                }
            }
        })

        root.addView(Button(this).apply {
            text = "Grant usage access"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            }
        })
        root.addView(TextView(this).apply {
            text = "After enabling access for Screen Time Bar, add the widget from your home-screen widget picker. Android requires this permission so the bar can read daily app-usage totals."
            textSize = 13f
            setPadding(0, 16, 0, 0)
        })
        root.gravity = Gravity.TOP
        setContentView(root)
    }

    companion object {
        const val PREFS = "screen_time_bar"
        const val KEY_GOAL_HOURS = "goal_hours"
    }
}
