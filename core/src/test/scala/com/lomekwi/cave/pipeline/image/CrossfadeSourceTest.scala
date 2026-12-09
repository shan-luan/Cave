package com.lomekwi.cave.pipeline.image

class CrossfadeSourceTest extends munit.FunSuite {

  test("在完全可见的 from 侧上淡入") {
    val source = new CrossfadeSource(null, null)
    val a = new Img()
    val b = new Img()

    val result = source.mix(0, a, b, 0.25f)

    assert(result.isInstanceOf[BiRender])
    assert(result.a eq a)
    assert(result.b ne b)
    assertEqualsFloat(a.getOpacity, 1f, 1e-6f)
    assertEqualsFloat(result.b.getOpacity, 0.25f, 1e-6f)
  }

  test("from 侧缺失时 mix 仍可用") {
    val source = new CrossfadeSource(null, null)
    val b = new Img()

    val result = source.mix(0, null, b, 0.5f)

    assert(result.a == null)
    assert(result.b ne b)
    assertEqualsFloat(b.getOpacity, 1f, 1e-6f)
    assertEqualsFloat(result.b.getOpacity, 0.5f, 1e-6f)
  }

  test("to 侧缺失时 mix 仍可用") {
    val source = new CrossfadeSource(null, null)
    val a = new Img()

    val result = source.mix(3, a, null, 0.5f)

    assert(result.a eq a)
    assert(result.b == null)
    assertEqualsFloat(a.getOpacity, 1f, 1e-6f)
  }

  test("每次 mix 产出新帧且不污染上游") {
    val source = new CrossfadeSource(null, null)
    val a1 = new Img()
    val b1 = new Img()
    val first = source.mix(0, a1, b1, 0.25f)

    val a2 = new Img()
    val b2 = new Img()
    val second = source.mix(0, a2, b2, 0.75f)

    assert(first ne second)
    assert(second.a eq a2)
    assertEqualsFloat(b1.getOpacity, 1f, 1e-6f)
    assertEqualsFloat(first.b.getOpacity, 0.25f, 1e-6f)
    assertEqualsFloat(second.b.getOpacity, 0.75f, 1e-6f)
  }
}
