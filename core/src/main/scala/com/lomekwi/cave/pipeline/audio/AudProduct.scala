package com.lomekwi.cave.pipeline.audio

import com.lomekwi.cave.timeline.Timespan
import scala.compiletime.uninitialized

class AudProduct(sampleRate0: Int) {
  var samples: Array[Float] = uninitialized
  final val sampleRate: Int = sampleRate0
  var time: Timespan = Timespan.Zero
}
