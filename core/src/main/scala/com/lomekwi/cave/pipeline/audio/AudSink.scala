package com.lomekwi.cave.pipeline.audio

import com.google.common.eventbus.Subscribe
import com.lomekwi.cave.app.App
import com.lomekwi.cave.project.{ProjectBackgroundedEvent, ProjectSession, ProjectFrontedEvent}
import com.lomekwi.cave.resource.decoder.AudDecRes

import java.util
import java.util.concurrent.{Future, LinkedBlockingQueue, TimeUnit}
import scala.compiletime.uninitialized

class AudSink(private val session: ProjectSession) {
  @volatile private var afm: AudSink.AudMixer = new AudSink.AudMixer(session)
  private var currentFuture: Future[?] = uninitialized

  @Subscribe
  def sink(product: AudProduct): Unit = {
    session.worker(session.producedAt.get(product).trackIndex).sinkPhaser.register()
    afm.submit(product)
  }

  @Subscribe
  def onProjectFronted(event: ProjectFrontedEvent): Unit = {
    stopMixer()
    afm = new AudSink.AudMixer(session)
    currentFuture = App.workerExecutor.submit(afm)
  }

  @Subscribe
  def onProjectBackgrounded(event: ProjectBackgroundedEvent): Unit = {
    stopMixer()
  }

  private def stopMixer(): Unit = {
    val f = currentFuture
    currentFuture = null
    if (f != null) {
      afm.stop()
      try {
        f.get(200, TimeUnit.MILLISECONDS)
      } catch {
        case _: Exception =>
          f.cancel(true)
      }
    }
  }
}

object AudSink {
  private[audio] class AudMixer(private val session: ProjectSession) extends Runnable {
    private final val products: LinkedBlockingQueue[AudProduct] = new LinkedBlockingQueue[AudProduct]()
    private final val output: Array[Float] = new Array[Float](AudDecRes.FRAME_SIZE)
    @volatile private var stopped: Boolean = false

    def stop(): Unit = {
      stopped = true
    }

    override def run(): Unit = {
      while (!stopped) {
        util.Arrays.fill(output, 0f)
        var f: AudProduct = null
        try {
          f = products.poll(AudMixer.POLL_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
        } catch {
          case _: InterruptedException =>
            return
        }
        if (f != null) {
          var continueLoop = true
          while (continueLoop) {
            var j = 0
            for (sample <- f.samples) {
              output(j) += sample
              j += 1
            }
            session.worker(session.producedAt.get(f).trackIndex).sinkPhaser.arriveAndDeregister()
            if (stopped || Thread.currentThread().isInterrupted) {
              continueLoop = false
            } else {
              f = products.poll()
              continueLoop = f != null
            }
          }
          if (stopped || Thread.currentThread().isInterrupted) {
            return
          }
          clamp(output)
          App.audioOut.writeSamples(output)
        }
      }
    }

    private def clamp(samples: Array[Float]): Unit = {
      var i = 0
      while (i < samples.length) {
        samples(i) = Math.max(-1.0f, Math.min(1.0f, samples(i)))
        i += 1
      }
    }

    def submit(f: AudProduct): Unit = {
      products.add(f)
    }
  }

  private object AudMixer {
    private val POLL_TIMEOUT_MILLIS = 20L
  }
}
