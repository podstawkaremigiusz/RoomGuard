package com.remek.inzynierka

import android.annotation.SuppressLint
import android.os.Bundle
import android.util.Log
import android.view.MotionEvent
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.remek.inzynierka.databinding.ActivityCameraBinding
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException

class CameraActivity : BaseActivity() {

    companion object {
        // TODO: Replace with your Flask server IP address
        internal const val FLASK_SERVER_IP = "YOUR_FLASK_SERVER_IP"
        internal const val FLASK_PORT = "5000"
        private const val SERVO_MOVE_DELAY_MS = 150L
    }

    private lateinit var binding: ActivityCameraBinding
    private val httpClient = OkHttpClient()
    private var servoJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCameraBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.title = "Podgląd na Żywo"

        if (FLASK_SERVER_IP == "YOUR_FLASK_SERVER_IP") {
            Toast.makeText(this, "Skonfiguruj adres IP serwera Flask w CameraActivity!", Toast.LENGTH_LONG).show()
        }

        setupWebView()
        setupServoControlButtons()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        binding.cameraWebView.apply {
            settings.javaScriptEnabled = true
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            webViewClient = WebViewClient()
            
            if (FLASK_SERVER_IP != "YOUR_FLASK_SERVER_IP") {
                val streamUrl = "http://$FLASK_SERVER_IP:$FLASK_PORT/video"
                loadUrl(streamUrl)
            }

            if (isDarkMode()) {
                setBackgroundColor(0xFF212121.toInt())
            } else {
                setBackgroundColor(0xFFFFFFFF.toInt())
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupServoControlButtons() {
        binding.buttonServoUp.setOnTouchListener { _, event ->
            handleServoTouch(event, "v", -1)
            true
        }
        binding.buttonServoDown.setOnTouchListener { _, event ->
            handleServoTouch(event, "v", 1)
            true
        }
        binding.buttonServoLeft.setOnTouchListener { _, event ->
            handleServoTouch(event, "h", -1)
            true
        }
        binding.buttonServoRight.setOnTouchListener { _, event ->
            handleServoTouch(event, "h", 1)
            true
        }
    }

    private fun handleServoTouch(event: MotionEvent, axis: String, direction: Int) {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                servoJob?.cancel()
                servoJob = lifecycleScope.launch {
                    while (true) {
                        sendServoCommand(axis, direction)
                        delay(SERVO_MOVE_DELAY_MS)
                    }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                servoJob?.cancel()
            }
        }
    }

    private fun sendServoCommand(axis: String, dir: Int) {
        if (MainActivity.ESP32_IP == "YOUR_ESP32_IP") return

        val url = "http://${MainActivity.ESP32_IP}/servo_${axis}_step?dir=$dir"
        val request = Request.Builder().url(url).build()

        httpClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Log.e("SERVO_CONTROL", "Błąd połączenia: ", e)
            }

            override fun onResponse(call: Call, response: Response) {
                if (!response.isSuccessful) {
                    Log.e("SERVO_CONTROL", "Błąd odpowiedzi serwera: ${response.code}")
                }
                response.close()
            }
        })
    }

    override fun onDestroy() {
        binding.cameraWebView.destroy()
        super.onDestroy()
    }
}