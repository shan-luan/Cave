package com.lomekwi.cave.pipeline.num

import com.lomekwi.cave.pipeline.EvalClock
import com.lomekwi.cave.pipeline.{FilterChain, Node, NodeGraph}
import com.lomekwi.cave.timeline.{TimeAt, Duration}
import com.lomekwi.cave.timeline.Duration.*
import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*

/** 输出当前求值时刻，单位秒。片段内相对片段起点，时间轴为绝对时间。 */
@SerialVersionUID(1L)
final class TimeNode extends Node {
  val segmentOut: Node.OutPort[Double] = new Node.OutPort[Double](("片段内".in(Zh) | "In Segment".in(En)).str(), classOf[Double]) {
    override def getData(context: FilterChain | NodeGraph): Double = EvalClock.segmentTime.value.toDouble / 1.seconds.value
  }

  val timelineOut: Node.OutPort[Double] = new Node.OutPort[Double](("时间轴".in(Zh) | "Timeline".in(En)).str(), classOf[Double]) {
    override def getData(context: FilterChain | NodeGraph): Double = EvalClock.timelineTime.value.toDouble / 1.seconds.value
  }

  override val inPorts: Vector[Node.InPort[?]] = Vector.empty

  override val outPorts: Vector[Node.OutPort[?]] = Vector(segmentOut, timelineOut)

  override val name: String = ("时间".in(Zh) | "Time".in(En)).str()
}
