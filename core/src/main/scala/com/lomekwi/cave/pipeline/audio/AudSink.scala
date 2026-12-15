package com.lomekwi.cave.pipeline.audio

import com.google.common.eventbus.Subscribe
import com.lomekwi.cave.app.App
import com.lomekwi.cave.playback.{PlayState, RefreshRequestEvent}
import com.lomekwi.cave.project.{ProducedAt, ProjectBackgroundedEvent, ProjectFrontedEvent, ProjectSession}
import com.lomekwi.cave.timeline.{Segment, TimeAt}

import java.util
import java.util.concurrent.locks.LockSupport
import java.util.concurrent.{Future, TimeUnit}

class AudSink(private val session: ProjectSession) {
  @volatile private var afm: AudSink.AudMixer = new AudSink.AudMixer(session)
  private var currentFuture: Option[Future[?]] = None

  @Subscribe
  def onRefreshRequested(event: RefreshRequestEvent.type): Unit = {
    afm.requestRefresh()
  }

  @Subscribe
  def onProjectFronted(event: ProjectFrontedEvent.type): Unit = {
    stopMixer()
    afm = new AudSink.AudMixer(session)
    currentFuture = Some(App.workerExecutor.submit(afm))
  }

  @Subscribe
  def onProjectBackgrounded(event: ProjectBackgroundedEvent.type): Unit = {
    stopMixer()
  }

  private def stopMixer(): Unit = {
    val f = currentFuture
    currentFuture = None
    f.foreach { future =>
      afm.stop()
      try {
        future.get(200, TimeUnit.MILLISECONDS)
      } catch {
        case _: Exception =>
          future.cancel(true)
      }
    }
  }
}

object AudSink {
  private[audio] class AudMixer(private val session: ProjectSession) extends Runnable {
    private final val output: Array[Float] = new Array[Float](Aud.SIZE)
    @volatile private var stopped: Boolean = false
    @volatile private var refreshRequested: Boolean = true
    @volatile private var thread: Thread = null

    def stop(): Unit = {
      stopped = true
      wake()
    }

    def requestRefresh(): Unit = {
      refreshRequested = true
      wake()
    }

    private def wake(): Unit = {
      val t = thread
      if (t != null) LockSupport.unpark(t)
    }

    override def run(): Unit = {
      thread = Thread.currentThread()
      try {
        while (!stopped) {
          val playhead = session.playhead
          val playing = playhead.state == PlayState.Playing
          if (playing) {
            refreshRequested = false
            mix(playhead.getTime, playing = true)
          } else if (refreshRequested) {
            refreshRequested = false
            mix(playhead.getTime, playing = false)
          } else {
            LockSupport.parkNanos(AudMixer.IDLE_NANOS)
          }
        }
      } finally {
        thread = null
      }
    }

    private def mix(time: TimeAt, playing: Boolean): Unit = {
      util.Arrays.fill(output, 0f)
      var hasSamples = false
      for (track <- session.timeline.getTracks) {
        track.get(time) match {
          case s: Segment if classOf[Aud].isAssignableFrom(s.getType) =>
            val product = track.frameAt(track.segment(s.id), time)
            if (product != null) {
              val aud = product.asInstanceOf[Aud]
              aud.samples.foreach { samples =>
                session.producedAt.put(aud, ProducedAt(track.index, s.id))
                var i = 0
                while (i < samples.length && i < output.length) {
                  output(i) += samples(i)
                  i += 1
                }
                hasSamples = true
              }
            }
          case _ =>
        }
      }
      if (hasSamples || playing) {
        clamp(output)
        App.audioOut.writeSamples(output)
      }
    }

    private def clamp(samples: Array[Float]): Unit = {
      var i = 0
      while (i < samples.length) {
        samples(i) = Math.max(-1.0f, Math.min(1.0f, samples(i)))
        i += 1
      }
    }
  }

  private object AudMixer {
    private val IDLE_NANOS = 20_000_000L
  }
}
