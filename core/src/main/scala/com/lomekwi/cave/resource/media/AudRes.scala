package com.lomekwi.cave.resource.media

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.lomekwi.cave.app.App
import com.lomekwi.cave.pipeline.audio.Aud
import com.lomekwi.cave.resource.decoder.AudDecRes
import com.lomekwi.cave.resource.decoder.DecRes
import com.lomekwi.cave.timeline.Duration
import com.lomekwi.cave.timeline.Duration.*
import com.lomekwi.cave.ui.Colors

import java.io.ObjectInputStream
import java.util
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean
import scala.compiletime.uninitialized

@SerialVersionUID(1L)
class AudRes(path: String) extends MedRes(path) with Previewable with Showable {
  var frameLength: Duration = scala.compiletime.uninitialized

  @transient private var waveformerRef: Waveformer = uninitialized
  @transient private var singleWaveform: SingleWaveform = uninitialized

  override protected def generateMetadata(metadataDecRes: DecRes[?]): Unit = {
    val adr = metadataDecRes.asInstanceOf[AudDecRes]
    frameLength = adr.lengthPerFrame
    codecName = adr.codecName
    codec = adr.codec
  }

  override protected def newDecoder(): AudDecRes = {
    new AudDecRes(this)
  }

  private def getWaveformer: Waveformer = {
    if (waveformerRef == null) {
      waveformerRef = new Waveformer()
    }
    waveformerRef
  }

  def waveformer(): Waveformer = {
    getWaveformer
  }

  override def getPreview(time: Duration): Texture = {
    getWaveformer.queueSlot(time)
    getWaveformer.waveTex
  }

  override def getPreviewInterval: Duration = {
    getWaveformer.bucketDuration
  }

  override def getPreview: Texture = {
    getSingleWaveform.get()
  }

  private def getSingleWaveform: SingleWaveform = {
    if (singleWaveform == null) {
      singleWaveform = new SingleWaveform()
    }
    singleWaveform
  }

  private def readObject(ois: ObjectInputStream): Unit = {
    ois.defaultReadObject()
    waveformerRef = null
    singleWaveform = null
  }

  override def close(): Unit = {
    super.close()
    if (singleWaveform != null) {
      singleWaveform.dispose()
    }
  }

  private class SingleWaveform {
    import com.lomekwi.cave.resource.media.SingleWaveform.*

    private final val generating: AtomicBoolean = new AtomicBoolean(false)
    @transient @volatile private var texture: Texture = uninitialized

    private[media] def get(): Texture = {
      if (texture != null) {
        texture
      } else {
        if (generating.compareAndSet(false, true)) {
          App.workerExecutor.execute(() => generate())
        }
        null
      }
    }

    private def generate(): Unit = {
      val lease = acquire(SingleWaveform.Consumer)
      try {
        val dec = lease.dec.asInstanceOf[AudDecRes]
        if (!dec.initialized) {
          dec.start()
        }
        val product = new Aud(44100)
        val peaks = new Array[Float](W)
        val frameLen = dec.lengthPerFrame
        var t = 0.micros
        var col = 0
        var continueLoop = true
        while (col < W && continueLoop) {
          val colEnd = duration * (col + 1).toLong / W
          dec.get(t, product)
          val samples = product.samples
          if (samples == null) {
            continueLoop = false
          } else {
            for (s <- samples) {
              val a = if (s < 0) -s else s
              if (a > peaks(col)) {
                peaks(col) = a
              }
            }
            t += frameLen
            if (t >= colEnd) {
              col += 1
            }
          }
        }

        val pm = new Pixmap(W, H, Pixmap.Format.RGBA8888)
        pm.setColor(0f, 0f, 0f, 0f)
        pm.fill()
        val mid = H / 2
        pm.setColor(Colors.ACCENT)
        for (x <- 0 until W) {
          val p = Math.min(1f, peaks(x))
          val amp = (p * (mid - 2)).toInt
          pm.drawLine(x, mid - amp, x, mid + amp)
        }
        val fp = pm
        Gdx.app.postRunnable(() => {
          if (texture != null) {
            texture.dispose()
          }
          texture = new Texture(fp)
          texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear)
          fp.dispose()
        })
      } catch {
        case e: Exception =>
          Gdx.app.error("AudRes", "Single waveform failed for " + path, e)
      } finally {
        lease.close()
      }
    }

