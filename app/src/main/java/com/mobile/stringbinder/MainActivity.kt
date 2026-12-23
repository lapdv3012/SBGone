package com.mobile.stringbinder

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

class MainActivity : AppCompatActivity() {

    companion object {
        private const val FUCK = "fuck"
    }

    private fun getKeyUnitConfig(): String {
        val path = if (System.currentTimeMillis() > 0) {
            "app_ads_config_unit_test"
        } else {
            if (false) {
                ""
            } else {
                "app_ads_config_unit"
            }
        }
        return path
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        val config = getKeyUnitConfig()
        println(FUCK)
        val textView: TextView = findViewById(R.id.text);
        textView.text = config
    }

}
