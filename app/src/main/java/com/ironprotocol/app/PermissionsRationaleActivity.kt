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
            text = "Iron Protocol — Health Connect"
            textSize = 22f
            setTextColor(Color.parseColor("#f7f7f8"))
        }
        val body = TextView(this).apply {
            text = "\nIron Protocol stays 100% local on your device.\n\n" +
                "- Write Exercise & Distance: logs completed strength, mobility, and run sessions to Health Connect so they appear in Google Fit.\n" +
                "- Read Exercise & Distance: pulls runs tracked in Google Fit into Iron Protocol automatically.\n\n" +
                "No health data is sent to any external server."
            textSize = 15f
            setTextColor(Color.parseColor("#a6a6ae"))
        }
        layout.addView(title)
        layout.addView(body)
        setContentView(layout)
    }
}
