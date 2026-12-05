package com.lomekwi.cave.task

import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*
import org.bytedeco.ffmpeg.global.avcodec.AV_CODEC_ID_AAC

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.FrameBuffer
import com.badlogic.gdx.math.Matrix4
import com.lomekwi.cave.pipeline.Product
import com.lomekwi.cave.pipeline.audio.Aud
import com.lomekwi.cave.pipeline.image.Renderable
import com.lomekwi.cave.project.Project
import com.lomekwi.cave.resource.decoder.AudDecRes
import com.lomekwi.cave.timeline.{Gap, TimeAt, Segment, Timeline, Duration, Track}
import com.lomekwi.cave.timeline.Duration.*

import org.bytedeco.javacv.FFmpegFrameRecorder

import java.io.File
import java.nio.FloatBuffer
import java.util
import java.util.concurrent.SynchronousQueue
import java.util.concurrent.atomic.AtomicReferenceArray

import scala.compiletime.uninitialized

class VideoExportTask(private val timeline: Timeline, private val project: Project, outputFile: File, width: Int, height: Int, private val fps: Double, private val bitrate: Int) extends Task {
  private var recorder: FFmpegFrameRecorder = uninitialized
  private var frames: AtomicReferenceArray[Product] = uninitialized
  private var activeSegments: Array[Segment] = uninitialized
  private var fb: FrameBuffer = uninitialized
  private var batch: SpriteBatch = uninitialized
  @volatile private var t: TimeAt = TimeAt.Zero
  private var frameLen: Duration = 0.micros
  private var cvFrame: org.bytedeco.javacv.Frame = uninitialized
  private final val queue: SynchronousQueue[org.bytedeco.javacv.Frame] = new SynchronousQueue[org.bytedeco.javacv.Frame]()
  private var projMatrix: Matrix4 = uninitialized

  recorder = new FFmpegFrameRecorder(outputFile, width, height)

  {
    var i = 0
    for (_ <- timeline) {
      i += 1
    }
    frames = new AtomicReferenceArray[Product](i)
    activeSegments = new Array[Segment](i)
  }
  fb = new FrameBuffer(Pixmap.Format.RGBA8888, width, height, true)
  batch = new SpriteBatch()
  frameLen = 1.seconds / fps
  cvFrame = new org.bytedeco.javacv.Frame(width, height, org.bytedeco.javacv.Frame.DEPTH_UBYTE, 4)
  projMatrix = new Matrix4().setToOrtho(0, fb.getWidth.toFloat, fb.getHeight.toFloat, 0, 0, 1)

  override def getProgress: Float = {
    t.value.toFloat / timeline.getLength.value
  }

  override def run(): Unit = {
    try {
      recorder.setVideoBitrate(bitrate)
      recorder.setAudioChannels(VideoExportTask.AUDIO_CHANNELS)
      recorder.setSampleRate(VideoExportTask.AUDIO_SAMPLE_RATE)
      recorder.setAudioCodec(AV_CODEC_ID_AAC)
      recorder.setFrameRate(fps)
      recorder.start()
      var i: Int = 0
      while (t < timeline.getLength) {
        i = 0
        for (track <- timeline) {
          val segment = track.get(t) match {
            case s: Segment => s
            case _: Gap => null
          }
          if (activeSegments(i) != segment) {
            if (segment != null) {
              track.syncAt(segment, t)
            }
            activeSegments(i) = segment
          }
          if (segment == null) {
            frames.set(i, null)
          } else {
            frames.set(i, track.frameAt(segment, t))
          }
          i += 1
        }
        Gdx.app.postRunnable(() => mixVideoFrame())
        recorder.record(queue.take())
        t += frameLen
      }
      exportAudio()
      recorder.stop()
    } catch {
      case e: Exception =>
        throw new RuntimeException(e)
    }
  }

  private def exportAudio(): Unit = {
    val tracks: Array[Track] = timeline.getTracks.toArray
    val active: Array[Segment] = new Array[Segment](tracks.length)
    val mixBuf: Array[Float] = new Array[Float](VideoExportTask.AUDIO_FRAME_SIZE)

    var audioT: TimeAt = TimeAt.Zero
    while (audioT < timeline.getLength) {
      util.Arrays.fill(mixBuf, 0f)

      var i = 0
      while (i < tracks.length) {
        if (tracks(i).length != TimeAt.Zero) {
          val segment = tracks(i).get(audioT) match {
            case s: Segment => s
            case _: Gap => null
          }
          if (active(i) != segment) {
            if (segment != null) {
              tracks(i).syncAt(segment, audioT)
            }
            active(i) = segment
          }
          if (segment != null) {
            val product = tracks(i).frameAt(segment, audioT)
            product match {
              case af: Aud if af.samples != null =>
                val samples = af.samples
                val len = Math.min(samples.length, mixBuf.length)
                var si = 0
                while (si < len) {
                  mixBuf(si) += samples(si)
                  si += 1
                }
              case _ =>
            }
          }
        }
        i += 1
      }

      var j = 0
      while (j < mixBuf.length) {
        mixBuf(j) = Math.max(-1.0f, Math.min(1.0f, mixBuf(j)))
        j += 1
      }

      recorder.setTimestamp(audioT.value)
      recorder.recordSamples(FloatBuffer.wrap(mixBuf))
      audioT += VideoExportTask.AUDIO_FRAME_DURATION
    }
  }

  private def mixVideoFrame(): Unit = {
    fb.begin()

    batch.begin()
    batch.setProjectionMatrix(projMatrix)
    Gdx.gl.glClearColor(0, 0, 0, 1)
    Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)
    var i = frames.length() - 1
    while (i >= 0) {
      val product = frames.get(i)
      product match {
        case r: Renderable =>
          r.render(batch)
        case _ =>
      }
      i -= 1
    }
    batch.end()

    Gdx.gl.glReadPixels(0, 0, fb.getWidth, fb.getHeight, GL20.GL_RGBA, GL20.GL_UNSIGNED_BYTE, cvFrame.image(0))

    fb.end()
    cvFrame.timestamp = t.value
    try {
      queue.put(cvFrame)
    } catch {
      case e: InterruptedException =>
        throw new RuntimeException(e)
    }
  }
  override def close(): Unit = {
    Gdx.app.postRunnable(() => {
      fb.dispose()
      batch.dispose()
    })
    Project.closeResources(project)
    cvFrame.close()
    recorder.close()
  }
  override def getName: String = {
    ("视频导出：".in(Zh) | "Video Export: ".in(En)).str() + project.name
  }
}

object VideoExportTask {
  private val AUDIO_FRAME_SIZE = AudDecRes.FRAME_SIZE
  private val AUDIO_SAMPLE_RATE = 44100
  private val AUDIO_CHANNELS = 2
  private val AUDIO_FRAME_DURATION: Duration = (AUDIO_FRAME_SIZE.toLong * 1.seconds.value / AUDIO_SAMPLE_RATE / AUDIO_CHANNELS).micros
}
