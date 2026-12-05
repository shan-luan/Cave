package com.lomekwi.cave.timeline

import com.lomekwi.cave.pipeline.{Filter, FilterChain, Node, NodeGraph, Product, Source, TransitionSource}
import com.lomekwi.cave.project.{IdSource, TestIds, TestProject}
import com.lomekwi.cave.ui.editpanel.tlarea.TlSegmentActor
import com.lomekwi.cave.timeline.Duration.*

/**
 * 转场源框架的模型级测试。
 */
class TransitionSourceTest extends GdxTestBase {
  given IdSource = TestIds

  private var timeline: TestTimeline = null

  private def at(value: Long): TimeAt = TimeAt(value.micros)

  private def span(value: Long): Duration = value.micros

  override def beforeEach(context: BeforeEach): Unit = {
    timeline = new TestProject().timeline
  }

  /** 帧上带产出时间。 */
  class Timed(val producedAt: Duration) extends Product

  private class ProbeSource(duration: Long, nullAt: Duration => Boolean) extends Source[Timed] {
    var lastSync: Duration = Duration.NegInf

    override def sync(time: Duration, track: Track, segment: Segment): Unit = {
      lastSync = time
    }

    override protected def produce(time: Duration, track: Track, segment: Segment): Timed = {
      if (nullAt(time)) null else new Timed(time)
    }

    override def getLengthPerExportFrame: Duration = 1.micros

    override def getDuration: Duration = duration.micros

    override def getDefaultDuration: Option[Duration] = Some(duration.micros)

    override def displayName: String = "probe"

    override def createTlSegmentActor(segment: Segment): TlSegmentActor = null
  }

  private class ProbeContent(duration: Long, canLead: Boolean, nullAt: Duration => Boolean)
    extends Clip(TestIds.nextId(), new ProbeSource(duration, nullAt)) {

    def this(duration: Long, canLead: Boolean) = this(duration, canLead, _ => false)

    override def canCreateTransitionWith(other: Content): Boolean = canLead

    override def createTransition(other: Content)(using ids: IdSource): Transition = {
      new Transition(ids.nextId(), new ProbeTransitionSource(
        this.source.asInstanceOf[Source[Timed]],
        other.source.asInstanceOf[Source[Timed]])) {}
    }
  }

  private class ProbeTransitionSource(from: Source[? <: Timed], to: Source[? <: Timed])
    extends TransitionSource[Timed, Timed](from, to) {

    var lastFrom: Timed = null
    var lastTo: Timed = null
    var lastProgress: Float = -1f

    override def mix(trackIndex: Int, fromProduct: Timed, toProduct: Timed, progress: Float): Timed = {
      lastFrom = fromProduct
      lastTo = toProduct
      lastProgress = progress
      new Timed(Duration.NegInf)
    }

    override def displayName: String = "probe-transition"
  }

  /** 透传滤镜。 */
  private class CountingFilter extends Filter[Product] {
    var count: Int = 0
    var lastProduct: Product = null

    override val filterIn: FilterIn = new FilterIn("输入")

    override val otherInPorts: Vector[Node.InPort[?]] = Vector.empty

    override val filterOut: FilterOut = new FilterOut("输出") {
      override def getData(context: FilterChain | NodeGraph): Product = {
        val product = filterIn.getData(context)
        count += 1
        lastProduct = product
        product
      }
    }

    override val otherOutPorts: Vector[Node.OutPort[?]] = Vector.empty

    override val name: String = "计数"
  }

  /** 左右两块内容重叠出转场。 */
  private def placedTrack(leftLead: Boolean, leftNullAt: Duration => Boolean, rightNullAt: Duration => Boolean)
  : (Track, Transition, ProbeTransitionSource) = {
    val track = timeline.getTrackOrCreate(0)
    val left = new ProbeContent(1000, leftLead, leftNullAt)
    val right = new ProbeContent(1000, canLead = true, rightNullAt)
    timeline.add(track, left, at(0) ~~ at(1000), TimeAt.Zero)
    timeline.add(track, right, at(500) ~~ at(1500), at(500))
    val current = timeline.getTrackOrCreate(0)
    val transition = current.get(at(600)) match {
      case t: Transition => t
      case other => fail("重叠处应是转场，实际: " + other + "；轨道: " + current)
    }
    (current, transition, transition.source.asInstanceOf[ProbeTransitionSource])
  }

