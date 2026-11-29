package com.lomekwi.cave.resource.media

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.GL30
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.lomekwi.cave.pipeline.Product
import com.lomekwi.cave.pipeline.image.ImgProduct
import com.lomekwi.cave.resource.decoder.DecRes
import com.lomekwi.cave.resource.decoder.ImgDecRes
import com.lomekwi.cave.timeline.Timespan

import java.io.ObjectInputStream
import java.nio.ByteBuffer

import scala.compiletime.uninitialized
import scala.util.Using

@SerialVersionUID(1L)
class ImgRes(path: String) extends MedRes(path) with Previewable with Showable {
  var width: Int = scala.compiletime.uninitialized
  var height: Int = scala.compiletime.uninitialized
  @transient private var cachedPixels: ByteBuffer = scala.compiletime.uninitialized
  @transient private var unpackRowLength: Int = scala.compiletime.uninitialized
  @transient @volatile private var decoded: Boolean = scala.compiletime.uninitialized
  @transient private var texture: Texture = uninitialized


  override protected def newDecoder(): ImgDecRes = {
    new ImgDecRes(this)
  }

  override protected def decoderWeight: Double = 0.05

  override protected def generateMetadata(metadataDecRes: DecRes[?]): Unit = {
    val idr = metadataDecRes.asInstanceOf[ImgDecRes]
    width = idr.getWidth
    height = idr.getHeight
    val tmp = new ImgProduct()
    try {
      idr.get(Timespan.Zero, tmp)
      cachedPixels = idr.cachedPixels
      unpackRowLength = idr.unpackRowLength
      decoded = true
    } catch {
      case e: Exception =>
        throw new RuntimeException(e)
    }
  }

  final val frameLength: Timespan = Timespan.SECOND / 30

  override def get(consumer: AnyRef, time: Timespan, product: Product): Unit = {
    if (!decoded) {
      Using.resource(new ImgDecRes(this)) { dec =>
        dec.start()
        val tmp = new ImgProduct()
        dec.get(Timespan.Zero, tmp)
        cachedPixels = dec.cachedPixels
        unpackRowLength = dec.unpackRowLength
      }
      decoded = true
    }
    val imgProduct = product.asInstanceOf[ImgProduct]
    imgProduct.setPixels(cachedPixels)
    imgProduct.unpackRowLength = unpackRowLength
  }

  override def sync(consumer: AnyRef, time: Timespan): Unit = {
  }

  private def getTexture: Texture = {
    if (texture != null) {
      texture
    } else if (cachedPixels == null) {
      null
    } else {
      texture = new Texture(width, height, Pixmap.Format.RGBA8888)
      texture.bind()
      cachedPixels.rewind()
      Gdx.gl.glPixelStorei(GL30.GL_UNPACK_ROW_LENGTH, unpackRowLength)
      Gdx.gl.glTexSubImage2D(GL20.GL_TEXTURE_2D, 0, 0, 0, width, height,
        GL20.GL_RGBA, GL20.GL_UNSIGNED_BYTE, cachedPixels)
      Gdx.gl.glPixelStorei(GL30.GL_UNPACK_ROW_LENGTH, 0)
      texture
    }
  }

  override def getPreview(time: Timespan): Texture = {
    getTexture
  }

  override def getPreview: Texture = {
    getTexture
  }

  override def getPreviewInterval: Timespan = {
    Timespan.SECOND
  }

  override def close(): Unit = {
    super.close()
    cachedPixels = null
    decoded = false
    if (texture != null) {
      texture.dispose()
      texture = null
    }
  }

  private def readObject(ois: ObjectInputStream): Unit = {
    ois.defaultReadObject()
    decoded = false
    cachedPixels = null
  }
}
