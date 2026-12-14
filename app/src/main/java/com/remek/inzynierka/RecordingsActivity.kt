package com.remek.inzynierka

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import com.remek.inzynierka.databinding.ActivityRecordingsBinding
import okhttp3.*
import org.json.JSONArray
import java.io.IOException

class RecordingsActivity : BaseActivity() {

    private lateinit var binding: ActivityRecordingsBinding
    private val httpClient = OkHttpClient()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRecordingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.title = "Zapisane Nagrania"

        // Use a grid layout for a more gallery-like feel
        binding.recordingsRecyclerView.layoutManager = GridLayoutManager(this, 2)

        fetchRecordings()
    }

    private fun fetchRecordings() {
        showState(State.LOADING)

        // POPRAWKA: Zmiana na prawidłowy endpoint /recordings_json
        val url = "http://${CameraActivity.FLASK_SERVER_IP}:${CameraActivity.FLASK_PORT}/recordings_json"
        val request = Request.Builder().url(url).build()

        httpClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    showState(State.ERROR)
                }
            }

            override fun onResponse(call: Call, response: Response) {
                if (response.isSuccessful) {
                    val json = response.body?.string()
                    try {
                        val jsonArray = JSONArray(json)
                        val recordings = mutableListOf<String>()
                        for (i in 0 until jsonArray.length()) {
                            recordings.add(jsonArray.getString(i))
                        }
                        runOnUiThread {
                            if (recordings.isEmpty()) {
                                showState(State.EMPTY)
                            } else {
                                showState(State.SUCCESS)
                                binding.recordingsRecyclerView.adapter = RecordingsAdapter(recordings) { recordingName ->
                                    val videoUrl = "http://${CameraActivity.FLASK_SERVER_IP}:${CameraActivity.FLASK_PORT}/recordings/$recordingName"
                                    val intent = Intent(this@RecordingsActivity, VideoPlayerActivity::class.java)
                                    intent.putExtra("VIDEO_URL", videoUrl)
                                    startActivity(intent)
                                }
                            }
                        }
                    } catch (e: Exception) {
                        runOnUiThread {
                            showState(State.ERROR) // Błąd parsowania JSON
                        }
                    }
                } else {
                    runOnUiThread {
                        showState(State.ERROR)
                    }
                }
                response.close()
            }
        })
    }

    private fun showState(state: State) {
        binding.progressBar.visibility = if (state == State.LOADING) View.VISIBLE else View.GONE
        binding.recordingsRecyclerView.visibility = if (state == State.SUCCESS) View.VISIBLE else View.GONE
        binding.emptyViewContainer.visibility = if (state == State.EMPTY || state == State.ERROR) View.VISIBLE else View.GONE

        if (state == State.ERROR) {
            binding.emptyViewIcon.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.ic_cloud_off))
            binding.emptyViewText.text = "Błąd połączenia z serwerem"
        } else if (state == State.EMPTY) {
            binding.emptyViewIcon.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.ic_video_library))
            binding.emptyViewText.text = "Brak zapisanych nagrań"
        }
    }

    private enum class State {
        LOADING, SUCCESS, ERROR, EMPTY
    }
}