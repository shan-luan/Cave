package com.lomekwi.cave.timeline

import com.lomekwi.cave.timeline.Duration.*
import scala.annotation.targetName

opaque type TimeAt = Long

object TimeAt {
  val NegInf: TimeAt = TimeAt(Long.MinValue.micros)
  val Inf: TimeAt = TimeAt(Long.MaxValue.micros)
  val Zero: TimeAt = TimeAt(0.micros)

  def apply(duration: Duration): TimeAt = Duration.value(duration)

  given Ordering[TimeAt] = Ordering.Long

  extension (timeAt: TimeAt) {
    def value: Long = timeAt

    inline def +(duration: Duration): TimeAt = timeAt + Duration.value(duration)

    @targetName("minusDuration")
    inline def -(duration: Duration): TimeAt = timeAt - Duration.value(duration)

    @targetName("minusTimeAt")
    inline def -(other: TimeAt): Duration = (timeAt - other).micros

    inline def <(other: TimeAt): Boolean = timeAt < other

    inline def <=(other: TimeAt): Boolean = timeAt <= other

    inline def >(other: TimeAt): Boolean = timeAt > other

    inline def >=(other: TimeAt): Boolean = timeAt >= other

    def min(other: TimeAt): TimeAt = if (timeAt <= other) timeAt else other

    def max(other: TimeAt): TimeAt = if (timeAt >= other) timeAt else other

    inline def floorTo(step: Duration): TimeAt = TimeAt(((timeAt / step.value) * step.value).micros)
  }
}
