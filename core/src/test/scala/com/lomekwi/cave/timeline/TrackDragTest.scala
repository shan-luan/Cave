package com.lomekwi.cave.timeline

import com.lomekwi.cave.project.TestProject
import com.lomekwi.cave.timeline.Duration.*

class TrackDragTest extends GdxTestBase {

  private var project: TestProject = null
  private var timeline: TestTimeline = null

  override def beforeEach(context: BeforeEach): Unit = {
    project = new TestProject()
    timeline = project.timeline
  }

  private def newSegment(duration: Long): Content = new TestCont(duration)

  private def at(value: Long): TimeAt = TimeAt(value.micros)

  private def span(value: Long): Duration = value.micros

  private def place(track: Track, segment: Content, interval: Interval): Unit =
    timeline.add(track, segment, interval, TimeAt.Zero)

  private def srcAt(track: Track, time: Long): Segment = track.get(at(time)) match {
    case s: Segment => s
    case _: Gap => null
  }

  test("移动含转场的组不会重复位移转场") {
    def t0: Track = timeline.getTrackOrCreate(0)
    val a = newSegment(1000_000L)
    val b = newSegment(1000_000L)
    place(t0, a, TrackDragTest.interval(0, 1000_000))
    place(t0, b, TrackDragTest.interval(800_000, 1800_000))

    val tr = t0.transitionBetween(a.asInstanceOf[Content], b.asInstanceOf[Content]).getOrElse(fail("a 与 b 之间应有转场"))
    val members = Seq(a, tr, b)
    assertEquals(timeline.moveTime(members, span(100_000)), span(100_000))

    assertEquals(t0.interval(a), TrackDragTest.interval(100_000, 1100_000))
    assertEquals(t0.interval(b), TrackDragTest.interval(900_000, 1900_000))
    assertEquals(t0.interval(tr), TrackDragTest.interval(900_000, 1100_000))
  }

  test("移入已占用位置生成转场") {
    def t0: Track = timeline.getTrackOrCreate(0)
    val mover = newSegment(100)
    val obstacle = newSegment(1000)
    place(t0, mover, TrackDragTest.interval(0, 100))
    place(t0, obstacle, TrackDragTest.interval(100, 1100))

    assertEquals(timeline.moveTime(Seq(mover), span(150)), span(99))
    assertEquals(t0.interval(mover), TrackDragTest.interval(99, 199))
    val transition = srcAt(t0, 150)
    assert(transition.isInstanceOf[Transition])
    assertEquals(t0.interval(transition), TrackDragTest.interval(100, 199))
    assertEquals(t0.interval(obstacle), TrackDragTest.interval(100, 1100))
  }

  test("跨轨道移动保留与转场相邻片段的未绑定区间") {
    def t0: Track = timeline.getTrackOrCreate(0)
    def t1: Track = timeline.getTrackOrCreate(1)
    val a = newSegment(100)
    val b = newSegment(100)
    place(t0, a, TrackDragTest.interval(0, 100))
    timeline.add(t0, b, TrackDragTest.interval(80, 180), at(80))

    assertEquals(timeline.moveTrack(Seq(b), 1), 1)
    assertEquals(t1.interval(b), TrackDragTest.interval(80, 180))
    assertEquals(t1.getOrigin(b), at(80))
    assertEquals(t0.interval(a), TrackDragTest.interval(0, 100))
    assert(!t0.exists(_.isInstanceOf[Transition]))
  }

  test("向后设置起点时钳制到最近障碍边缘") {
    def t0: Track = timeline.getTrackOrCreate(0)
    val s = newSegment(200)
    val obstacle = newSegment(50)
    place(t0, s, TrackDragTest.interval(50, 100))
    place(t0, obstacle, TrackDragTest.interval(0, 30))

    assertEquals(timeline.setStart(Seq(s), span(-60)), span(-49))
    assertEquals(t0.interval(s), TrackDragTest.interval(1, 100))
    assertEquals(t0.interval(obstacle), TrackDragTest.interval(0, 30))
    val transition = srcAt(t0, 10)
    assert(transition.isInstanceOf[Transition])
    assertEquals(t0.interval(transition), TrackDragTest.interval(1, 30))
  }

  test("设置组起点时相邻成员一起移动并钳制") {
    def t0: Track = timeline.getTrackOrCreate(0)
    val a = newSegment(100)
    val b = newSegment(100)
    place(t0, a, TrackDragTest.interval(100, 200))
    place(t0, b, TrackDragTest.interval(200, 300))

    assertEquals(timeline.setStart(Seq(a, b), span(-50)), span(-50))
    assertEquals(t0.interval(a), TrackDragTest.interval(50, 200))
    assertEquals(t0.interval(b), TrackDragTest.interval(150, 300))
    val transition = srcAt(t0, 175)
    assert(transition.isInstanceOf[Transition])
    assertEquals(t0.interval(transition), TrackDragTest.interval(150, 200))

    assertEquals(timeline.setStart(Seq(a, b), span(-50)), span(-50))
    assertEquals(t0.interval(a), TrackDragTest.interval(0, 200))
    assertEquals(t0.interval(b), TrackDragTest.interval(100, 300))
    assertEquals(t0.interval(srcAt(t0, 175)), TrackDragTest.interval(100, 200))

    assertEquals(timeline.setStart(Seq(a, b), span(-50)), span(0))
    assertEquals(t0.interval(a), TrackDragTest.interval(0, 200))
    assertEquals(t0.interval(b), TrackDragTest.interval(100, 300))
  }
}

object TrackDragTest {
  private def interval(lo: Long, hi: Long): Interval =
    TimeAt(lo.micros) ~~ TimeAt(hi.micros)
}
