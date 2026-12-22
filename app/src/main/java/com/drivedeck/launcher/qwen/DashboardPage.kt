package com.drivedeck.launcher.qwen

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

class DashboardPage(context: Context) : LinearLayout(context) {

    init {
        orientation = VERTICAL
        setPadding(dp(20), dp(16), dp(20), dp(16))
        background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.parseColor("#0B1220"), Color.parseColor("#0F172A")))

        // Top row: Speed, Trip, Performance
        val topRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f).apply { bottomMargin = dp(12) }
        }

        // GPS Speed Card
        val speedCard = glassCard(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f).apply { marginEnd = dp(12) }
            orientation = VERTICAL
            gravity = Gravity.CENTER
        }
        speedCard.addView(TextView(context).apply {
            text = "GPS Speed"; textSize = 18f; setTextColor(Color.parseColor("#94A3B8"))
            setTypeface(null, Typeface.BOLD); setPadding(0, 0, 0, dp(16))
        })
        val speedGauge = CircularGauge(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(180), dp(180))
            value = 72f; maxValue = 200f; unit = "km/h"
        }
        speedCard.addView(speedGauge)
        topRow.addView(speedCard)

        // Trip Computer Card
        val tripCard = glassCard(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f).apply { marginEnd = dp(12) }
            orientation = VERTICAL
        }
        tripCard.addView(TextView(context).apply {
            text = "Trip Computer"; textSize = 18f; setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD); setPadding(0, 0, 0, dp(16))
        })
        tripCard.addView(tripRow(context, "Avg", "3.5", "mi/kWh"))
        tripCard.addView(tripRow(context, "Today", "42.1", "mi"))
        tripCard.addView(tripRow(context, "Energy", "12.4", "kWh"))
        tripCard.addView(tripRow(context, "Regen", "3.1", "kWh"))
        topRow.addView(tripCard)

        // Performance Card
        val perfCard = glassCard(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
            orientation = VERTICAL
        }
        perfCard.addView(TextView(context).apply {
            text = "Performance"; textSize = 18f; setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD); setPadding(0, 0, 0, dp(16))
        })
        perfCard.addView(TextView(context).apply {
            text = "Power Output"; textSize = 14f; setTextColor(Color.parseColor("#94A3B8"))
        })
        perfCard.addView(TextView(context).apply {
            text = "245 kW"; textSize = 32f; setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD); gravity = Gravity.END
        })
        val chart = BarChart(context).apply {
            layoutParams = LinearLayout.LayoutParams(-1, dp(100)).apply { topMargin = dp(12) }
            data = listOf(30f, 45f, 60f, 80f, 95f, 110f, 130f, 145f, 160f, 175f, 190f, 200f, 210f, 220f, 230f, 240f, 245f, 240f, 235f, 230f)
        }
        perfCard.addView(chart)
        topRow.addView(perfCard)

        addView(topRow)

        // Bottom row: Diagnostics, Now Playing
        val bottomRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
        }

        // Diagnostics Card
        val diagCard = glassCard(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f).apply { marginEnd = dp(12) }
            orientation = VERTICAL
        }
        diagCard.addView(TextView(context).apply {
            text = "Diagnostics & Maintenance"; textSize = 18f; setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD); setPadding(0, 0, 0, dp(16))
        })
        diagCard.addView(diagRow(context, "🔧", "Next Service", "In 1,240 mi"))
        diagCard.addView(diagRow(context, "💧", "Oil Level", "Normal - 4.5L"))
        diagCard.addView(diagRow(context, "🔋", "12V Battery", "12.6V - Healthy"))
        diagCard.addView(diagRow(context, "⚙️", "Tire Rotation", "Due in 4,500 mi"))
        bottomRow.addView(diagCard)

        // Now Playing Card
        val musicCard = glassCard(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
            orientation = VERTICAL
        }
        musicCard.addView(TextView(context).apply {
            text = "Now Playing"; textSize = 18f; setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD); setPadding(0, 0, 0, dp(16))
        })
        val musicRow = LinearLayout(context).apply {
            orientation = HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        }
        val albumArt = ImageView(context).apply {
            setImageResource(R.drawable.ic_music)
            layoutParams = LinearLayout.LayoutParams(dp(80), dp(80))
            background = GradientDrawable().apply {
                cornerRadius = dp(8).toFloat()
                setColor(Color.parseColor("#1E293B"))
            }
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        musicRow.addView(albumArt)
        val musicInfo = LinearLayout(context).apply {
            orientation = VERTICAL; setPadding(dp(16), 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
        }
        musicInfo.addView(TextView(context).apply {
            text = "Midnight Drive"; textSize = 20f; setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD)
        })
        musicInfo.addView(TextView(context).apply {
            text = "SynthWave Collective"; textSize = 14f; setTextColor(Color.parseColor("#94A3B8"))
        })
        musicRow.addView(musicInfo)
        musicCard.addView(musicRow)
        bottomRow.addView(musicCard)

        addView(bottomRow)
    }

    private fun glassCard(ctx: Context): LinearLayout {
        return LinearLayout(ctx).apply {
            background = GradientDrawable().apply {
                cornerRadius = dp(20).toFloat()
                setColor(Color.argb(60, 30, 41, 59))
                setStroke(dp(1), Color.argb(40, 96, 165, 250))
            }
            setPadding(dp(20), dp(20), dp(20), dp(20))
            elevation = dp(8).toFloat()
        }
    }

    private fun tripRow(ctx: Context, label: String, value: String, unit: String): LinearLayout {
        return LinearLayout(ctx).apply {
            orientation = HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, dp(8))
        }.also {
            it.addView(TextView(ctx).apply {
                text = label; textSize = 14f; setTextColor(Color.parseColor("#94A3B8"))
                layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
            })
            it.addView(TextView(ctx).apply {
                text = "$value $unit"; textSize = 16f; setTextColor(Color.WHITE)
                setTypeface(null, Typeface.BOLD)
            })
        }
    }

    private fun diagRow(ctx: Context, icon: String, label: String, value: String): LinearLayout {
        return LinearLayout(ctx).apply {
            orientation = HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, dp(10))
        }.also {
            it.addView(TextView(ctx).apply {
                text = icon; textSize = 20f; setPadding(0, 0, dp(12), 0)
            })
            it.addView(TextView(ctx).apply {
                text = label; textSize = 14f; setTextColor(Color.parseColor("#94A3B8"))
                layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
            })
            it.addView(TextView(ctx).apply {
                text = value; textSize = 14f; setTextColor(Color.WHITE)
            })
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
