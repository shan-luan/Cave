package com.lomekwi.cave.resource.media

import com.lomekwi.cave.pipeline.audio.Aud
import com.lomekwi.cave.resource.decoder.DecRes
import com.lomekwi.cave.timeline.Duration
import com.lomekwi.cave.timeline.Duration.*
import com.lomekwi.cave.timeline.TimeAt

class DecoderPoolTest extends munit.FunSuite {

  private val host: MedRes = new MedRes("decoder-pool-test") {
    override protected def newDecoder(): DecRes[?] = new FakeDecRes(this)
    override protected def generateMetadata(metadataDecRes: DecRes[?]): Unit = {}
  }

  private class FakeDecRes(segment: MedRes) extends DecRes[Aud](segment) {
    var closed = false
    override def start(): Unit = initialized = true
    override def close(): Unit = closed = true
    override protected def configure(): Unit = {}
    override def grab() = null
    override def sync(time: TimeAt): Unit = {}
    override def get(time: TimeAt, frame: Aud): Unit = {}
    override def seek(time: TimeAt): Unit = {}
    override def codecName: String = "fake"
    override def codec: Int = 0
    override def lengthPerFrame: Duration = 1.micros
    override def getLengthInTime: Duration = 0.micros
  }

  private def newPool(weight: Double): DecoderPool =
    new DecoderPool(() => new FakeDecRes(host), weight)

  test("驱逐空闲项时只关闭空闲解码器") {
    val pool = newPool(0.1)
    val active = pool.acquire("active")
    val idle = pool.acquire("idle")
    val idleDec = idle.dec.asInstanceOf[FakeDecRes]
    idle.close()
    pool.idleEntries.foreach { case (_, pd) => pd.lastAccessNanos = 0L }
    pool.evictIdle()
    assert(idleDec.closed)
    assert(!active.dec.asInstanceOf[FakeDecRes].closed)
    val fresh = pool.acquire("idle")
    assert(fresh.dec.asInstanceOf[FakeDecRes] ne idleDec)
    active.close()
    fresh.close()
    pool.disposeAll()
  }
}
