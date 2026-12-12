package com.sprizen.uashoppingcenter.Activities

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.AnimationUtils
import android.widget.LinearLayout
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.sprizen.uashoppingcenter.R

class SplashActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())
    private val navigateRunnable = Runnable {
        if (isFinishing || isDestroyed) return@Runnable
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)
        enableEdgeToEdge()

        val logo = findViewById<LinearLayout>(R.id.linearLayout)

        val animation =
            AnimationUtils.loadAnimation(this, R.anim.zoom_in_out)

        logo.startAnimation(animation)

        handler.postDelayed(navigateRunnable, 2000)
    }

    override fun onDestroy() {
        // Do not launch Login after the user leaves or the activity is recreated.
        handler.removeCallbacks(navigateRunnable)
        super.onDestroy()
    }
}
