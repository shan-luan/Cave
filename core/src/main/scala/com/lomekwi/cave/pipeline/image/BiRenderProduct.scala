package com.lomekwi.cave.pipeline.image

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.scenes.scene2d.Actor
import com.lomekwi.cave.pipeline.Product
import com.lomekwi.cave.ui.editpanel.previewarea.BiRenderActor

/**
 * 持有两个 [[Renderable]] 的帧。
 */
@SerialVersionUID(1L)
class BiRenderProduct(var a: Renderable, var b: Renderable) extends Product with Renderable {

  override protected def createActor(): Actor = new BiRenderActor(this)

  override def render(batch: Batch): Unit = {
    if (a != null) renderSide(a, batch)
    if (b != null) renderSide(b, batch)
  }

  private def renderSide(side: Renderable, batch: Batch): Unit = {
    val own = side.opacity
    side.opacity = own * opacity
    side.render(batch)
    side.opacity = own
  }
}
