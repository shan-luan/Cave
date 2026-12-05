package com.lomekwi.cave.resource.decoder

import com.badlogic.gdx.Gdx
import com.lomekwi.cave.pipeline.Product
import com.lomekwi.cave.resource.Resource
import com.lomekwi.cave.resource.media.MedRes
import com.lomekwi.cave.timeline.Duration
import com.lomekwi.cave.timeline.Duration.*
import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*

import org.bytedeco.javacv.FFmpegFrameGrabber

/**
 * @tparam F 产生的帧类型
 */
abstract class DecRes[F <: Product] protected (protected val segment: MedRes) extends Resource {
  protected final lazy val grabber: FFmpegFrameGrabber = new FFmpegFrameGrabber(segment.path)
  @volatile var initialized: Boolean = false

  def start(): Unit = this.synchronized {
    if (!initialized) {
      if (segment.codecName != null) {
        grabber.setVideoCodecName(tryGetDecoder())
      }
      configure()
      grabber.start()
      initialized = true
      Gdx.app.debug("DecRes", this.toString + ("初始化".in(Zh) | "Initialize".in(En)).str())
    }
  }
  private def tryGetDecoder(): String = {
    null
  }
  protected def configure(): Unit
  def stop(): Unit = {
    if (!initialized) {
      throw new IllegalStateException("Not initialized")
    }
    grabber.stop()
  }
  override def close(): Unit = {
    if (initialized) {
      grabber.stop()
      grabber.close()
    }
  }
  def grab(): org.bytedeco.javacv.Frame

  /**
   * 同步到指定时间
   * @param time 局部时间
   */
  def sync(time: Duration): Unit

  /**
   * 解码指定时间的数据并更新到提供的帧对象中。
   * @param time  局部时间
   * @param product 要更新的帧对象
   */
  def get(time: Duration, product: F): Unit

  def seek(time: Duration): Unit
  protected def toValidTime(time: Duration): Duration = {
    time.max(0.micros).min(getLengthInTime)
  }
  protected def isTimeLegal(time: Duration): Boolean = {
    toValidTime(time) == time
  }
  def getLengthInTime: Duration = {
    if (!initialized) {
      throw new IllegalStateException("Not initialized")
    }
    Math.max(grabber.getLengthInTime, 0).micros
  }
  def getTimestamp: Duration = {
    if (!initialized) {
      throw new IllegalStateException("Not initialized")
    }
    grabber.getTimestamp.micros
  }
  def codecName: String

  def codec: Int

  def lengthPerFrame: Duration
  def getLastFrameTime: Duration = {
    getTimestamp - getTimestamp % lengthPerFrame
  }
}
