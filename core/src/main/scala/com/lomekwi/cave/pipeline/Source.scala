package com.lomekwi.cave.pipeline

import com.lomekwi.cave.timeline.{Segment, Duration, Track}
import com.lomekwi.cave.timeline.Duration.*
import com.lomekwi.cave.ui.editpanel.tlarea.TlSegmentActor
import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*

import java.io.Serializable
import scala.reflect.ClassTag

/**
 * 帧源。filter 链的起点。
 *
 * @tparam T 帧类型
 */
@SerialVersionUID(1L)
abstract class Source[T <: Product](using ClassTag[T]) extends Filter[T] with Serializable {
  @transient protected var product: T = null.asInstanceOf[T]
  @transient @volatile private var time: Duration = 0.micros
  @transient @deprecated("运行期上下文字段，计划移除") private var currentTrack: Track = null
  @transient @deprecated("运行期上下文字段，计划移除") private var currentSegment: Segment = null

  private[pipeline] val timeIn: Source.TimeIn = new Source.TimeIn(Time.fromDuration(0.micros)) {
    private[pipeline] override def timeData: Time = Time.fromDuration(time)
  }

  final val headOut: FilterOut = new FilterOut {
    override def getData(context: FilterChain | NodeGraph): T = {
      product = produce(timeIn.getData(context).toDuration, currentTrack, currentSegment)
      product
    }

    override def getType(context: FilterChain | NodeGraph): Class[? <: T] = {
      classTag.runtimeClass.asInstanceOf[Class[? <: T]]
    }
  }

  override val filterIn: FilterIn = null

  override val filterOut: FilterOut = headOut

  override val otherInPorts: Vector[Node.InPort[?]] = Vector(timeIn)

  override val otherOutPorts: Vector[Node.OutPort[?]] = Vector.empty

  final def bind(time: Duration, track: Track, segment: Segment): Unit = {
    this.time = time
    this.currentTrack = track
    this.currentSegment = segment
  }

  /**
   * 产出帧。
   * @param time 片段内时间
   * @param segment 宿主片段
   */
  protected def produce(time: Duration, track: Track, segment: Segment): T

  /**
   * 同步到指定时间
   * @param time 片段内时间
   * @param segment 宿主片段
   */
  def sync(time: Duration, track: Track, segment: Segment): Unit = {}

  /** 源的总时长（微秒） */
  def getDuration: Duration

  /**
   * 插入时间轴时源使用的默认时长。
   */
  def getDefaultDuration: Option[Duration]

  def displayName: String

  override def name: String = {
    displayName
  }

  /** 宿主片段在时间线上的可视化 actor。 */
  def createTlSegmentActor(segment: Segment): TlSegmentActor

  /** 本源与给定源能否构造转场。 */
  def canCreateTransitionWith(source: Source[?]): Boolean = false

  /**
   * 由本源与给定源构造转场源。
   */
  def createTransition(source: Source[?]): TransitionSource[? <: Product, ? <: Product] = {
    throw new UnsupportedOperationException(("本源不支持构造转场: ".in(Zh) | "This source does not support creating transitions: ".in(En)).str() + displayName)
  }

  def copy(): Source[T] = this
}

object Source {
  private[pipeline] abstract class TimeIn(defaultData: Time)
    extends Node.InPort[Time](("时间".in(Zh) | "Time".in(En)).str(), defaultData, classOf[Time]) {
    private[pipeline] def timeData: Time

    override val hidden: Boolean = true
  }
}
