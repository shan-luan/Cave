package com.lomekwi.cave.timeline

import com.lomekwi.cave.pipeline.{Product, Source, TransitionSource}
import com.lomekwi.cave.project.{IdSource, TestIds, TestProject}
import com.lomekwi.cave.ui.editpanel.tlarea.TlSegmentActor
import com.lomekwi.cave.timeline.Duration.*

class TransitionSourceTest extends GdxTestBase {
  given IdSource = TestIds

  private var timeline: TestTimeline = null

  private def at(value: Long): TimeAt = TimeAt(value.micros)

  private def span(value: Long): Duration = value.micros

  override def beforeEach(context: BeforeEach): Unit = {
    timeline = new TestProject().timeline
  }

  class Timed(val producedAt: Duration) extends Product

  private class ProbeSource(duration: Long, nullAt: Duration => Boolean) extends Source[Timed] {
    override protected def produce(time: Duration, track: Track, segment: Segment): Timed = {
      if (nullAt(time)) null else new Timed(time)
    }

    override def getDuration: Duration = duration.micros

    override def getDefaultDuration: Option[Duration] = Some(duration.micros)

    override def displayName: String = "probe"

    override def createTlSegmentActor(segment: Segment): TlSegmentActor = null
  }

  private class ProbeContent(duration: Long, canLead: Boolean, nullAt: Duration => Boolean)
    extends Clip(TestIds.nextId(), new ProbeSource(duration, nullAt)) {

    def this(duration: Long, canLead: Boolean) = this(duration, canLead, _ => false)

    override def canCreateTransitionWith(other: Content): Boolean = canLead

    override def createTransition(other: Content)(using ids: IdSource): Transition =
      new Transition(ids.nextId(), new ProbeTransitionSource(
        this.source.asInstanceOf[Source[Timed]],
        other.source.asInstanceOf[Source[Timed]]) {})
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
}
