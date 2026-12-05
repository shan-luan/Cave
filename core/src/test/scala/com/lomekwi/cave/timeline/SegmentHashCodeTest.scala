package com.lomekwi.cave.timeline

import com.lomekwi.cave.pipeline.Source
import com.lomekwi.cave.project.TestIds
import com.lomekwi.cave.ui.editpanel.tlarea.TlSegmentActor
import com.lomekwi.cave.timeline.Duration.*

/**
 * 片段的 hashCode 取自 id，与内容无关。
 */
class SegmentHashCodeTest extends GdxTestBase {

  test("Clip 的 hashCode 等于 id 的 hashCode") {
    val cont = new TestCont(1.seconds.value)
    assert(cont.hashCode == cont.id.hashCode)
  }

  test("同 id 不同内容的片段 hashCode 相同") {
    val id = TestIds.nextId()
    val clipA = new Clip(id, new TestCont(1.seconds.value).source)
    val clipB = new Clip(id, new TestCont(2.seconds.value).source)
    assert(clipA != clipB)
    assert(clipA.hashCode == clipB.hashCode)
  }

  test("换 id 后 hashCode 随之改变") {
    val cont = new TestCont(1.seconds.value)
    val moved = cont.withId(TestIds.nextId())
    assert(cont.hashCode != moved.hashCode)
  }

  test("Boundless 与 Transition 同样取自 id") {
    val cont = new TestCont(1.seconds.value)
    val boundless = new Boundless(TestIds.nextId(), new InfSource)
    val transition = new Transition(TestIds.nextId(), cont.source)
    assert(boundless.hashCode == boundless.id.hashCode)
    assert(transition.hashCode == transition.id.hashCode)
  }

  private class InfSource extends Source[TestCont.Test] {
    override protected def produce(time: Duration, track: Track, segment: Segment): TestCont.Test = new TestCont.Test()

    override def getLengthPerExportFrame: Duration = 1.micros

    override def getDuration: Duration = Duration.Inf

    override def getDefaultDuration: Option[Duration] = None

    override def displayName: String = "test-inf"

    override def createTlSegmentActor(segment: Segment): TlSegmentActor = null
  }
}
