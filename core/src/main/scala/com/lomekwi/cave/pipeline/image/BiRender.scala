package com.lomekwi.cave.pipeline.image

import com.badlogic.gdx.graphics.g2d.Batch
import com.lomekwi.cave.pipeline.Product

class BiRender(val a: Renderable, val b: Renderable) extends Product with Renderable {

  override def copy(): BiRender = super.clone().asInstanceOf[BiRender]

  override def withOpacity(opacity: Float): BiRender = super.withOpacity(opacity).asInstanceOf[BiRender]

  override def render(batch: Batch, alpha: Float): Unit = {
    val combined = getOpacity * alpha
    if (a != null) a.render(batch, combined)
    if (b != null) b.render(batch, combined)
  }
}