    private[media] def dispose(): Unit = {
      if (texture != null) {
        texture.dispose()
        texture = null
      }
    }
  }

  class Waveformer private[media] {
    import com.lomekwi.cave.resource.media.Waveformer.*

    final val bucketDuration: Duration = 1.seconds / DECIMATED_RATE
    final val totalBuckets: Int = Math.max(1, (duration / 1.seconds * DECIMATED_RATE).toInt)
    final val texWidth: Int = 512
    final val texHeight: Int = (totalBuckets + texWidth - 1) / texWidth

    @transient var pixmap: Pixmap = uninitialized
    @transient var waveTex: Texture = uninitialized
    @transient private var queued: Array[Boolean] = uninitialized
    @transient @volatile var dirty: Boolean = false

    @transient private val batchSlots: Array[Int] = new Array[Int](BATCH_SIZE)
    @transient private val batchPeaks: Array[Float] = new Array[Float](BATCH_SIZE)
    @transient private var batchCount: Int = 0

    @transient private final val workerRunning: AtomicBoolean = new AtomicBoolean(false)
    @transient private final val pendingSlots: ConcurrentLinkedQueue[Integer] =
      new ConcurrentLinkedQueue[Integer]()

    queued = new Array[Boolean](totalBuckets)

    pixmap = new Pixmap(texWidth, texHeight, Pixmap.Format.RGBA8888)
    pixmap.setColor(0f, 0f, 0f, 1f)
    pixmap.fill()

    Gdx.app.postRunnable(() => {
      waveTex = new Texture(pixmap)
      waveTex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest)
    })

    private[media] def queueSlot(time: Duration): Unit = {
      var idx = (time / bucketDuration).toInt
      if (idx < 0) {
        idx = 0
      }
      if (idx >= totalBuckets) {
        idx = totalBuckets - 1
      }
      if (!queued(idx)) {
        queued(idx) = true
        pendingSlots.offer(idx)
        ensureWorker()
      }
    }

    private def ensureWorker(): Unit = {
      if (workerRunning.compareAndSet(false, true)) {
        App.workerExecutor.execute(() => processPendingSlots())
      }
    }

    private def processPendingSlots(): Unit = {
      val lease = acquire(Waveformer.Consumer)
      try {
        val dec = lease.dec.asInstanceOf[AudDecRes]
        if (!dec.initialized) {
          dec.start()
        }
        val product = new Aud(44100)
        val slots = new Array[Int](BATCH_SIZE)

        var running = true
        while (running) {
          var count = 0
          var i = 0
          while (i < BATCH_SIZE) {
            val idx = pendingSlots.poll()
            if (idx == null) {
              i = BATCH_SIZE
            } else {
              slots(count) = idx
              count += 1
              i += 1
            }
          }
          if (count == 0) {
            running = false
          } else {
            util.Arrays.sort(slots, 0, count)
            dec.sync(bucketDuration * slots(0).toLong)

            for (i <- 0 until count) {
              try {
                val t = bucketDuration * slots(i).toLong
                dec.get(t, product)
                val samples = product.samples
                if (samples != null) {
                  var max = 0f
                  for (s <- samples) {
                    val abs = if (s < 0) -s else s
                    if (abs > max) {
                      max = abs
                    }
                  }
                  batchSlots(batchCount) = slots(i)
                  batchPeaks(batchCount) = Math.min(max, 1f)
                  batchCount += 1
                  if (batchCount >= BATCH_SIZE) {
                    flushBatch()
                  }
                }
              } catch {
                case e: Exception => throw new RuntimeException(e)
              }
            }
          }
        }
        flushBatch()
      } catch {
        case e: Exception =>
          Gdx.app.error("AudRes", "Waveform worker failed for " + path, e)
      } finally {
        lease.close()
        workerRunning.set(false)
        if (!pendingSlots.isEmpty) {
          ensureWorker()
        }
      }
    }

    private def flushBatch(): Unit = {
      if (batchCount != 0) {
        val n = batchCount
        val slots = util.Arrays.copyOf(batchSlots, n)
        val peaks = util.Arrays.copyOf(batchPeaks, n)
        Gdx.app.postRunnable(() => {
          for (i <- 0 until n) {
            val px = slots(i) % texWidth
            val py = slots(i) / texWidth
            pixmap.setColor(peaks(i), 0f, 0f, 1f)
            pixmap.drawPixel(px, py)
          }
          dirty = true
        })
        batchCount = 0
      }
    }
  }
}

private[media] object SingleWaveform {
  private[media] val W = 160
  private[media] val H = 90

  private[media] val Consumer: AnyRef = new Object
}

private[media] object Waveformer {
  private[media] val DECIMATED_RATE = 400
  private[media] val BATCH_SIZE = 64

  private[media] val Consumer: AnyRef = new Object
}
