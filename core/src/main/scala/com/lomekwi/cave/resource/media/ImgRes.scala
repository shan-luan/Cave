package com.lomekwi.cave.resource.media

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.GL30
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.lomekwi.cave.pipeline.Product
import com.lomekwi.cave.pipeline.image.Img
import com.lomekwi.cave.resource.decoder.DecRes
import com.lomekwi.cave.resource.decoder.ImgDecRes
import com.lomekwi.cave.timeline.Duration
import com.lomekwi.cave.timeline.Duration.*

import java.io.ObjectInputStream
import java.nio.ByteBuffer

import scala.util.Using

@SerialVersionUID(1L)
class ImgRes(path: String) extends MedRes(path) with Previewable with Showable {
  var width: Int = scala.compiletime.uninitialized
  var height: Int = scala.compiletime.uninitialized
  @transient private var cachedPixels: Option[ByteBuffer] = None
  @transient private var unpackRowLength: Int = 0
  @transient @volatile private var decoded: Boolean = false
  @transient private var texture: Option[Texture] = None


  override protected def newDecoder(): ImgDecRes = {
    new ImgDecRes(this)
  }

  override protected def decoderWeight: Double = 0.05

  override protected def generateMetadata(metadataDecRes: DecRes[?]): Unit = {
    val idr = metadataDecRes.asInstanceOf[ImgDecRes]
    width = idr.getWidth
    height = idr.getHeight
    val tmp = new Img()
    try {
      idr.get(0.micros, tmp)
      cachedPixels = idr.cachedPixels
      unpackRowLength = idr.unpackRowLength
      decoded = true
    } catch {
      case e: Exception =>
        throw new RuntimeException(e)
    }
  }

  final val frameLength: Duration = 1.seconds / 30

  override def get(consumer: AnyRef, time: Duration, product: Product): Unit = {
    if (!decoded) {
      Using.resource(new ImgDecRes(this)) { dec =>
        dec.start()
        val tmp = new Img()
        dec.get(0.micros, tmp)
        cachedPixels = dec.cachedPixels
        unpackRowLength = dec.unpackRowLength
      }
      decoded = true
    }
    val imgProduct = product.asInstanceOf[Img]
    imgProduct.setPixels(cachedPixels.orNull)
    imgProduct.unpackRowLength = unpackRowLength
  }

  override def sync(consumer: AnyRef, time: Duration): Unit = {
  }

  private def getTexture: Texture = {
    texture.getOrElse {
      cachedPixels match {
        case None => null
        case Some(buf) =>
          val t = new Texture(width, height, Pixmap.Format.RGBA8888)
          t.bind()
          buf.rewind()
          Gdx.gl.glPixelStorei(GL30.GL_UNPACK_ROW_LENGTH, unpackRowLength)
          Gdx.gl.glTexSubImage2D(GL20.GL_TEXTURE_2D, 0, 0, 0, width, height,
            GL20.GL_RGBA, GL20.GL_UNSIGNED_BYTE, buf)
          Gdx.gl.glPixelStorei(GL30.GL_UNPACK_ROW_LENGTH, 0)
          texture = Some(t)
          t
      }
    }
  }

  override def getPreview(time: Duration): Texture = {
    getTexture
  }

  override def getPreview: Texture = {
    getTexture
  }

  override def getPreviewInterval: Duration = {
    1.seconds
  }

  override def close(): Unit = {
    super.close()
    cachedPixels = None
    decoded = false
    texture.foreach(_.dispose())
    texture = None
  }

  private def readObject(ois: ObjectInputStream): Unit = {
    ois.defaultReadObject()
    decoded = false
    cachedPixels = None
  }
}
