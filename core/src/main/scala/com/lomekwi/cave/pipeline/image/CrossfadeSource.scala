package com.lomekwi.cave.pipeline.image

import com.lomekwi.cave.pipeline.Source
import com.lomekwi.cave.pipeline.TransitionSource
import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*

/**
 * 叠化转场。
 */
@SerialVersionUID(1L)
class CrossfadeSource(from: Source[? <: ImgProduct], to: Source[? <: ImgProduct])
  extends TransitionSource[ImgProduct, BiRenderProduct](from, to) {

  override def mix(trackIndex: Int, fromProduct: ImgProduct, toProduct: ImgProduct, progress: Float): BiRenderProduct = {
    if (toProduct != null) toProduct.opacity *= progress
    val result =
      if (product == null) new BiRenderProduct(fromProduct, toProduct)
      else product
    result.a = fromProduct
    result.b = toProduct
    result.opacity = 1f
    product = result
    result
  }

  override def displayName: String = {
    ("叠化".in(Zh) | "Crossfade".in(En)).str()
  }
}
