package com.lomekwi.cave.pipeline

import com.lomekwi.cave.pipeline.num.Num
import com.lomekwi.cave.timeline.Duration
import com.lomekwi.cave.timeline.Duration.*

@SerialVersionUID(1L)
class Time(value: Double) extends Num(value) {
  def toDuration: Duration = math.round(value * 1.seconds.value).micros
}

object Time {
  def fromDuration(duration: Duration): Time = fromMicros(duration.value)

  def fromMicros(micros: Long): Time = new Time(micros.toDouble / 1.seconds.value)
}
