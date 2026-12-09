package com.lomekwi.cave.pipeline.image

import com.badlogic.gdx.graphics.g2d.Batch
import com.lomekwi.cave.pipeline.Product

trait Renderable extends Product {
  private var opacity: Float = 1f

  final def getOpacity: Float = opacity

  def withOpacity(value: Float): Renderable = {
    val copy = this.copy()
    copy.opacity = value
    copy
  }

  def copy(): Renderable

  def render(batch: Batch, alpha: Float): Unit

  final def render(batch: Batch): Unit = render(batch, 1f)
}
