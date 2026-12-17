package com.lomekwi.cave.resource.decoder

import com.lomekwi.cave.timeline.Duration
import com.lomekwi.cave.timeline.Duration.*
import com.lomekwi.cave.timeline.TimeAt
import org.bytedeco.ffmpeg.global.avutil.AV_SAMPLE_FMT_FLT
import com.lomekwi.cave.pipeline.audio.Aud
import com.lomekwi.cave.resource.media.AudRes
import org.bytedeco.javacv.FFmpegFrameGrabber
import org.bytedeco.javacv.Frame

import java.nio.FloatBuffer
import java.util
import scala.annotation.tailrec

class AudDecRes(segment: AudRes) extends DecRes[Aud](segment) {
  import Aud.*

  private final val sampleBuf: Array[Float] = new Array[Float](SIZE * 8)
  private final val output: Array[Float] = new Array[Float](SIZE)
  private var bufLen: Int = 0
  private var lastGrabTime: TimeAt = TimeAt.NegInf

  override def grab(): Frame = {
    grabber.grabSamples()
  }

  override def seek(time: TimeAt): Unit = {
    seek(time, 0)
  }

  @tailrec
  private def seek(time: TimeAt, retry: Int): Unit = {
    bufLen = 0
    try {
      grabber.setAudioTimestamp(time.value)
    } catch {
      case e: FFmpegFrameGrabber.Exception =>
        if (retry >= 10) {
          throw e
        }
        seek(time + 1_000.micros, retry + 1)
    }
  }


  override def sync(time: TimeAt): Unit = {
    if (!initialized) {
      start()
    }
    val validTime = toValidTime(time)
    seek(validTime)
  }

  override def get(time: TimeAt, product: Aud): Unit = {
    if (!initialized) {
      start()
    }

    if (!isTimeLegal(time)) {
      product.samples = None
      return
    }

    val diff = time - lastGrabTime
    if (diff < 0.micros || diff > AudDecRes.SEEK_THRESHOLD) {
      seek(time)
    }
    lastGrabTime = time

    var written = 0
    util.Arrays.fill(output, 0f)

    if (bufLen > 0) {
      val toCopy = Math.min(bufLen, SIZE)
      System.arraycopy(sampleBuf, 0, output, 0, toCopy)
      written = toCopy
      if (toCopy < bufLen) {
        System.arraycopy(sampleBuf, toCopy, sampleBuf, 0, bufLen - toCopy)
        bufLen -= toCopy
      } else {
        bufLen = 0
      }
    } else {
      var i = 0
      var found = false
      while (i < 50 && !found) {
        val f = grab()
        if (f == null || f.samples == null || f.samples.length == 0) {
          product.samples = None
          return
        }
        if (TimeAt(f.timestamp.micros) + lengthPerFrame >= time) {
          val sb = f.samples(0).asInstanceOf[FloatBuffer]
          val remaining = sb.remaining()
          if (remaining <= SIZE) {
            sb.get(output, 0, remaining)
            written = remaining
          } else {
            sb.get(output, 0, SIZE)
            written = SIZE
            val excess = remaining - SIZE
            sb.get(sampleBuf, 0, excess)
            bufLen = excess
          }
          found = true
        }
        i += 1
      }
    }

    var filling = true
    while (written < SIZE && filling) {
      val f = grab()
      if (f == null || f.samples == null || f.samples.length == 0) {
        if (written == 0) {
          product.samples = None
          return
        }
        filling = false
      } else {
        val sb = f.samples(0).asInstanceOf[FloatBuffer]
        val remaining = sb.remaining()
        val need = SIZE - written

        if (remaining <= need) {
          sb.get(output, written, remaining)
          written += remaining
        } else {
          sb.get(output, written, need)
          written = SIZE
          val excess = remaining - need
          sb.get(sampleBuf, 0, excess)
          bufLen = excess
        }
      }
    }

    product.samples = Some(output)
  }

  override protected def configure(): Unit = {
    grabber.setSampleRate(44100)
    grabber.setAudioChannels(2)
    grabber.setSampleFormat(AV_SAMPLE_FMT_FLT)
  }

  override def codecName: String = {
    if (!initialized) {
      throw new IllegalStateException("Not initialized")
    }
    grabber.getAudioCodecName
  }

  override def codec: Int = {
    if (!initialized) {
      throw new IllegalStateException("Not initialized")
    }
    grabber.getAudioCodec
  }

  override def lengthPerFrame: Duration = {
    (SIZE / 2 * 1.seconds.value / 44100).micros
  }
}

object AudDecRes {
  private val SEEK_THRESHOLD: Duration = 30.millis
}
