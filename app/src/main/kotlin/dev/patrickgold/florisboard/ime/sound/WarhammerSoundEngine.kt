package dev.patrickgold.florisboard.ime.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import dev.patrickgold.florisboard.R
import dev.patrickgold.florisboard.ime.keyboard3.ImeActions
import dev.patrickgold.florisboard.ime.keyboard3.interaction.InteractionKind
import org.k3lp.lib.text.K3Descriptor
import org.k3lp.lib.text.K3String
import org.k3lp.lib.text.K3StringOrDescriptor
import kotlin.random.Random

class WarhammerSoundEngine(context: Context) {

    companion object {
        @Volatile
        private var instance: WarhammerSoundEngine? = null

        fun trigger(context: Context, kind: InteractionKind, output: K3StringOrDescriptor?) {
            val engine = instance ?: synchronized(this) {
                instance ?: WarhammerSoundEngine(context.applicationContext ?: context).also {
                    instance = it
                }
            }
            engine.handleInteraction(kind, output)
        }
    }

    private val soundPool: SoundPool
    private val sounds = mutableMapOf<String, Int>()
    private val handler = Handler(Looper.getMainLooper())

    private var isBackspaceDown = false
    private var flamerLoopActive = false
    private var flamerLoopStreamId = 0
    private var flamerStartRunnable: Runnable? = null

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(16)
            .setAudioAttributes(attrs)
            .build()

        val rawMap = mapOf(
            "bolter_1" to R.raw.bolter_1,
            "bolter_2" to R.raw.bolter_2,
            "bolter_3" to R.raw.bolter_3,
            "short_flamer" to R.raw.short_flamer,
            "flamer_start" to R.raw.flamer_start,
            "flamer_loop" to R.raw.flamer_loop,
            "flamer_stop" to R.raw.flamer_stop,
            "mag_drop" to R.raw.mag_drop,
            "bigexplosion_1" to R.raw.bigexplosion_1,
            "meltaguncharge_1" to R.raw.meltaguncharge_1,
            "meltaguncharge_2" to R.raw.meltaguncharge_2,
            "magchange" to R.raw.magchange,
            "magrevert" to R.raw.magrevert,
        )

        rawMap.forEach { (key, resId) ->
            sounds[key] = soundPool.load(context, resId, 1)
        }
    }

    fun playWeaponSound(name: String, allowVariation: Boolean = true, baseVolume: Float = 1.0f) {
        val soundId = sounds[name] ?: return
        var pitch = 1.0f
        var volume = baseVolume

        // 80% normal, 20% slight frequency & volume variation
        if (allowVariation && Random.nextFloat() < 0.20f) {
            pitch = Random.nextFloat() * (1.07f - 0.93f) + 0.93f
            volume = (baseVolume * (Random.nextFloat() * (1.0f - 0.82f) + 0.82f)).coerceIn(0f, 1f)
        }

        soundPool.play(soundId, volume, volume, 1, 0, pitch)
    }

    fun handleInteraction(kind: InteractionKind, output: K3StringOrDescriptor?) {
        if (kind == InteractionKind.KeyRelease) {
            if (isBackspaceDown) {
                onBackspaceUp()
            }
            return
        }

        if (kind != InteractionKind.KeyPress) return

        when (output) {
            ImeActions.Backspace -> onBackspaceDown()
            ImeActions.Enter -> playWeaponSound("bigexplosion_1", allowVariation = false)
            is K3String -> {
                val text = output.toText()
                if (text == " ") {
                    playWeaponSound("mag_drop")
                } else if (text.isNotEmpty()) {
                    val ch = text[0]
                    when {
                        ch.isLetter() -> playWeaponSound("bolter_1")
                        ch.isDigit() -> playWeaponSound("bolter_2")
                        !ch.isWhitespace() -> playWeaponSound("bolter_3")
                    }
                }
            }
            is K3Descriptor -> {
                val desc = output.toString().lowercase()
                when {
                    desc.contains("backspace") || desc.contains("delete") -> onBackspaceDown()
                    desc.contains("enter") -> playWeaponSound("bigexplosion_1", allowVariation = false)
                    desc.contains("caps") -> playWeaponSound("meltaguncharge_2", allowVariation = false)
                    desc.contains("shift") -> playWeaponSound("meltaguncharge_1", allowVariation = false)
                    desc.contains("symbol") -> playWeaponSound("magchange", allowVariation = false)
                    desc.contains("base") || desc.contains("alpha") || desc.contains("char") -> {
                        playWeaponSound("magrevert", allowVariation = false)
                    }
                }
            }
            null -> Unit
        }
    }

    private fun onBackspaceDown() {
        isBackspaceDown = true
        flamerLoopActive = false

        flamerStartRunnable = Runnable {
            if (!isBackspaceDown) return@Runnable
            flamerLoopActive = true
            playWeaponSound("flamer_start", allowVariation = false)

            handler.postDelayed({
                if (isBackspaceDown && flamerLoopActive) {
                    val loopId = sounds["flamer_loop"] ?: return@postDelayed
                    flamerLoopStreamId = soundPool.play(loopId, 0.95f, 0.95f, 2, -1, 1.0f)
                }
            }, 220L)
        }
        handler.postDelayed(flamerStartRunnable!!, 140L)
    }

    private fun onBackspaceUp() {
        isBackspaceDown = false
        flamerStartRunnable?.let { handler.removeCallbacks(it) }

        if (!flamerLoopActive) {
            playWeaponSound("short_flamer", allowVariation = true)
        } else {
            if (flamerLoopStreamId != 0) {
                soundPool.stop(flamerLoopStreamId)
                flamerLoopStreamId = 0
            }
            playWeaponSound("flamer_stop", allowVariation = false)
            flamerLoopActive = false
        }
    }

    fun release() {
        handler.removeCallbacksAndMessages(null)
        soundPool.release()
    }
}
