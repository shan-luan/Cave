package com.lomekwi.cave.pipeline.image

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.scenes.scene2d.Actor

class BiRenderProductTest extends munit.FunSuite {

  private class RecordingRenderable(calls: StringBuilder, tag: Char) extends Renderable {
    var renderedOpacity: Float = -1f

    override def render(batch: Batch): Unit = {
      renderedOpacity = opacity
      calls.append(tag)
    }

    override protected def createActor(): Actor = null
  }

  test("按保持顺序绘制两侧") {
    val calls = new StringBuilder
    val product = new BiRenderProduct(new RecordingRenderable(calls, 'a'), new RecordingRenderable(calls, 'b'))

    product.render(null)

    assertEquals(calls.toString, "ab")
  }

  test("空侧不参与绘制") {
    val calls = new StringBuilder
    val b = new RecordingRenderable(calls, 'b')
    val product = new BiRenderProduct(null, b)

    product.render(null)

    assertEquals(calls.toString, "b")

    val empty = new BiRenderProduct(null, null)
    empty.render(null)

    assertEquals(calls.toString, "b")
  }

  test("初始使用默认透明度") {
    val product = new BiRenderProduct(new RecordingRenderable(new StringBuilder, 'a'), new RecordingRenderable(new StringBuilder, 'b'))

    assertEqualsFloat(product.opacity, 1f, 0f)
  }

  test("渲染时把自身透明度乘入两侧并恢复") {
    val a = new RecordingRenderable(new StringBuilder, 'a')
    val b = new RecordingRenderable(new StringBuilder, 'b')
    val product = new BiRenderProduct(a, b)
    product.opacity = 0.5f
    a.opacity = 0.4f

    product.render(null)

    assertEqualsFloat(a.renderedOpacity, 0.2f, 1e-6f)
    assertEqualsFloat(b.renderedOpacity, 0.5f, 1e-6f)
    assertEqualsFloat(a.opacity, 0.4f, 1e-6f)
    assertEqualsFloat(b.opacity, 1f, 1e-6f)
  }
}
