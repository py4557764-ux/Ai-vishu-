package com.aivishu.app.pet
import android.media.AudioManager
import android.media.ToneGenerator
class PetSounds {
 private val generator=runCatching { ToneGenerator(AudioManager.STREAM_MUSIC,35) }.getOrNull()
 fun tap(kind:PetKind) { generator?.startTone(listOf(ToneGenerator.TONE_DTMF_1,ToneGenerator.TONE_DTMF_2,ToneGenerator.TONE_DTMF_3,ToneGenerator.TONE_DTMF_4,ToneGenerator.TONE_DTMF_5,ToneGenerator.TONE_DTMF_6,ToneGenerator.TONE_DTMF_7)[kind.tone],100) }
 fun release(){generator?.release()}
}
