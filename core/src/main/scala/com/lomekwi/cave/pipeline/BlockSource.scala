package com.lomekwi.cave.pipeline

import com.lomekwi.cave.timeline.{Segment, Duration, Track}
import com.lomekwi.cave.timeline.Duration.*
import com.lomekwi.cave.ui.editpanel.tlarea.{TlBlockSegmentActor, TlSegmentActor}

/**
 * 阻挡片段的源。
 */
@SerialVersionUID(1L)
class BlockSource extends Source[Product] {

  override protected def produce(time: Duration, track: Track, segment: Segment): Product = {
    null
  }

  override def getLengthPerExportFrame: Duration = 0.micros

  override def getDuration: Duration = Duration.Inf

  override def getDefaultDuration: Option[Duration] = None

  override def displayName: String = ""

  override def createTlSegmentActor(segment: Segment): TlSegmentActor = {
    new TlBlockSegmentActor(segment)
  }
}
