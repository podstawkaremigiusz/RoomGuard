package com.remek.inzynierka

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.remek.inzynierka.databinding.ListItemRecordingBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class RecordingsAdapter(
    private val recordings: List<String>,
    private val onRecordingClick: (String) -> Unit
) : RecyclerView.Adapter<RecordingsAdapter.RecordingViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecordingViewHolder {
        val binding = ListItemRecordingBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return RecordingViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RecordingViewHolder, position: Int) {
        val recordingName = recordings[position]
        holder.bind(recordingName)
    }

    override fun getItemCount() = recordings.size

    inner class RecordingViewHolder(private val binding: ListItemRecordingBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            itemView.setOnClickListener {
                if (adapterPosition != RecyclerView.NO_POSITION) {
                    onRecordingClick(recordings[adapterPosition])
                }
            }
        }

        fun bind(recordingName: String) {
            binding.recordingName.text = recordingName
            // Reset thumbnail to placeholder
            binding.recordingThumbnail.setImageResource(R.drawable.ic_video_file)

            // Load thumbnail in a coroutine
            CoroutineScope(Dispatchers.IO).launch {
                val thumbnail = createVideoThumbnail(recordingName)
                withContext(Dispatchers.Main) {
                    if (adapterPosition != RecyclerView.NO_POSITION) { // Check if the holder is still valid
                        thumbnail?.let {
                            binding.recordingThumbnail.setImageBitmap(it)
                        }
                    }
                }
            }
        }

        private fun createVideoThumbnail(fileName: String): Bitmap? {
            val retriever = MediaMetadataRetriever()
            try {
                val url = "http://${CameraActivity.FLASK_SERVER_IP}:${CameraActivity.FLASK_PORT}/recordings/$fileName"
                retriever.setDataSource(url, HashMap())
                // Get a frame at the 1-second mark
                return retriever.getFrameAtTime(1_000_000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                try {
                    retriever.release()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            return null
        }
    }
}