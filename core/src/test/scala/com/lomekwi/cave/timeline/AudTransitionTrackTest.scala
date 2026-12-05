package com.lomekwi.cave.timeline

import com.lomekwi.cave.app.AppAudioOut
import com.lomekwi.cave.pipeline.{Source, TransitionSource}
import com.lomekwi.cave.pipeline.audio.{AudCrossfadeSource, Aud}
import com.lomekwi.cave.project.{TestIds, TestProject}
import com.lomekwi.cave.resource.decoder.AudDecRes
import com.lomekwi.cave.ui.editpanel.tlarea.TlSegmentActor
import com.lomekwi.cave.timeline.Duration.*

/**
 * 音频转场在轨道上的派生测试。
 */
class AudTransitionTrackTest extends GdxTestBase {

  private var timeline: TestTimeline = null

  private def at(value: Long): TimeAt = TimeAt(value.micros)

  override def beforeEach(context: BeforeEach): Unit = {
    timeline = new TestProject().timeline
  }

  /** 产出固定填充值帧的音频探针源。 */
  private class AudProbeSource(fill: Float) extends Source[Aud] {
    override protected def produce(time: Duration, track: Track, segment: Segment): Aud = {
      if (product == null) {
        product = new Aud(AppAudioOut.SAMPLE_RATE)
      }
      product.samples = Array.fill(AudDecRes.FRAME_SIZE)(fill)
      product
    }

    override def getLengthPerExportFrame: Duration = 1.micros

    override def getDuration: Duration = 1000.micros

    override def getDefaultDuration: Option[Duration] = Some(1000.micros)

    override def displayName: String = "aud-probe"

    override def createTlSegmentActor(segment: Segment): TlSegmentActor = null

    override def canCreateTransitionWith(source: Source[?]): Boolean = {
      classOf[Aud].isAssignableFrom(source.getType)
    }

    override def createTransition(source: Source[?]): TransitionSource[Aud, Aud] = {
      new AudCrossfadeSource(this, source.asInstanceOf[Source[Aud]])
    }
  }

  test("重叠的音频片段推导出交叉淡化转场") {
    val track = timeline.getTrackOrCreate(0)
    timeline.add(track, new Clip(TestIds.nextId(), new AudProbeSource(0.5f)), at(0) ~~ at(1000), TimeAt.Zero)
    timeline.add(track, new Clip(TestIds.nextId(), new AudProbeSource(-0.25f)), at(500) ~~ at(1500), at(500))
    val current = timeline.getTrackOrCreate(0)

    val transition = current.get(at(600)) match {
      case t: Transition => t
      case other => fail("重叠处应是转场，实际: " + other)
    }
    assert(transition.source.isInstanceOf[AudCrossfadeSource])

    val mixed = current.frameAt(transition, at(600)).asInstanceOf[Aud]
    val expected = 0.5f * math.cos(0.2f * math.Pi / 2).toFloat - 0.25f * math.sin(0.2f * math.Pi / 2).toFloat
    assertEqualsFloat(mixed.samples(0), expected, 1e-5f)
  }
}
