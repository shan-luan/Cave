package com.lomekwi.cave.ui.editpanel.previewarea

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.Touchable
import com.lomekwi.cave.pipeline.image.BiRender

/** BiRender的actor */
class BiRenderActor(private var product: BiRender) extends Actor {

  setTouchable(Touchable.disabled)

  def rebind(product: BiRender): Unit = {
    this.product = product
  }

  override def draw(batch: Batch, parentAlpha: Float): Unit = {
    super.draw(batch, parentAlpha)
    product.render(batch, parentAlpha)
  }
}
