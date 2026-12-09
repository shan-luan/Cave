package com.lomekwi.cave.pipeline.image

import com.badlogic.gdx.graphics.g2d.Batch

class BiRenderTest extends munit.FunSuite {

  private class RecordingRenderable(calls: StringBuilder, tag: Char) extends Renderable {
    var renderedAlpha: Float = -1f

    override def copy(): RecordingRenderable = super.clone().asInstanceOf[RecordingRenderable]

    override def withOpacity(opacity: Float): RecordingRenderable = super.withOpacity(opacity).asInstanceOf[RecordingRenderable]

    override def render(batch: Batch, alpha: Float): Unit = {
      renderedAlpha = alpha
      calls.append(tag)
    }
  }

  test("按保持顺序绘制两侧") {
    val calls = new StringBuilder
    val product = new BiRender(new RecordingRenderable(calls, 'a'), new RecordingRenderable(calls, 'b'))

    product.render(null)

    assertEquals(calls.toString, "ab")
  }

  test("空侧不参与绘制") {
    val calls = new StringBuilder
    val b = new RecordingRenderable(calls, 'b')
    val product = new BiRender(null, b)

    product.render(null)

    assertEquals(calls.toString, "b")

    val empty = new BiRender(null, null)
    empty.render(null)

    assertEquals(calls.toString, "b")
  }

  test("初始使用默认透明度") {
    val product = new BiRender(new RecordingRenderable(new StringBuilder, 'a'), new RecordingRenderable(new StringBuilder, 'b'))

    assertEqualsFloat(product.getOpacity, 1f, 0f)
  }

  test("渲染时把自身透明度乘入两侧") {
    val a = new RecordingRenderable(new StringBuilder, 'a')
    val b = new RecordingRenderable(new StringBuilder, 'b')
    val product = new BiRender(a, b).withOpacity(0.5f)

    product.render(null, 1f)

    assertEqualsFloat(a.renderedAlpha, 0.5f, 1e-6f)
    assertEqualsFloat(b.renderedAlpha, 0.5f, 1e-6f)
  }

  test("渲染时叠加外部 alpha") {
    val a = new RecordingRenderable(new StringBuilder, 'a')
    val product = new BiRender(a, null).withOpacity(0.5f)

    product.render(null, 0.5f)

    assertEqualsFloat(a.renderedAlpha, 0.25f, 1e-6f)
  }

  test("withOpacity 不修改原帧") {
    val product = new BiRender(new RecordingRenderable(new StringBuilder, 'a'), null)

    product.withOpacity(0.3f)

    assertEqualsFloat(product.getOpacity, 1f, 1e-6f)
  }
}
