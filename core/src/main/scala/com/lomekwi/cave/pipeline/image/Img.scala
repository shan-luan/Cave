package com.lomekwi.cave.pipeline.image

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.GL30
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.Batch
import com.lomekwi.cave.pipeline.Product

import java.nio.ByteBuffer
import scala.compiletime.uninitialized

class Img extends Product with Transformable {
  private var pixels: ByteBuffer = uninitialized
  @volatile private var pixelsDirty: Boolean = false
  var texture: Texture = uninitialized
  var unpackRowLength: Int = 0

  override def copy(): Img = super.clone().asInstanceOf[Img]

  override def withTransform(transform: Transform): Img = super.withTransform(transform).asInstanceOf[Img]

  override def withOpacity(opacity: Float): Img = super.withOpacity(opacity).asInstanceOf[Img]

  override def baseWidth: Float = {
    texture.getWidth.toFloat
  }
  override def baseHeight: Float = {
    texture.getHeight.toFloat
  }
  def getPixels: ByteBuffer = {
    pixels
  }

  def setPixels(pixels: ByteBuffer): Unit = {
    this.pixels = pixels
    pixelsDirty = true
  }

  private def upload(): Unit = {
    if (pixelsDirty) {
      pixelsDirty = false
      if (pixels != null) {
        Gdx.gl.glPixelStorei(GL30.GL_UNPACK_ROW_LENGTH, unpackRowLength)
        texture.bind()
        Gdx.gl.glTexSubImage2D(
          GL20.GL_TEXTURE_2D,
          0,
          0,
          0,
          texture.getWidth,
          texture.getHeight,
          GL20.GL_RGBA,
          GL20.GL_UNSIGNED_BYTE,
          pixels
        )
        Gdx.gl.glPixelStorei(GL30.GL_UNPACK_ROW_LENGTH, 0)
      }
    }
  }

  override def render(batch: Batch, alpha: Float): Unit = {
    upload()
    val t = getTransform
    val baseW = baseWidth
    val baseH = baseHeight
    val scaleX = if (t.flipX) -1f else 1f
    val scaleY = if (t.flipY) -1f else 1f
    val w = baseW * t.getScaleX
    val h = baseH * t.getScaleY
    batch.setColor(1f, 1f, 1f, getOpacity * alpha)
    batch.draw(texture, t.getX, t.getY, w / 2, h / 2, w, h, scaleX, scaleY, t.getRotation, 0, 0, baseW.toInt, baseH.toInt, false, false)
    batch.setColor(Color.WHITE)
  }
}
