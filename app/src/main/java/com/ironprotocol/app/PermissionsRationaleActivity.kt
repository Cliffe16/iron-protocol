package com.ironprotocol.app

import android.graphics.Color
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class PermissionsRationaleActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#09090b"))
            setPadding(48, 96, 48, 48)
        }
        val title = TextView(this).apply {
            text = "How Iron Protocol uses Health Connect"
            textSize = 22f
            setTextColor(Color.parseColor("#f7f7f8"))
        }
        // Keep this accurate: Health Connect data stays on the phone, but the optional
        // Gemini features do send data to Google when you use them
        val body = TextView(this).apply {
            text = "\nWrite exercise and distance: your finished workouts and runs are saved to Health Connect, so they show in Google Fit.\n\n" +
                "Read exercise and distance: runs you record in Google Fit or another app are copied into Iron Protocol.\n\n" +
                "Read weight and body fat: weigh-ins from your scale app are added to your body scans.\n\n" +
                "Iron Protocol never sends your Health Connect data anywhere. It stays on this phone.\n\n" +
                "Two optional features use Google Gemini and only run when you tap them. Reading a scale screenshot sends that image to Google. " +
                "The monthly AI review sends that month's numbers (sessions, lifts, runs, readiness and body measurements) and any earlier saved reviews to Google. " +
                "Without a Gemini key, nothing is sent."
            textSize = 15f
            setTextColor(Color.parseColor("#a6a6ae"))
        }
        layout.addView(title)
        layout.addView(body)
        setContentView(layout)
    }
}
