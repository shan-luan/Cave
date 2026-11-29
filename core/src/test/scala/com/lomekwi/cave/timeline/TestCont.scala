package com.lomekwi.cave.timeline

import com.lomekwi.cave.pipeline.{Product, Source, TransitionSource}
import com.lomekwi.cave.project.TestIds
import com.lomekwi.cave.ui.editpanel.tlarea.TlSegmentActor

/**
 * 测试用最小片段。
 */
class TestCont(duration0: Long) extends Clip(TestIds.nextId(), new TestCont.TestSource(duration0))

object TestCont {
  class TestProduct extends Product {
  }

  /** 按给定总时长产出空帧的最小源。 */
  private final class TestSource(duration: Long) extends Source[TestProduct] {
    override protected def produce(time: Timespan, track: Track, segment: Segment): TestProduct = {
      new TestProduct()
    }

    override def getLengthPerExportFrame: Timespan = {
      Timespan(1)
    }

    override def getDuration: Timespan = {
      Timespan(duration)
    }

    override def getDefaultDuration: Option[Timespan] = {
      Some(Timespan(duration))
    }

    override def displayName: String = {
      "test"
    }

    override def createTlSegmentActor(segment: Segment): TlSegmentActor = {
      new TlTestSegmentActor(segment)
    }

    override def copy(): TestSource = new TestSource(duration)

    override def canCreateTransitionWith(source: Source[?]): Boolean = true

    override def createTransition(source: Source[?]): TransitionSource[TestProduct, TestProduct] = {
      new TestTransition(this, source.asInstanceOf[Source[TestProduct]])
    }
  }

  /** 忽略两侧帧与进度的最小转场源。 */
  private final class TestTransition(from: Source[? <: TestProduct], to: Source[? <: TestProduct])
    extends TransitionSource[TestProduct, TestProduct](from, to) {

    override protected def mix(trackIndex: Int, fromProduct: TestProduct, toProduct: TestProduct, progress: Float): TestProduct = {
      new TestProduct()
    }

    override def displayName: String = {
      "test-transition"
    }
  }
}
