package com.lomekwi.cave.pipeline.subtitle

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.lomekwi.cave.pipeline.image.Transform
import com.lomekwi.cave.pipeline.num.Num
import com.lomekwi.cave.pipeline.text.Text
import com.lomekwi.cave.pipeline.{Node, Source}
import com.lomekwi.cave.resource.media.FontRes
import com.lomekwi.cave.timeline.Duration.*
import com.lomekwi.cave.timeline.{Duration, Segment, Track}
import com.lomekwi.cave.ui.editpanel.tlarea.{TlSegmentActor, TlTextSegmentActor}
import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*

import java.util.concurrent.CountDownLatch
import scala.compiletime.uninitialized

@SerialVersionUID(1L)
class SubtitleSource(text: String) extends Source[Subtitle] {
  private[subtitle] final val textIn: Node.InPort[Text] = new Node.InPort[Text](("文本".in(Zh) | "Text".in(En)).str(), Text(text), classOf[Text]) {}
  private[subtitle] final val fontSizeIn: Node.InPort[Num] = new Node.InPort[Num](("字号".in(Zh) | "Font Size".in(En)).str(), Num(48.0), classOf[Num]) {}
  @transient private var fontRes: FontRes = uninitialized
  @transient private var font: Option[BitmapFont] = None
  // 已生成的字体字号，用于检测端口字号被外部修改后需要重建字体
  @transient private var generatedFontSize: Int = 0
  @volatile @transient private var initialized: Boolean = false
  private var lastTrackIndex: Int = -1

  override val otherInPorts: Vector[Node.InPort[?]] = Vector(textIn, fontSizeIn)

  fontRes = new FontRes("font/noto.otf")

  def this() = {
    this(("请输入文本".in(Zh) | "Enter text".in(En)).str())
  }

  def getText(segment: Segment): String = {
    segment.defaultOf(textIn).asInstanceOf[Text].text
  }

  private def getFontSize(segment: Segment): Int = {
    segment.filterChain.defaultOf(fontSizeIn).asInstanceOf[Num].value.toInt
  }

  def getFontRes: FontRes = {
    fontRes
  }

  //FIXME：原地改资源且不标脏/不进 undo；目前没有调用点，若启用需改成 withX 并回写片段。
  def setFontRes(fontRes: FontRes): Unit = {
    if (this.fontRes != null && (this.fontRes ne fontRes)) {
      this.fontRes.close()
    }
    this.fontRes = fontRes
  }

  def getFontPath: String = {
    if (fontRes != null) fontRes.path else ""
  }

  def setFontPath(path: String): Unit = {
    if (fontRes != null) {
      fontRes.close()
    }
    fontRes = new FontRes(path)
    invalidateFont()
  }

  private def invalidateFont(): Unit = {
    font = None
    initialized = false
  }

  override protected def produce(time: Duration, track: Track, segment: Segment): Subtitle = {
    if (product != null && lastTrackIndex != track.index) {
      initialized = false
    }
    lastTrackIndex = track.index
    val fontSize = getFontSize(segment)
    if (font.isDefined && generatedFontSize != fontSize) {
      // spinner 等外部直接改了端口值，丢弃旧字体并重建帧
      font = None
      initialized = false
    }
    if (!initialized) {
      val cd = new CountDownLatch(1)
      Gdx.app.postRunnable(() => {
        if (font.isEmpty) {
          font = Some(fontRes.getFont(fontSize))
          generatedFontSize = fontSize
        }
        initialized = true
        cd.countDown()
      })
      try {
        cd.await()
      } catch {
        case _: InterruptedException =>
          Thread.currentThread().interrupt()
          return null
      }
      product = null
    }
    val text = getText(segment)
    val f = font.orNull
    product = if (product == null) new Subtitle(text, f) else product.withText(text).withFont(f)
    product.transform = new Transform(0, 0, 0)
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
    ("文本源".in(Zh) | "Text Source".in(En)).str()
  }

  override def createTlSegmentActor(segment: Segment): TlSegmentActor = {
    new TlTextSegmentActor(segment)
  }

  override def copy(): SubtitleSource = {
    val copy = new SubtitleSource(textIn.defaultData.asInstanceOf[Text].text)
    copy.setFontRes(new FontRes(fontRes.path))
    copy
  }
}
