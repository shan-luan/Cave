package com.lomekwi.cave.pipeline.image

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.lomekwi.cave.pipeline.{Source, Node, TransitionSource, FilterChain, NodeGraph}
import com.lomekwi.cave.resource.media.VdoRes
import com.lomekwi.cave.timeline.{Segment, Timespan, Track}
import com.lomekwi.cave.ui.editpanel.tlarea.{TlSegmentActor, TlVdoSegmentActor}

import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*

import java.util.concurrent.CountDownLatch

@SerialVersionUID(1L)
class VdoSource(var vdoRes: VdoRes) extends Source[ImgFrame] {
  @transient private lazy val texture: Texture = new Texture(vdoRes.width, vdoRes.height, Pixmap.Format.RGBA8888)
  @volatile @transient private var initialized: Boolean = false

  private val widthOut: Node.OutPort[Double] = new Node.OutPort[Double](("宽度".in(Zh) | "Width".in(En)).str(), classOf[Double]) {
    override def getData(context: FilterChain | NodeGraph): Double = vdoRes.width.toDouble
  }

  private val heightOut: Node.OutPort[Double] = new Node.OutPort[Double](("高度".in(Zh) | "Height".in(En)).str(), classOf[Double]) {
    override def getData(context: FilterChain | NodeGraph): Double = vdoRes.height.toDouble
  }

  private val durationOut: Node.OutPort[Double] = new Node.OutPort[Double](("时长".in(Zh) | "Duration".in(En)).str(), classOf[Double]) {
    override def getData(context: FilterChain | NodeGraph): Double = getDuration.value.toDouble
  }

  override val otherOutPorts: Vector[Node.OutPort[?]] = Vector(widthOut, heightOut, durationOut)

  override def sync(time: Timespan, track: Track, segment: Segment): Unit = {
    vdoRes.sync(segment, time)
  }

  override protected def produce(time: Timespan, track: Track, segment: Segment): ImgFrame = {
    if (frame != null && frame.trackIndex != track.index) {
      initialized = false
    }
    val cd = new CountDownLatch(1)
    if (!initialized) {
      Gdx.app.postRunnable(() => {
        frame = new ImgFrame(track.index, segment.id)
        frame.texture = texture
        frame.transform = new Transform(0, 0, 0)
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
      vdoRes.get(segment, time, frame)
    } catch {
      case e: Exception =>
        throw new RuntimeException(e)
    }
    frame.transform.reset(0, 0)
    frame.opacity = 1f
    frame
  }

  override def getLengthPerExportFrame: Timespan = {
    vdoRes.frameLength
  }

  override def getDuration: Timespan = {
    vdoRes.duration
  }

  override def getDefaultDuration: Option[Timespan] = {
    Some(vdoRes.duration)
  }

  override def displayName: String = {
    ("视频源".in(Zh) | "Video Source".in(En)).str()
  }

  override def createTlSegmentActor(segment: Segment): TlSegmentActor = {
    new TlVdoSegmentActor(segment)
  }

  override def canCreateTransitionWith(source: Source[?]): Boolean = {
    classOf[ImgFrame].isAssignableFrom(source.getType)
  }

  override def createTransition(source: Source[?]): TransitionSource[ImgFrame, BiRenderFrame] = {
    new CrossfadeSource(this, source.asInstanceOf[Source[ImgFrame]])
  }

  override def onDuplicate(original: Source[?]): Unit = {
    val source = original.asInstanceOf[VdoSource]
    this.vdoRes = source.vdoRes
  }
}
