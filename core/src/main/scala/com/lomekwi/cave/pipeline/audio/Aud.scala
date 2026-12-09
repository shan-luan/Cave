package com.lomekwi.cave.pipeline.audio

import com.lomekwi.cave.pipeline.Product
import com.lomekwi.cave.timeline.Duration
import com.lomekwi.cave.timeline.Duration.*
import scala.compiletime.uninitialized

class Aud(sampleRate0: Int) extends Product {
  var samples: Array[Float] = uninitialized
  final val sampleRate: Int = sampleRate0
  var time: Duration = 0.micros

  def copy(): Aud = {
    val c = super.clone().asInstanceOf[Aud]
    if (samples != null) {
      c.samples = new Array[Float](samples.length)
      System.arraycopy(samples, 0, c.samples, 0, samples.length)
    }
    c
  }
}

object Aud {
  /**
   * 每个Aud的采样点数，44100hz，双声道。
   */
  val SIZE = 1024
}
