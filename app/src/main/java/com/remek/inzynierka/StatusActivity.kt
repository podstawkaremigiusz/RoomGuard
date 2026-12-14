package com.remek.inzynierka

import android.os.Bundle
import android.view.View
import com.remek.inzynierka.databinding.ActivityStatusBinding
import okhttp3.*
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StatusActivity : BaseActivity() {

    private lateinit var binding: ActivityStatusBinding
    private val httpClient = OkHttpClient()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStatusBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.title = "Status Pomieszczenia"

        binding.buttonRefreshStatus.setOnClickListener {
            vibrate()
            fetchStatus()
        }

        binding.buttonRetry.setOnClickListener {
            vibrate()
            fetchStatus()
        }
    }

    override fun onResume() {
        super.onResume()
        fetchStatus()
    }

    private fun fetchStatus() {
        showLoadingState()

        // Powrót do używania adresu IP z MainActivity
        val url = "http://${MainActivity.ESP32_IP}/status"
        val request = Request.Builder().url(url).build()

        httpClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    showErrorState()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val responseBody = response.body?.string()
                runOnUiThread {
                    if (response.isSuccessful && !responseBody.isNullOrEmpty()) {
                        updateUi(responseBody)
                        showSuccessState()
                    } else {
                        showErrorState()
                    }
                }
                response.close()
            }
        })
    }

    private fun updateUi(responseBody: String) {
        val lines = responseBody.lines()

        val status = lines.firstOrNull { it.startsWith("Stan:") } ?: "Stan: --"
        val temp = lines.firstOrNull { it.startsWith("Temp:") } ?: "Temp: --"
        val humidity = lines.firstOrNull { it.startsWith("Wilg:") } ?: "Wilg: --"
        val pressure = lines.firstOrNull { it.startsWith("Cisn:") } ?: "Cisn: --"

        binding.textStatus.text = status
        binding.textTemperature.text = temp
        binding.textHumidity.text = humidity
        binding.textPressure.text = pressure

        val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        binding.lastUpdatedText.text = "Ostatnia aktualizacja: ${sdf.format(Date())}"

        val isAlarm = status.contains("ALARM", ignoreCase = true) || status.contains("Uzbrojony", ignoreCase = true)
        setUiToAlarmState(isAlarm)
    }

    private fun setUiToAlarmState(isAlarm: Boolean) {
        val color = if (isAlarm) getColor(R.color.alarm_primary) else getColor(R.color.primary)
        binding.statusCard.strokeColor = color
        binding.temperatureCard.strokeColor = color
        binding.humidityCard.strokeColor = color
        binding.pressureCard.strokeColor = color
    }

    private fun showLoadingState() {
        binding.progressBarStatus.visibility = View.VISIBLE
        binding.cardsContainer.visibility = View.INVISIBLE
        binding.errorContainer.visibility = View.GONE
        binding.buttonRefreshStatus.visibility = View.INVISIBLE
        binding.lastUpdatedText.visibility = View.GONE // Ukryj tekst
    }

    private fun showSuccessState() {
        binding.progressBarStatus.visibility = View.GONE
        binding.cardsContainer.visibility = View.VISIBLE
        binding.errorContainer.visibility = View.GONE
        binding.buttonRefreshStatus.visibility = View.VISIBLE
        binding.lastUpdatedText.visibility = View.VISIBLE // Pokaż tekst
    }

    private fun showErrorState() {
        binding.progressBarStatus.visibility = View.GONE
        binding.cardsContainer.visibility = View.GONE
        binding.errorContainer.visibility = View.VISIBLE
        binding.buttonRefreshStatus.visibility = View.GONE
        binding.lastUpdatedText.visibility = View.GONE // Ukryj tekst
    }
}