  test("mix 收到两侧各自的时间与进度") {
    val (track, transition, source) = placedTrack(leftLead = true, _ => false, _ => false)

    track.frameAt(transition, at(600))
    assertEquals(source.lastFrom.producedAt, span(600))
    assertEquals(source.lastTo.producedAt, span(100))
    assertEqualsFloat(source.lastProgress, 0.2f, 1e-6f)

    track.frameAt(transition, at(999))
    assertEquals(source.lastFrom.producedAt, span(999))
    assertEquals(source.lastTo.producedAt, span(499))
    assertEqualsFloat(source.lastProgress, 499f / 500f, 1e-6f)
  }

  test("产出时使用两侧的滤镜链") {
    val track = timeline.getTrackOrCreate(0)
    val left = new ProbeContent(1000, canLead = true)
    val right = new ProbeContent(1000, canLead = true)
    timeline.add(track, left, at(0) ~~ at(1000), TimeAt.Zero)
    timeline.add(track, right, at(500) ~~ at(1500), at(500))
    val current = timeline.getTrackOrCreate(0)
    val transition = current.get(at(600)) match {
      case t: Transition => t
      case other => fail("重叠处应是转场，实际: " + other + "；轨道: " + current)
    }
    val source = transition.source.asInstanceOf[ProbeTransitionSource]

    val filter = new CountingFilter
    timeline.session.updateSegment(left.id)(_.attach(filter))
    timeline.getTrackOrCreate(0).frameAt(transition, at(600))

    assertEquals(filter.count, 1)
    assert((filter.lastProduct) eq (source.lastFrom))
  }

  test("翻转转场恢复两侧并反转进度") {
    val (track, transition, source) = placedTrack(leftLead = false, _ => false, _ => false)
    val right = track.get(at(1200)) match {
      case c: Content => c
      case _ => fail("转场终点之外应是右内容")
    }
    assert(source.from eq right.source)

    track.frameAt(transition, at(600))
    assertEquals(source.lastFrom.producedAt, span(600))
    assertEquals(source.lastTo.producedAt, span(100))
    assertEqualsFloat(source.lastProgress, 0.8f, 1e-6f)
  }

  test("一侧无帧时向 mix 传入空侧") {
    val (track, transition, source) = placedTrack(leftLead = true, _ == span(600), _ => false)

    track.frameAt(transition, at(600))
    assert((source.lastFrom) == null)
    assertEquals(source.lastTo.producedAt, span(100))
    assertEqualsFloat(source.lastProgress, 0.2f, 1e-6f)
  }

  test("sync 用换算后的时间到达两侧") {
    val (track, transition, _) = placedTrack(leftLead = true, _ => false, _ => false)
    val leftSource = track.get(at(200)).asInstanceOf[Content].source.asInstanceOf[ProbeSource]
    val rightSource = track.get(at(1200)).asInstanceOf[Content].source.asInstanceOf[ProbeSource]

    track.syncAt(transition, at(600))
    assertEquals(leftSource.lastSync, span(600))
    assertEquals(rightSource.lastSync, span(100))
  }

  test("翻转后 sync 正确转发") {
    val (track, transition, _) = placedTrack(leftLead = false, _ => false, _ => false)
    val leftSource = track.get(at(200)).asInstanceOf[Content].source.asInstanceOf[ProbeSource]
    val rightSource = track.get(at(1200)).asInstanceOf[Content].source.asInstanceOf[ProbeSource]

    track.syncAt(transition, at(600))
    assertEquals(leftSource.lastSync, span(600))
    assertEquals(rightSource.lastSync, span(100))
  }

  test("两侧都无帧时不产出帧") {
    val (track, transition, _) = placedTrack(leftLead = true, _ == span(600), _ == span(100))

    assert((track.frameAt(transition, at(600))) == null)
  }
}
