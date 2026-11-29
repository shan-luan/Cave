package com.lomekwi.cave.pipeline.audio

import com.lomekwi.cave.pipeline.Product
import com.lomekwi.cave.timeline.Timespan
import scala.compiletime.uninitialized

class AudProduct(sampleRate0: Int) extends Product {
  var samples: Array[Float] = uninitialized
  final val sampleRate: Int = sampleRate0
  var time: Timespan = Timespan.Zero
}
