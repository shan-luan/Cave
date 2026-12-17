package com.lomekwi.cave.resource.decoder

import com.lomekwi.cave.pipeline.image.Img
import com.lomekwi.cave.resource.media.ImgRes
import com.lomekwi.cave.timeline.Duration
import com.lomekwi.cave.timeline.Duration.*
import com.lomekwi.cave.timeline.TimeAt
import org.bytedeco.javacv.Frame

import java.nio.ByteBuffer

import org.bytedeco.ffmpeg.global.avutil.AV_PIX_FMT_RGBA

class ImgDecRes(segment: ImgRes) extends DecRes[Img](segment) {
  var cachedPixels: Option[ByteBuffer] = None
  var unpackRowLength: Int = 0

  override def grab(): Frame = {
    if (!initialized) {
      throw new IllegalStateException("Not initialized")
    }
    grabber.grabImage()
  }

  override protected def configure(): Unit = {
    grabber.setPixelFormat(AV_PIX_FMT_RGBA)
    grabber.setAudioChannels(0)
  }

  def getWidth: Int = {
    if (!initialized) {
      throw new IllegalStateException("Not initialized")
    }
    grabber.getImageWidth
  }

  def getHeight: Int = {
    if (!initialized) {
      throw new IllegalStateException("Not initialized")
    }
    grabber.getImageHeight
  }

  override def lengthPerFrame: Duration = {
    0.micros
  }

  override def sync(time: TimeAt): Unit = {
    if (!initialized) {
      start()
    }
  }

  override def get(time: TimeAt, product: Img): Unit = {
    if (!initialized) {
      start()
    }
    if (cachedPixels.isDefined) {
      product.setPixels(cachedPixels.get)
    } else {
      val grabbed = grab()
      if (grabbed != null && grabbed.image != null && grabbed.image(0) != null) {
        if (grabbed.imageStride > 0 && grabbed.imageChannels > 0) {
          unpackRowLength = grabbed.imageStride / grabbed.imageChannels
        }
        val src = grabbed.image(0).asInstanceOf[ByteBuffer]
        src.rewind()
        val copy = ByteBuffer.allocateDirect(src.limit())
        copy.put(src)
        copy.flip()
        cachedPixels = Some(copy)
      }
      product.setPixels(cachedPixels.orNull)
    }
  }

  override def seek(time: TimeAt): Unit = {
  }

  override def codecName: String = {
    grabber.getVideoCodecName
  }

  override def codec: Int = {
    grabber.getVideoCodec
  }
}
