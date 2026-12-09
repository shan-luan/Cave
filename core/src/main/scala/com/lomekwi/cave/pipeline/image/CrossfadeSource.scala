package com.lomekwi.cave.pipeline.image

import com.lomekwi.cave.pipeline.Source
import com.lomekwi.cave.pipeline.TransitionSource
import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*

/**
 * 叠化转场。
 */
@SerialVersionUID(1L)
class CrossfadeSource(from: Source[? <: Img], to: Source[? <: Img])
  extends TransitionSource[Img, BiRender](from, to) {

  override def mix(trackIndex: Int, fromProduct: Img, toProduct: Img, progress: Float): BiRender = {
    val toCopy = if (toProduct == null) null else toProduct.withOpacity(toProduct.getOpacity * progress)
    new BiRender(fromProduct, toCopy)
  }

  override def displayName: String = {
    ("叠化".in(Zh) | "Crossfade".in(En)).str()
  }
}
