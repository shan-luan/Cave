package com.lomekwi.cave.resource.decoder

import com.lomekwi.cave.timeline.Duration
import com.lomekwi.cave.timeline.Duration.*
import com.lomekwi.cave.timeline.TimeAt
import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*


import com.badlogic.gdx.Gdx
import com.lomekwi.cave.pipeline.image.Img
import com.lomekwi.cave.resource.media.VdoRes
import org.bytedeco.ffmpeg.global.avutil
import org.bytedeco.javacv.Frame

import java.nio.ByteBuffer

class VdoDecRes(segment: VdoRes) extends DecRes[Img](segment) {
  private var bufferedPixels: Option[ByteBuffer] = None
  private var unpackRowLength: Int = 0
  private var lastGrabTime: TimeAt = TimeAt.NegInf

  protected def setPixelFormat(pixelFormat: Int): Unit = {
    grabber.setPixelFormat(pixelFormat)
  }

  override def grab(): Frame = {
    if (!initialized) {
      throw new IllegalStateException("Not initialized")
    }
    grabber.grabImage()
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

  def getLengthInVideoFrames: Int = {
    if (!initialized) {
      throw new IllegalStateException("Not initialized")
    }
    grabber.getLengthInVideoFrames
  }

  override def codecName: String = {
    if (!initialized) {
      throw new IllegalStateException("Not initialized")
    }
    grabber.getVideoCodecName
  }

  override def codec: Int = {
    if (!initialized) {
      throw new IllegalStateException("Not initialized")
    }
    grabber.getVideoCodec
  }

  override def lengthPerFrame: Duration = {
    if (!initialized) {
      throw new IllegalStateException("Not initialized")
    }
    Math.round(1.seconds.value / grabber.getFrameRate).micros
  }

  override protected def configure(): Unit = {
    grabber.setPixelFormat(avutil.AV_PIX_FMT_RGBA)
    grabber.setAudioChannels(0)
  }

  override def close(): Unit = {
    super.close()
  }

  override def sync(time: TimeAt): Unit = {
    if (!initialized) {
      start()
    }

    val validTime = toValidTime(time)
    val diff = validTime - getLastFrameTime

    if (diff < 0.micros || diff > lengthPerFrame * 2) {
      seek(validTime)
      bufferedPixels = None
    }
    Gdx.app.debug(("视频解码".in(Zh) | "Video Decode".in(En)).str(), hashCode().toString + ("同步到".in(Zh) | "Synchronized to ".in(En)).str() + ((validTime - TimeAt.Zero) / 1.seconds).toString + ("秒".in(Zh) | "s".in(En)).str())
  }

  /**
   * 解码指定时间戳的视频帧，并将像素数据更新到提供的帧对象中。
   *
   * @param time  目标时间
   * @param product 要更新的帧对象
   */
  override def get(time: TimeAt, product: Img): Unit = {
    if (!initialized) {
      start()
    }

    if (isTimeLegal(time)) {
      val diff = time - lastGrabTime
      if (diff < 0.micros || diff > lengthPerFrame * 3) {
        seek(time)
        bufferedPixels = None
      }
      lastGrabTime = time
      val nextFrameTime = getTimestamp + lengthPerFrame

      if (!((time < nextFrameTime) && bufferedPixels.isDefined)) {
        var output: Frame = null
        var retryCount = 0
        val maxRetries = 10
        while (output == null && retryCount < maxRetries) {
          output = grab()
          retryCount += 1
        }
        if (output != null) {
          bufferedPixels = Some(output.image(0).asInstanceOf[ByteBuffer])
          if (output.imageStride > 0 && output.imageChannels > 0) {
            unpackRowLength = output.imageStride / output.imageChannels
          }
        }
      }

      product.setPixels(bufferedPixels.orNull)
      product.unpackRowLength = unpackRowLength
    }
  }

  override def seek(time: TimeAt): Unit = {
    grabber.setVideoTimestamp(time.value)
  }
}
