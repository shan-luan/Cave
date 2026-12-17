package com.lomekwi.cave.pipeline.audio

import com.lomekwi.cave.app.AppAudioOut

class AudCrossfadeSourceTest extends munit.FunSuite {

  private def audProduct(fill: Float): Aud = {
    val f = new Aud(AppAudioOut.SAMPLE_RATE)
    f.samples = Some(Array.fill(Aud.SIZE)(fill))
    f
  }

  test("mix 用等功率权重混合采样") {
    val source = new AudCrossfadeSource(null, null)
    val a = audProduct(0.5f)
    val b = audProduct(-0.25f)

    val quarter = source.mix(0, a, b, 0.25f)
    val expected = 0.5f * math.cos(0.25f * math.Pi / 2).toFloat - 0.25f * math.sin(0.25f * math.Pi / 2).toFloat
    assertEqualsFloat(quarter.samples.get(0), expected, 1e-5f)
    assertEqualsFloat(quarter.samples.get(Aud.SIZE - 1), expected, 1e-5f)

    val half = source.mix(0, a, b, 0.5f)
    assertEqualsFloat(half.samples.get(0), (0.5f - 0.25f) * math.sqrt(2f).toFloat / 2f, 1e-5f)
  }
}
