package com.lomekwi.cave.pipeline.audio

import com.lomekwi.cave.app.AppAudioOut
import com.lomekwi.cave.pipeline.Source
import com.lomekwi.cave.pipeline.TransitionSource
import com.lomekwi.cave.resource.decoder.AudDecRes
import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*

/**
 * 声音叠化转场。
 */
@SerialVersionUID(1L)
class AudCrossfadeSource(from: Source[? <: AudProduct], to: Source[? <: AudProduct])
  extends TransitionSource[AudProduct, AudProduct](from, to) {

  override def mix(trackIndex: Int, fromProduct: AudProduct, toProduct: AudProduct, progress: Float): AudProduct = {
    if (fromProduct == null) return toProduct
    if (toProduct == null) return fromProduct

    val result =
      if (product == null) new AudProduct(AppAudioOut.SAMPLE_RATE)
      else product
    val samples =
      if (result.samples == null) {
        val s = new Array[Float](AudDecRes.FRAME_SIZE)
        result.samples = s
        s
      } else result.samples

    val fromGain = math.cos(progress * math.Pi / 2).toFloat
    val toGain = math.sin(progress * math.Pi / 2).toFloat
    val a = fromProduct.samples
    val b = toProduct.samples
    var i = 0
    while (i < samples.length) {
      samples(i) = a(i) * fromGain + b(i) * toGain
      i += 1
    }
    product = result
    result
  }

  override def displayName: String = {
    ("声音叠化".in(Zh) | "Audio Crossfade".in(En)).str()
  }
}
