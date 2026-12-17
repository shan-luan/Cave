package com.lomekwi.cave.pipeline.text

import com.lomekwi.cave.pipeline.Source
import com.lomekwi.cave.project.{IdSource, TestIds}
import com.lomekwi.cave.timeline.{Boundless, Duration, Segment, Track}
import com.lomekwi.cave.timeline.Duration.*
import com.lomekwi.cave.ui.editpanel.tlarea.TlSegmentActor
import SubtitleFilterTest.*
import com.lomekwi.cave.pipeline.subtitle.Subtitle

class SubtitleFilterTest extends munit.FunSuite {
  given IdSource = TestIds

  test("正则变化使已编译模式失效") {
    var segment: Segment = new TxtCont
    val filter = new TextFilter()
    segment = segment.attach(filter)
    segment = segment.setFilterDefault(filter.regexIn, Text("o"))
    segment = segment.setFilterDefault(filter.replaceIn, Text("0"))
    assertEquals(segment.get(0.micros, null).asInstanceOf[Subtitle].text, "hell0 w0rld")

    segment = segment.setFilterDefault(filter.regexIn, Text("l"))
    segment = segment.setFilterDefault(filter.replaceIn, Text("L"))
    assertEquals(segment.get(0.micros, null).asInstanceOf[Subtitle].text, "heLLo worLd")
  }
}

object SubtitleFilterTest {
  private val ORIGIN = "hello world"

  private final class TxtCont extends Boundless(TestIds.nextId(), new TxtSource)

  private final class TxtSource extends Source[Subtitle] {
    override protected def produce(time: Duration, track: Track, segment: Segment): Subtitle = {
      if (product == null) product = new Subtitle(ORIGIN, null)
      product = product.withText(ORIGIN)
      product
    }

    override def getDuration: Duration = Duration.Inf

    override def getDefaultDuration: Option[Duration] = None

    override def displayName: String = "文本帧源"

    override def createTlSegmentActor(segment: Segment): TlSegmentActor = null
  }
}
