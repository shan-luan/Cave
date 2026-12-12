package com.lomekwi.cave.pipeline.audio

import com.lomekwi.cave.pipeline.Product
import com.lomekwi.cave.timeline.Duration
import com.lomekwi.cave.timeline.Duration.*

class Aud(sampleRate0: Int) extends Product {
  var samples: Option[Array[Float]] = None
  final val sampleRate: Int = sampleRate0
  var time: Duration = 0.micros
}

object Aud {
  /**
   * 每个Aud的采样点数，44100hz，双声道。
   */
  val SIZE = 1024
}
