package com.lomekwi.cave.pipeline.text

import com.lomekwi.cave.pipeline.Source
import com.lomekwi.cave.project.{IdSource, TestIds}
import com.lomekwi.cave.timeline.{Boundless, Duration, Segment, Track}
import com.lomekwi.cave.timeline.Duration.*
import com.lomekwi.cave.ui.editpanel.tlarea.TlSegmentActor
import SubtitleFilterTest.*
import com.lomekwi.cave.pipeline.subtitle.Subtitle

/**
 * 验证 [[TextFilter]] 对帧文本的正则替换行为，且注册表只为文本片段提供它。
 */
class SubtitleFilterTest extends munit.FunSuite {
  given IdSource = TestIds

  test("默认正则保留原文") {
    var segment: Segment = new TxtCont
    segment = segment.attach(new TextFilter())

    assertEquals(segment.get(0.micros, null).asInstanceOf[Subtitle].text, ORIGIN)
  }

  test("全部替换时重写所有匹配") {
    var segment: Segment = new TxtCont
    val filter = new TextFilter()
    segment = segment.attach(filter)
    segment = segment.setFilterDefault(filter.regexIn, Text("o"))
    segment = segment.setFilterDefault(filter.replaceIn, Text("0"))

    assertEquals(segment.get(0.micros, null).asInstanceOf[Subtitle].text, "hell0 w0rld")
  }

  test("无匹配时保留原文") {
    var segment: Segment = new TxtCont
    val filter = new TextFilter()
    segment = segment.attach(filter)
    segment = segment.setFilterDefault(filter.regexIn, Text("z"))
    segment = segment.setFilterDefault(filter.replaceIn, Text("!"))

    assertEquals(segment.get(0.micros, null).asInstanceOf[Subtitle].text, ORIGIN)
  }

  test("正则非法时抛异常") {
    var segment: Segment = new TxtCont
    val filter = new TextFilter()
    segment = segment.attach(filter)
    segment = segment.setFilterDefault(filter.regexIn, Text("["))
    segment = segment.setFilterDefault(filter.replaceIn, Text("!"))

    intercept[RuntimeException] {
      segment.get(0.micros, null)
    }
  }

  test("正则变化使已编译模式失效") {
    var segment: Segment = new TxtCont
    val filter = new TextFilter()
    segment = segment.attach(filter)
    segment = segment.setFilterDefault(filter.regexIn, Text("o"))
    segment = segment.setFilterDefault(filter.replaceIn, Text("0"))
    segment.get(0.micros, null)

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
      if (product == null) {
        product = new Subtitle(ORIGIN, null)
      }
      // 真实源在每次产出时把帧恢复到基线，替换的语义依赖这一点
      product = product.withText(ORIGIN)
      product
    }

    override def getLengthPerExportFrame: Duration = {
      1.micros
    }

    override def getDuration: Duration = {
      Duration.Inf
    }

    override def getDefaultDuration: Option[Duration] = {
      None
    }

    override def displayName: String = {
      "文本帧源"
    }

    override def createTlSegmentActor(segment: Segment): TlSegmentActor = {
      null
    }
  }
}
