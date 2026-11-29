package com.lomekwi.cave.pipeline.image

import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.lomekwi.cave.pipeline.{Source, Node, TransitionSource, FilterChain, NodeGraph}
import com.lomekwi.cave.resource.media.ImgRes
import com.lomekwi.cave.timeline.{Segment, Timespan, Track}
import com.lomekwi.cave.ui.editpanel.tlarea.{TlImgSegmentActor, TlSegmentActor}

import java.util.concurrent.CountDownLatch

@SerialVersionUID(1L)
class ImgSource(var imgRes: ImgRes) extends Source[ImgProduct] {
  @transient private lazy val texture: Texture = new Texture(imgRes.width, imgRes.height, Pixmap.Format.RGBA8888)
  @volatile @transient private var initialized: Boolean = false
  private var lastTrackIndex: Int = -1

  private val widthOut: Node.OutPort[Double] = new Node.OutPort[Double](("宽度".in(Zh) | "Width".in(En)).str(), classOf[Double]) {
    override def getData(context: FilterChain | NodeGraph): Double = imgRes.width.toDouble
  }

  private val heightOut: Node.OutPort[Double] = new Node.OutPort[Double](("高度".in(Zh) | "Height".in(En)).str(), classOf[Double]) {
    override def getData(context: FilterChain | NodeGraph): Double = imgRes.height.toDouble
  }

  override val otherOutPorts: Vector[Node.OutPort[?]] = Vector(widthOut, heightOut)

  override def sync(time: Timespan, track: Track, segment: Segment): Unit = {
    imgRes.sync(segment, time)
  }

  override protected def produce(time: Timespan, track: Track, segment: Segment): ImgProduct = {
    if (product != null && lastTrackIndex != track.index) {
      initialized = false
    }
    lastTrackIndex = track.index
    val cd = new CountDownLatch(1)
    if (!initialized) {
      Gdx.app.postRunnable(() => {
        product = new ImgProduct()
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
      imgRes.get(segment, time, product)
    } catch {
      case e: Exception =>
        throw new RuntimeException(e)
    }
    product.transform.reset(0, 0)
    product.opacity = 1f
    product
  }

  override def getLengthPerExportFrame: Timespan = {
    imgRes.frameLength
  }

  override def getDuration: Timespan = {
    Timespan.MaxValue
  }

  override def getDefaultDuration: Option[Timespan] = {
    Some(Timespan.SECOND * 5)
  }

  override def displayName: String = {
    ("图片源".in(Zh) | "Image Source".in(En)).str()
  }

  override def createTlSegmentActor(segment: Segment): TlSegmentActor = {
    new TlImgSegmentActor(segment)
  }

  override def canCreateTransitionWith(source: Source[?]): Boolean = {
    classOf[ImgProduct].isAssignableFrom(source.getType)
  }

  override def createTransition(source: Source[?]): TransitionSource[ImgProduct, BiRenderProduct] = {
    new CrossfadeSource(this, source.asInstanceOf[Source[ImgProduct]])
  }

  override def onDuplicate(original: Source[?]): Unit = {
    val source = original.asInstanceOf[ImgSource]
    this.imgRes = source.imgRes
  }
}
