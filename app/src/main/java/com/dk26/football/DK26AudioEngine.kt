package com.dk26.football

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool

/**
 * Audio hors ligne DK26 : ambiance continue et réactions courtes de match.
 * Les effets sont préchargés dans SoundPool ; la foule est diffusée en boucle
 * par MediaPlayer pour éviter de charger tout le morceau en mémoire.
 */
class DK26AudioEngine(context: Context) {
    private val appContext = context.applicationContext
    private val soundPool: SoundPool
    private val loadedSamples = mutableSetOf<Int>()
    private val kickSample: Int
    private val goalSample: Int
    private val whistleSample: Int
    private var crowdPlayer: MediaPlayer? = null
    private var released = false

    init {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attributes)
            .build()
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0 && !released) loadedSamples.add(sampleId)
        }
        kickSample = soundPool.load(appContext, R.raw.dk26_ball_kick, 1)
        goalSample = soundPool.load(appContext, R.raw.dk26_goal_roar, 1)
        whistleSample = soundPool.load(appContext, R.raw.dk26_referee_whistle, 1)
    }

    fun startAmbient() {
        if (released) return
        val player = crowdPlayer ?: MediaPlayer.create(
            appContext,
            R.raw.dk26_stadium_crowd
        )?.also {
            it.isLooping = true
            it.setVolume(0.22f, 0.22f)
            crowdPlayer = it
        } ?: return
        try {
            if (!player.isPlaying) player.start()
        } catch (_: IllegalStateException) {
            crowdPlayer = null
        }
    }

    fun pauseAmbient() {
        val player = crowdPlayer ?: return
        try {
            if (player.isPlaying) player.pause()
        } catch (_: IllegalStateException) {
            crowdPlayer = null
        }
    }

    fun playKick() = play(kickSample, 0.72f)
    fun playGoal() = play(goalSample, 0.95f)
    fun playWhistle() = play(whistleSample, 0.78f)

    private fun play(sampleId: Int, volume: Float) {
        if (released || sampleId !in loadedSamples) return
        soundPool.play(sampleId, volume, volume, 1, 0, 1f)
    }

    fun release() {
        if (released) return
        released = true
        try {
            crowdPlayer?.stop()
        } catch (_: IllegalStateException) {
            // Le lecteur peut déjà être arrêté par le cycle de vie Android.
        }
        crowdPlayer?.release()
        crowdPlayer = null
        loadedSamples.clear()
        soundPool.release()
    }
}
