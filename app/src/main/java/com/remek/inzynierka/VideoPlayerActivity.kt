    package com.remek.inzynierka

    import android.net.Uri
    import android.os.Bundle
    import android.view.View
    import android.widget.MediaController
    import android.widget.ProgressBar
    import android.widget.VideoView

    class VideoPlayerActivity : BaseActivity() {

        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            setContentView(R.layout.activity_video_player)

            val videoView: VideoView = findViewById(R.id.videoView)
            val progressBar: ProgressBar = findViewById(R.id.progressBar)
            val videoUrl = intent.getStringExtra("VIDEO_URL")

            if (videoUrl != null) {
                val mediaController = MediaController(this)
                mediaController.setAnchorView(videoView)
                videoView.setMediaController(mediaController)

                val uri = Uri.parse(videoUrl)
                videoView.setVideoURI(uri)

                videoView.setOnPreparedListener {
                    progressBar.visibility = View.GONE
                    videoView.start()
                }

                videoView.setOnErrorListener { _, _, _ ->
                    progressBar.visibility = View.GONE
                    // Opcjonalnie: Pokaż Toast z błędem
                    true
                }
            } else {
                // Opcjonalnie: Pokaż Toast, że URL jest nieprawidłowy
                finish()
            }
        }
    }
