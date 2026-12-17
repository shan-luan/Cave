package com.lomekwi.cave.timeline

import com.lomekwi.cave.project.{IdSource, TestProject}
import com.lomekwi.cave.timeline.Duration.*

class TrackRemoveTest extends GdxTestBase {

  private var project: TestProject = null
  private var timeline: TestTimeline = null

  given idSource: IdSource = () => project.session.idSource.nextId()

  override def beforeEach(context: BeforeEach): Unit = {
    project = new TestProject()
    timeline = project.timeline
  }

  private def newContent(duration: Long): Content = new TestCont(duration)

  private def at(value: Long): TimeAt = TimeAt(value.micros)

  extension (lo: Int)
    private def ~~(hi: Int): Interval = Interval(at(lo), at(hi))

  private def place(track: Track, segment: Content, interval: Interval, origin: TimeAt = TimeAt.Zero): Unit = {
    timeline.add(track, segment, interval, origin)
  }

  private def transitionOf(track: Track, time: Long): Transition = track.get(at(time)) match {
    case t: Transition => t
    case _ => null
  }

  test("删除奇数重叠的转场时按下取整对半分割") {
    def t0: Track = timeline.getTrackOrCreate(0)
    val a = newContent(1000)
    val b = newContent(1000)
    place(t0, a, 0 ~~ 1000)
    place(t0, b, 989 ~~ 1500)
    val transition = transitionOf(t0, 995)
    assertEquals(t0.interval(transition), 989 ~~ 1000)

    timeline.remove(transition)

    val after = timeline.getTrackOrCreate(0)
    assertEquals(after.interval(a), 0 ~~ 995)
    assertEquals(after.interval(b), 995 ~~ 1500)
    assert(after.transitionBetween(a, b).isEmpty)
    TrackLayout.assertValid(after)
  }

  test("被第二个后继挤压时删除转场会回滚") {
    def t0: Track = timeline.getTrackOrCreate(0)
    val p = newContent(1000)
    val a = newContent(1000)
    val b = newContent(1000)
    val rn = newContent(1000)
    place(t0, p, 800 ~~ 1100)
    place(t0, a, 1000 ~~ 1101)
    place(t0, b, 1100 ~~ 1500)
    place(t0, rn, 1101 ~~ 2000)
    val transition = transitionOf(t0, 1100)

    timeline.remove(transition)

    val after = timeline.getTrackOrCreate(0)
    assertEquals(after.interval(a), 1000 ~~ 1101)
    assertEquals(after.interval(p), 800 ~~ 1100)
    assertEquals(after.interval(b), 1100 ~~ 1500)
    assertEquals(after.interval(rn), 1101 ~~ 2000)
    assert(transition eq transitionOf(after, 1100))
    TrackLayout.assertValid(after)
  }
}
