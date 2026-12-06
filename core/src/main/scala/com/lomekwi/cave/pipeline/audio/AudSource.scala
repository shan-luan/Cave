package com.lomekwi.cave.pipeline.audio

import com.lomekwi.cave.app.AppAudioOut
import com.lomekwi.cave.pipeline.{Source, Node, TransitionSource, FilterChain, NodeGraph, Time}
import com.lomekwi.cave.resource.media.AudRes
import com.lomekwi.cave.timeline.{Segment, Duration, Track}
import com.lomekwi.cave.ui.editpanel.tlarea.{TlAudSegmentActor, TlSegmentActor}
import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*

@SerialVersionUID(1L)
class AudSource(val audRes: AudRes) extends Source[Aud] {
  private val durationOut: Node.OutPort[Time] = new Node.OutPort[Time](("时长".in(Zh) | "Duration".in(En)).str(), classOf[Time]) {
    override def getData(context: FilterChain | NodeGraph): Time = Time.fromDuration(getDuration)
  }

  override val otherOutPorts: Vector[Node.OutPort[?]] = Vector(durationOut)

  override def sync(time: Duration, track: Track, segment: Segment): Unit = {
    audRes.sync(java.lang.Long.valueOf(segment.id.value), time)
  }

  override protected def produce(time: Duration, track: Track, segment: Segment): Aud = {
    if (product == null) {
      product = new Aud(AppAudioOut.SAMPLE_RATE)
    }

    try {
      audRes.get(java.lang.Long.valueOf(segment.id.value), time, product)
      if (product.samples == null) null else product
    } catch {
      case e: Exception =>
        throw new RuntimeException(e)
    }
  }

  override def getLengthPerExportFrame: Duration = {
    audRes.frameLength
  }

  override def getDuration: Duration = {
    audRes.duration
  }

  override def getDefaultDuration: Option[Duration] = {
    Some(audRes.duration)
  }

  override def displayName: String = {
    ("音频源".in(Zh) | "Audio Source".in(En)).str()
  }

  override def createTlSegmentActor(segment: Segment): TlSegmentActor = {
    new TlAudSegmentActor(segment)
  }

  override def canCreateTransitionWith(source: Source[?]): Boolean = {
    classOf[Aud].isAssignableFrom(source.getType)
  }

  override def createTransition(source: Source[?]): TransitionSource[Aud, Aud] = {
    new AudCrossfadeSource(this, source.asInstanceOf[Source[Aud]])
  }

  override def copy(): AudSource = new AudSource(audRes)
}
