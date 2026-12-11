package com.lomekwi.cave.pipeline.image

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.scenes.scene2d.Actor
import com.lomekwi.cave.pipeline.Product

trait Renderable extends Product {
  //FIXME:应为val
  var opacity: Float = 1f
  def render(batch: Batch): Unit

  /** 本帧在预览画布上的可视化壳。 */
  @transient lazy val actor: Actor = createActor()

  protected def createActor(): Actor
}
