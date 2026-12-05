package com.lomekwi.cave.timeline

import com.lomekwi.cave.pipeline.{Product, Source, TransitionSource}
import com.lomekwi.cave.project.TestIds
import com.lomekwi.cave.ui.editpanel.tlarea.TlSegmentActor
import com.lomekwi.cave.timeline.Duration.*

/**
 * 测试用最小片段。
 */
class TestCont(duration0: Long) extends Clip(TestIds.nextId(), new TestCont.TestSource(duration0))

object TestCont {
  class Test extends Product {
  }

  /** 按给定总时长产出空帧的最小源。 */
  private final class TestSource(duration: Long) extends Source[Test] {
    override protected def produce(time: Duration, track: Track, segment: Segment): Test = {
      new Test()
    }

    override def getLengthPerExportFrame: Duration = {
      1.micros
    }

    override def getDuration: Duration = {
      duration.micros
    }

    override def getDefaultDuration: Option[Duration] = {
      Some(duration.micros)
    }

    override def displayName: String = {
      "test"
    }

    override def createTlSegmentActor(segment: Segment): TlSegmentActor = {
      new TlTestSegmentActor(segment)
    }

    override def copy(): TestSource = new TestSource(duration)

    override def canCreateTransitionWith(source: Source[?]): Boolean = true

    override def createTransition(source: Source[?]): TransitionSource[Test, Test] = {
      new TestTransition(this, source.asInstanceOf[Source[Test]])
    }
  }

  /** 忽略两侧帧与进度的最小转场源。 */
  private final class TestTransition(from: Source[? <: Test], to: Source[? <: Test])
    extends TransitionSource[Test, Test](from, to) {

    override protected def mix(trackIndex: Int, fromProduct: Test, toProduct: Test, progress: Float): Test = {
      new Test()
    }

    override def displayName: String = {
      "test-transition"
    }
  }
}
