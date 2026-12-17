package com.lomekwi.cave.timeline

import com.lomekwi.cave.project.{IdSource, TestProject}
import com.lomekwi.cave.timeline.Duration.*

class TrackTransitionTest extends GdxTestBase {

  private var timeline: TestTimeline = null

  override def beforeEach(context: BeforeEach): Unit = {
    timeline = new TestProject().timeline
  }

  private def newSegment(duration: Long): Content = new TestCont(duration)

  private def at(value: Long): TimeAt = TimeAt(value.micros)

  private def span(value: Long): Duration = value.micros

  extension (lo: Int)
    private def ~~(hi: Int): Interval = Interval(at(lo), at(hi))

  private def place(track: Track, segment: Content, interval: Interval, origin: TimeAt = TimeAt.Zero): Unit = {
    timeline.add(track, segment, interval, origin)
  }

  private def transitionOf(track: Track, time: Long): Transition = track.get(at(time)) match {
    case t: Transition => t
    case _ => null
  }

  private class NoTransitionCont(duration: Long) extends TestCont(duration) {
    override def canCreateTransitionWith(other: Content): Boolean = false

    override def createTransition(other: Content)(using IdSource): Transition =
      throw new UnsupportedOperationException("转场不应由本片段构造")
  }

  test("重叠内容保留完整区间并共享转场") {
    def t0: Track = timeline.getTrackOrCreate(0)
    val a = newSegment(1000)
    val b = newSegment(1000)
    place(t0, a, 0 ~~ 1000)
    place(t0, b, 500 ~~ 1500)

    assertEquals(t0.interval(a), 0 ~~ 1000)
    assertEquals(t0.interval(b), 500 ~~ 1500)
    assertEquals(t0.interval(transitionOf(t0, 600)), 500 ~~ 1000)
  }

  test("三方重叠被拒绝") {
    def t0: Track = timeline.getTrackOrCreate(0)
    val a = newSegment(1000)
    val b = newSegment(1000)
    val c = newSegment(1000)
    place(t0, a, 0 ~~ 1000)
    place(t0, b, 500 ~~ 1500)

    assert(!timeline.add(t0, c, 800 ~~ 1800, TimeAt.Zero))
    assertEquals(t0.size, 3)
  }

  test("删除转场时把重叠区对半分割") {
    def t0: Track = timeline.getTrackOrCreate(0)
    val a = newSegment(1000)
    val b = newSegment(1000)
    place(t0, a, 0 ~~ 1000)
    place(t0, b, 500 ~~ 1500)
    val transition = transitionOf(t0, 600)

    timeline.remove(transition)

    val after = timeline.getTrackOrCreate(0)
    assertEquals(after.interval(a), 0 ~~ 750)
    assertEquals(after.interval(b), 750 ~~ 1500)
    assert((transitionOf(after, 700)) == null)
  }

  test("收缩内容不能落入左邻居内部") {
    def t0: Track = timeline.getTrackOrCreate(0)
    val a = newSegment(100000)
    val c = newSegment(100000)
    val b = newSegment(100000)
    place(t0, a, 0 ~~ 1000)
    place(t0, c, 500 ~~ 2000)
    place(t0, b, 1200 ~~ 2500)

    val applied: Duration = timeline.setEnd(Seq(c), span(-100000))

    assertEquals(applied, span(-999))
    assertEquals(t0.interval(c), 500 ~~ 1001)
    assertEquals(t0.interval(a), 0 ~~ 1000)
  }

  test("两侧都无法创建转场时重叠被拒绝") {
    def t0: Track = timeline.getTrackOrCreate(0)
    val a = new NoTransitionCont(1000)
    val b = new NoTransitionCont(1000)
    place(t0, a, 0 ~~ 1000)

    assert(!timeline.add(t0, b, 500 ~~ 1500, TimeAt.Zero))
    assertEquals(t0.size, 1)
  }
}
