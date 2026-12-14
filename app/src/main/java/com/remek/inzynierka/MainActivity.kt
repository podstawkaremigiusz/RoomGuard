package com.remek.inzynierka

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.switchmaterial.SwitchMaterial
import okhttp3.*
import java.io.IOException

class MainActivity : BaseActivity() {

    companion object {
        // TODO: Replace with your ESP32 IP address
        const val ESP32_IP = "YOUR_ESP32_IP"
        private const val TAG = "MainActivity"
    }

    private val httpClient = OkHttpClient()
    private val handler = Handler(Looper.getMainLooper())
    private var statusCheckRunnable: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        handleDeepLink(intent)

        val alarmText: TextView = findViewById(R.id.alarmText)
        val blinkAnim = AnimationUtils.loadAnimation(this, R.anim.blink_anim)

        val darkModeSwitch: SwitchMaterial = findViewById(R.id.darkModeSwitch)
        darkModeSwitch.isChecked = sharedPreferences.getBoolean(DARK_MODE_KEY, false)

        // Ustawienie początkowego koloru tekstu przy starcie aktywności
        darkModeSwitch.setTextColor(if (darkModeSwitch.isChecked) Color.WHITE else Color.BLACK)

        darkModeSwitch.setOnCheckedChangeListener { _, isChecked ->
            // Ręczne ustawienie koloru tekstu w zależności od stanu
            darkModeSwitch.setTextColor(if (isChecked) Color.WHITE else Color.BLACK)

            vibrate()
            sharedPreferences.edit().putBoolean(DARK_MODE_KEY, isChecked).apply()
            recreate()
        }

        val buttonArm: Button = findViewById(R.id.buttonArm)
        val buttonDisarm: Button = findViewById(R.id.buttonDisarm)
        val buttonGoToCamera: Button = findViewById(R.id.buttonGoToCamera)
        val buttonGoToStatus: Button = findViewById(R.id.buttonGoToStatus)
        val buttonGoToRecordings: Button = findViewById(R.id.buttonGoToRecordings)

        val isAlarmMode = sharedPreferences.getBoolean(ALARM_MODE_KEY, false)
        findViewById<View>(R.id.buttons_container).isActivated = isAlarmMode

        buttonArm.setOnClickListener { 
            vibrate()
            sendEspCommand("/uzbroj", true)
        }

        buttonDisarm.setOnClickListener { 
            vibrate()
            sendEspCommand("/rozbroj", false)
        }

        buttonGoToCamera.setOnClickListener { 
            vibrate()
            startActivity(Intent(this, CameraActivity::class.java)) 
        }
        buttonGoToStatus.setOnClickListener { 
            vibrate()
            startActivity(Intent(this, StatusActivity::class.java)) 
        }
        buttonGoToRecordings.setOnClickListener { 
            vibrate()
            startActivity(Intent(this, RecordingsActivity::class.java)) 
        }

        statusCheckRunnable = object : Runnable {
            override fun run() {
                checkSystemStatus(alarmText, blinkAnim)
                handler.postDelayed(this, 5000)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLink(intent)
    }

    private fun handleDeepLink(intent: Intent) {
        val action: String? = intent.action
        val data: Uri? = intent.data

        if (action == Intent.ACTION_VIEW && data != null) {
            Log.d(TAG, "Deep link received: $data")
            // Sprawdzamy, czy schemat to "roomguard" i host to "start"
            if (data.scheme == "roomguard" && data.host == "start") {
                sendEspCommand("/rozbroj", false)
                Toast.makeText(this, "Alarm rozbrojony przez link!", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(this, "Otrzymano link: $data", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        statusCheckRunnable?.let { handler.post(it) }
    }

    override fun onPause() {
        super.onPause()
        statusCheckRunnable?.let { handler.removeCallbacks(it) }
    }

    private fun checkSystemStatus(alarmTextView: TextView, blinkAnimation: android.view.animation.Animation) {
        if (ESP32_IP == "YOUR_ESP32_IP") return

        val url = "http://$ESP32_IP/status"
        val request = Request.Builder().url(url).build()

        httpClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) { /* Ignored */ }

            override fun onResponse(call: Call, response: Response) {
                val responseBody = response.body?.string()?.trim()
                if (response.isSuccessful && !responseBody.isNullOrEmpty()) {
                    val statusLine = responseBody.lines().firstOrNull { it.startsWith("Stan:") }
                    val status = statusLine?.substringAfter(":")?.trim()
                    runOnUiThread {
                        if (status.equals("ALARM", ignoreCase = true)) {
                            if (alarmTextView.visibility == View.GONE) {
                                alarmTextView.visibility = View.VISIBLE
                                alarmTextView.startAnimation(blinkAnimation)
                            }
                        } else {
                            alarmTextView.visibility = View.GONE
                            alarmTextView.clearAnimation()
                        }
                    }
                }
                response.close()
            }
        })
    }

    private fun setAlarmMode(isAlarm: Boolean, isSuccess: Boolean) {
        if (isSuccess) {
            sharedPreferences.edit().putBoolean(ALARM_MODE_KEY, isAlarm).apply()
            recreate()
        }
    }

    private fun sendEspCommand(endpoint: String, isArming: Boolean) {
        if (ESP32_IP == "YOUR_ESP32_IP") {
            Toast.makeText(this, "Skonfiguruj adres IP w kodzie!", Toast.LENGTH_SHORT).show()
            return
        }

        val url = "http://$ESP32_IP$endpoint"
        val request = Request.Builder().url(url).build()

        httpClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread { Toast.makeText(this@MainActivity, "BŁĄD POŁĄCZENIA: ${e.message}", Toast.LENGTH_LONG).show() }
            }

            override fun onResponse(call: Call, response: Response) {
                val responseBody = response.body?.string()
                runOnUiThread {
                    if (response.isSuccessful) {
                        Toast.makeText(this@MainActivity, "Odpowiedź ESP32: $responseBody", Toast.LENGTH_SHORT).show()
                        setAlarmMode(isArming, true)
                    } else {
                        Toast.makeText(this@MainActivity, "Błąd serwera ESP32 (kod ${response.code})", Toast.LENGTH_LONG).show()
                        setAlarmMode(isArming, false)
                    }
                }
                response.close()
            }
        })
    }
}