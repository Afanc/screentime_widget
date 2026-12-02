package com.example.screentimerbar

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var goalInput: EditText

    override fun onResume() {
        super.onResume()
        ScreenTimeWidgetProvider.updateAll(this)
    }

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
            text = "Unfilled bar appearance"
            textSize = 16f
            setPadding(0, 16, 0, 0)
        })
        val trackModeGroup = RadioGroup(this).apply { orientation = RadioGroup.HORIZONTAL }
        val fixedTrackButton = RadioButton(this).apply {
            text = "Fixed opacity"
            id = View.generateViewId()
        }
        val gradualTrackButton = RadioButton(this).apply {
            text = "Gradual opacity"
            id = View.generateViewId()
        }
        trackModeGroup.addView(fixedTrackButton)
        trackModeGroup.addView(gradualTrackButton)
        val gradualTrack = prefs.getBoolean(KEY_GRADUAL_TRACK, false)
        trackModeGroup.check(if (gradualTrack) gradualTrackButton.id else fixedTrackButton.id)
        root.addView(trackModeGroup)

        val fixedTrackControls = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val trackOpacityValue = TextView(this).apply { textSize = 13f }
        val trackOpacitySlider = SeekBar(this).apply {
            max = 100
            progress = prefs.getInt(KEY_EMPTY_TRACK_OPACITY, 35).coerceIn(0, 100)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    trackOpacityValue.text = "$progress% white when the bar has started filling"
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }
        trackOpacityValue.text = "${trackOpacitySlider.progress}% white when the bar has started filling"
        fixedTrackControls.addView(trackOpacitySlider)
        fixedTrackControls.addView(trackOpacityValue)
        root.addView(fixedTrackControls)

        val gradualTrackControls = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val fullTrackValue = TextView(this).apply { textSize = 13f }
        val fullTrackSlider = SeekBar(this).apply {
            max = 90
            progress = prefs.getInt(KEY_FULL_TRACK_AT_PERCENT, 70).coerceIn(10, 100) - 10
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    fullTrackValue.text = "Fully white at ${progress + 10}% of the goal"
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }
        fullTrackValue.text = "Fully white at ${fullTrackSlider.progress + 10}% of the goal"
        gradualTrackControls.addView(fullTrackSlider)
        gradualTrackControls.addView(fullTrackValue)
        root.addView(gradualTrackControls)
        fixedTrackControls.visibility = if (gradualTrack) View.GONE else View.VISIBLE
        gradualTrackControls.visibility = if (gradualTrack) View.VISIBLE else View.GONE
        trackModeGroup.setOnCheckedChangeListener { _, checkedId ->
            fixedTrackControls.visibility = if (checkedId == fixedTrackButton.id) View.VISIBLE else View.GONE
            gradualTrackControls.visibility = if (checkedId == gradualTrackButton.id) View.VISIBLE else View.GONE
        }
        root.addView(TextView(this).apply {
            text = "At 0%, the bar interior stays clear in either mode; the white outline stays visible."
            textSize = 13f
            setPadding(0, 8, 0, 8)
        })

        root.addView(TextView(this).apply {
            text = "Time position above bar"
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

        val showCurrent = Switch(this).apply {
            text = "Show current time"
            isChecked = prefs.getBoolean(KEY_SHOW_CURRENT, true)
        }
        root.addView(showCurrent)
        val showTarget = Switch(this).apply {
            text = "Show daily target"
            isChecked = prefs.getBoolean(KEY_SHOW_TARGET, true)
            setPadding(0, 0, 0, 16)
        }
        root.addView(showTarget)

        root.addView(TextView(this).apply {
            text = "Text color"
            textSize = 16f
        })
        val colorAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, TEXT_COLOR_NAMES).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        val colorPicker = Spinner(this).apply {
            adapter = colorAdapter
            setSelection(
                TEXT_COLORS.indexOf(prefs.getInt(KEY_TEXT_COLOR, TEXT_COLORS[0])).coerceAtLeast(0)
            )
        }
        root.addView(colorPicker)

        root.addView(TextView(this).apply {
            text = "Time font size (title is 2 sp larger)"
            textSize = 16f
            setPadding(0, 16, 0, 0)
        })
        val sizeValue = TextView(this).apply { textSize = 13f }
        val sizeSlider = SeekBar(this).apply {
            max = 10
            progress = prefs.getInt(KEY_TEXT_SIZE, 12).coerceIn(10, 20) - 10
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    sizeValue.text = "${progress + 10} sp"
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }
        sizeValue.text = "${sizeSlider.progress + 10} sp"
        root.addView(sizeSlider)
        root.addView(sizeValue)

        val boldText = Switch(this).apply {
            text = "Bold text"
            isChecked = prefs.getBoolean(KEY_BOLD_TEXT, false)
            setPadding(0, 16, 0, 0)
        }
        root.addView(boldText)
        val shadeText = Switch(this).apply {
            text = "Shade behind text"
            isChecked = prefs.getBoolean(KEY_SHADE_TEXT, false)
            setPadding(0, 0, 0, 16)
        }
        root.addView(shadeText)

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
                        .putBoolean(KEY_GRADUAL_TRACK, trackModeGroup.checkedRadioButtonId == gradualTrackButton.id)
                        .putInt(KEY_EMPTY_TRACK_OPACITY, trackOpacitySlider.progress)
                        .putInt(KEY_FULL_TRACK_AT_PERCENT, fullTrackSlider.progress + 10)
                        .putBoolean(KEY_TIME_ON_RIGHT, positionGroup.checkedRadioButtonId == rightButton.id)
                        .putBoolean(KEY_SHOW_TITLE, showTitle.isChecked)
                        .putBoolean(KEY_SHOW_CURRENT, showCurrent.isChecked)
                        .putBoolean(KEY_SHOW_TARGET, showTarget.isChecked)
                        .putInt(
                            KEY_TEXT_COLOR,
                            TEXT_COLORS[colorPicker.selectedItemPosition.coerceIn(0, TEXT_COLORS.lastIndex)]
                        )
                        .putInt(KEY_TEXT_SIZE, sizeSlider.progress + 10)
                        .putBoolean(KEY_BOLD_TEXT, boldText.isChecked)
                        .putBoolean(KEY_SHADE_TEXT, shadeText.isChecked)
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
        const val KEY_GRADUAL_TRACK = "gradual_track"
        const val KEY_EMPTY_TRACK_OPACITY = "empty_track_opacity"
        const val KEY_FULL_TRACK_AT_PERCENT = "full_track_at_percent"
        const val KEY_TIME_ON_RIGHT = "time_on_right"
        const val KEY_SHOW_TITLE = "show_title"
        const val KEY_SHOW_CURRENT = "show_current"
        const val KEY_SHOW_TARGET = "show_target"
        const val KEY_TEXT_COLOR = "text_color"
        const val KEY_TEXT_SIZE = "text_size"
        const val KEY_BOLD_TEXT = "bold_text"
        const val KEY_SHADE_TEXT = "shade_text"
        val TEXT_COLOR_NAMES = arrayOf("Dark", "Black", "White", "Blue", "Red")
        val TEXT_COLORS = intArrayOf(
            0xFF202124.toInt(),
            0xFF000000.toInt(),
            0xFFFFFFFF.toInt(),
            0xFF2058A5.toInt(),
            0xFFB3261E.toInt()
        )
    }
}
