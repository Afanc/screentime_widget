package com.example.screentimerbar

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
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
            text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                "Today's screen-on time and your daily goal."
            } else {
                "Today's app foreground time and your daily goal."
            }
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

        root.addView(TextView(this).apply {
            text = "Background opacity"
            textSize = 16f
        })
        val opacityValue = TextView(this).apply { textSize = 13f }
        val opacitySlider = SeekBar(this).apply {
            max = 100
            progress = prefs.getInt(KEY_BACKGROUND_OPACITY, 100).coerceIn(0, 100)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    opacityValue.text = "$progress%"
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }
        opacityValue.text = "${opacitySlider.progress}%"
        root.addView(opacitySlider)
        root.addView(opacityValue)

        root.addView(TextView(this).apply {
            text = "Time position"
            textSize = 16f
            setPadding(0, 16, 0, 0)
        })
        val positionGroup = RadioGroup(this).apply { orientation = RadioGroup.HORIZONTAL }
        val leftButton = RadioButton(this).apply {
            text = "Left"
            id = android.view.View.generateViewId()
        }
        val rightButton = RadioButton(this).apply {
            text = "Right"
            id = android.view.View.generateViewId()
        }
        positionGroup.addView(leftButton)
        positionGroup.addView(rightButton)
        positionGroup.check(if (prefs.getBoolean(KEY_TIME_ON_RIGHT, false)) rightButton.id else leftButton.id)
        root.addView(positionGroup)

        val showTitle = Switch(this).apply {
            text = "Show “Total screen time” title"
            isChecked = prefs.getBoolean(KEY_SHOW_TITLE, false)
            setPadding(0, 16, 0, 16)
        }
        root.addView(showTitle)

        root.addView(Button(this).apply {
            text = "Save settings"
            setOnClickListener {
                val hours = goalInput.text.toString().toFloatOrNull()
                if (hours == null || hours <= 0f || hours > 24f) {
                    Toast.makeText(this@MainActivity, "Enter a goal between 0 and 24 hours.", Toast.LENGTH_SHORT).show()
                } else {
                    prefs.edit()
                        .putFloat(KEY_GOAL_HOURS, hours)
                        .putInt(KEY_BACKGROUND_OPACITY, opacitySlider.progress)
                        .putBoolean(KEY_TIME_ON_RIGHT, positionGroup.checkedRadioButtonId == rightButton.id)
                        .putBoolean(KEY_SHOW_TITLE, showTitle.isChecked)
                        .apply()
                    ScreenTimeWidgetProvider.updateAll(this@MainActivity)
                    Toast.makeText(this@MainActivity, "Settings saved.", Toast.LENGTH_SHORT).show()
                }
            }
        })

        root.addView(Button(this).apply {
            text = "Refresh widget now"
            setOnClickListener {
                ScreenTimeWidgetProvider.updateAll(this@MainActivity)
                Toast.makeText(this@MainActivity, "Widget refreshed.", Toast.LENGTH_SHORT).show()
            }
        })

        root.addView(Button(this).apply {
            text = "Grant usage access"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            }
        })
        root.addView(TextView(this).apply {
            text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                "After enabling access, add the widget from your home-screen widget picker. The total counts time the screen was on today. It can differ from Samsung Digital Wellbeing, which tracks app use."
            } else {
                "After enabling access, add the widget from your home-screen widget picker. On Android 8, the total uses app foreground time and can include screen-off playback."
            }
            textSize = 13f
            setPadding(0, 16, 0, 0)
        })
        root.gravity = Gravity.TOP
        setContentView(ScrollView(this).apply { addView(root) })
    }

    companion object {
        const val PREFS = "screen_time_bar"
        const val KEY_GOAL_HOURS = "goal_hours"
        const val KEY_BACKGROUND_OPACITY = "background_opacity"
        const val KEY_TIME_ON_RIGHT = "time_on_right"
        const val KEY_SHOW_TITLE = "show_title"
    }
}
