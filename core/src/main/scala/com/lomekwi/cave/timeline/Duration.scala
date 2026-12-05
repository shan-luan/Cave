package com.lomekwi.cave.timeline

import org.bytedeco.ffmpeg.global.avutil.AV_TIME_BASE

opaque type Duration = Long

object Duration {
  val NegInf: Duration = Long.MinValue
  val Inf: Duration = Long.MaxValue

  private val MILLISECOND: Duration = 1_000L
  private val SECOND: Duration = 1_000L * MILLISECOND
  private val MINUTE: Duration = 60L * SECOND
  private val HOUR: Duration = 60L * MINUTE
  private val DAY: Duration = 24L * HOUR

  private def apply(value: Long): Duration = value

  given Ordering[Duration] = Ordering.Long

  extension (duration: Duration) {
    def value: Long = duration

    inline def +(other: Duration): Duration = duration + other

    inline def -(other: Duration): Duration = duration - other

    inline def unary_- : Duration = -duration

    inline def *(factor: Double): Duration = Duration((duration * factor).toLong)

    inline def /(factor: Double): Duration = Duration((duration / factor).toLong)

    inline def /(divisor: Duration): Long = duration / divisor

    inline def %(divisor: Duration): Duration = duration % divisor

    inline def floorTo(step: Duration): Duration = Duration(duration / step * step)

    inline def <(other: Duration): Boolean = duration < other

    inline def <=(other: Duration): Boolean = duration <= other

    inline def >(other: Duration): Boolean = duration > other

    inline def >=(other: Duration): Boolean = duration >= other

    def min(other: Duration): Duration = if (duration <= other) duration else other

    def max(other: Duration): Duration = if (duration >= other) duration else other

    inline def abs: Duration = if (duration < 0) -duration else duration
  }

  extension (value: Int) {
    def micros: Duration = Duration(value.toLong)

    def millis: Duration = Duration(value.toLong * MILLISECOND)

    def seconds: Duration = Duration(value.toLong * SECOND)

    def minutes: Duration = Duration(value.toLong * MINUTE)

    def hours: Duration = Duration(value.toLong * HOUR)

    def days: Duration = Duration(value.toLong * DAY)
  }

  extension (value: Float) {
    def micros: Duration = Duration(value.toLong)
  }

  extension (value: Double) {
    def micros: Duration = Duration(value.toLong)
  }

  extension (value: Long) {
    def micros: Duration = Duration(value)

    def millis: Duration = Duration(value * MILLISECOND)

    def seconds: Duration = Duration(value * SECOND)

    def minutes: Duration = Duration(value * MINUTE)

    def hours: Duration = Duration(value * HOUR)

    def days: Duration = Duration(value * DAY)

    def avTime: Duration = Duration(value * (SECOND / AV_TIME_BASE))
  }
}
