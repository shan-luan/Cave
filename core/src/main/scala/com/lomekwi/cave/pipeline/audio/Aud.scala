package com.lomekwi.cave.pipeline.audio

import com.lomekwi.cave.pipeline.Product
import com.lomekwi.cave.timeline.Duration
import com.lomekwi.cave.timeline.Duration.*
import scala.compiletime.uninitialized

class Aud(sampleRate0: Int) extends Product {
  var samples: Array[Float] = uninitialized
  final val sampleRate: Int = sampleRate0
  var time: Duration = 0.micros
}
