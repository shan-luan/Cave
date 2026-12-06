package com.lomekwi.cave.pipeline.image

import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.lomekwi.cave.pipeline.{Source, Node, TransitionSource, FilterChain, NodeGraph}
import com.lomekwi.cave.pipeline.num.Num
import com.lomekwi.cave.resource.media.ImgRes
import com.lomekwi.cave.timeline.{Segment, Duration, Track}
import com.lomekwi.cave.timeline.Duration.*
import com.lomekwi.cave.ui.editpanel.tlarea.{TlImgSegmentActor, TlSegmentActor}

import java.util.concurrent.CountDownLatch

@SerialVersionUID(1L)
class ImgSource(val imgRes: ImgRes) extends Source[Img] {
  // TODO: 纹理不可变+池化
  @transient private lazy val texture: Texture = new Texture(imgRes.width, imgRes.height, Pixmap.Format.RGBA8888)
  @volatile @transient private var initialized: Boolean = false
  private var lastTrackIndex: Int = -1

  private val widthOut: Node.OutPort[Num] = new Node.OutPort[Num](("宽度".in(Zh) | "Width".in(En)).str(), classOf[Num]) {
    override def getData(context: FilterChain | NodeGraph): Num = Num(imgRes.width.toDouble)
  }

  private val heightOut: Node.OutPort[Num] = new Node.OutPort[Num](("高度".in(Zh) | "Height".in(En)).str(), classOf[Num]) {
    override def getData(context: FilterChain | NodeGraph): Num = Num(imgRes.height.toDouble)
  }

  override val otherOutPorts: Vector[Node.OutPort[?]] = Vector(widthOut, heightOut)

  override def sync(time: Duration, track: Track, segment: Segment): Unit = {
    imgRes.sync(java.lang.Long.valueOf(segment.id.value), time)
  }

  override protected def produce(time: Duration, track: Track, segment: Segment): Img = {
    if (product != null && lastTrackIndex != track.index) {
      initialized = false
    }
    lastTrackIndex = track.index
    val cd = new CountDownLatch(1)
    if (!initialized) {
      Gdx.app.postRunnable(() => {
        product = new Img()
        product.texture = texture
        product.transform = new Transform(0, 0, 0)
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
    }
    try {
      imgRes.get(java.lang.Long.valueOf(segment.id.value), time, product)
    } catch {
      case e: Exception =>
        throw new RuntimeException(e)
    }
    product.transform = new Transform(0, 0, 0)
    product
  }

  override def getLengthPerExportFrame: Duration = {
    imgRes.frameLength
  }

  override def getDuration: Duration = {
    Duration.Inf
  }

  override def getDefaultDuration: Option[Duration] = {
    Some(1.seconds * 5)
  }

  override def displayName: String = {
    ("图片源".in(Zh) | "Image Source".in(En)).str()
  }

  override def createTlSegmentActor(segment: Segment): TlSegmentActor = {
    new TlImgSegmentActor(segment)
  }

  override def canCreateTransitionWith(source: Source[?]): Boolean = {
    classOf[Img].isAssignableFrom(source.getType)
  }

  override def createTransition(source: Source[?]): TransitionSource[Img, BiRender] = {
    new CrossfadeSource(this, source.asInstanceOf[Source[Img]])
  }

  override def copy(): ImgSource = new ImgSource(imgRes)
}
