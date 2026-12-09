package com.lomekwi.cave.pipeline.audio

import com.lomekwi.cave.app.AppAudioOut
import com.lomekwi.cave.pipeline.Source
import com.lomekwi.cave.pipeline.TransitionSource
import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*

/**
 * 声音叠化转场。
 */
@SerialVersionUID(1L)
class AudCrossfadeSource(from: Source[? <: Aud], to: Source[? <: Aud])
  extends TransitionSource[Aud, Aud](from, to) {

  override def mix(trackIndex: Int, fromProduct: Aud, toProduct: Aud, progress: Float): Aud = {
    if (fromProduct == null) return toProduct
    if (toProduct == null) return fromProduct

    val result = new Aud(AppAudioOut.SAMPLE_RATE)
    val samples = new Array[Float](Aud.SIZE)
    result.samples = samples

    val fromGain = math.cos(progress * math.Pi / 2).toFloat
    val toGain = math.sin(progress * math.Pi / 2).toFloat
    val a = fromProduct.samples
    val b = toProduct.samples
    var i = 0
    while (i < samples.length) {
      samples(i) = a(i) * fromGain + b(i) * toGain
      i += 1
    }
    result
  }

  override def displayName: String = {
    ("声音叠化".in(Zh) | "Audio Crossfade".in(En)).str()
  }
}
