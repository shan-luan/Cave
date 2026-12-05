package com.lomekwi.cave.pipeline.num

import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*
import com.lomekwi.cave.pipeline.Source
import com.lomekwi.cave.timeline.{Segment, Duration, Track}
import com.lomekwi.cave.timeline.Duration.*
import com.lomekwi.cave.ui.editpanel.tlarea.TlSegmentActor

//TODO:WIP
@SerialVersionUID(1L)
class NumSource extends Source[Num] {
  override protected def produce(time: Duration, track: Track, segment: Segment): Num = {
    if (product == null) {
      product = new Num(0)
    }
    product
  }

  override def getLengthPerExportFrame: Duration = {
    1.seconds
  }

  override def getDuration: Duration = {
    Duration.Inf
  }

  override def getDefaultDuration: Option[Duration] = {
    Some(1.seconds * 5)
  }

  override def displayName: String = {
    ("数值源".in(Zh) | "Number Source".in(En)).str()
  }

  override def createTlSegmentActor(segment: Segment): TlSegmentActor = {
    ???
  }

  override def copy(): NumSource = new NumSource
}
