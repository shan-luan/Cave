package com.lomekwi.cave.ui

import com.badlogic.gdx.utils.Array as GdxArray
import com.lzt841.editor.CodeEditor
import com.lzt841.editor.highlight.CodeHighlightSpan

class GlslCodeHighlighterTest extends munit.FunSuite {
  private val style = new CodeEditor.CodeEditorStyle()
  private val highlighter = new GlslCodeHighlighter()

  private def highlight(line: String, state: Int = 0): (Int, Vector[CodeHighlightSpan]) = {
    val spans = new GdxArray[CodeHighlightSpan]()
    val nextState = highlighter.highlightLine(line, state, style, spans, null)
    (nextState, (0 until spans.size).map(spans.get).toVector)
  }

  test("预处理器指令和数字") {
    val (state, spans) = highlight("#version 330 core")
    assertEquals(state, 0)
    assertEquals(spans.map(s => (s.start, s.end)), Vector((0, 8), (9, 12)))
    assert(spans(0).color eq style.annotationColor)
    assert(spans(1).color eq style.numberColor)
  }

  test("关键字与类型") {
    val (_, spans) = highlight("uniform vec4 tint;")
    assertEquals(spans.map(s => (s.start, s.end)), Vector((0, 7), (8, 12)))
    assert(spans(0).color eq style.keywordColor)
    assert(spans(1).color eq style.typeColor)
  }

  test("内置变量与字面量") {
    val (_, spans) = highlight("bool ok = true; gl_Position = vec4(1.0);")
    val colors = spans.map(_.color)
    assert(colors.contains(style.typeColor))
    assert(colors.contains(style.literalColor))
    assert(colors.contains(style.numberColor))
    assertEquals(spans.count(_.color eq style.literalColor), 2)
  }

  test("单行注释覆盖整行") {
    val (state, spans) = highlight("// uniform vec4 tint")
    assertEquals(state, 0)
    assertEquals(spans.size, 1)
    assertEquals((spans.head.start, spans.head.end), (0, 20))
    assert(spans.head.color eq style.commentColor)
  }

  test("跨行块注释保持状态") {
    val (state1, spans1) = highlight("/* hello")
    assertEquals(state1, 1)
    assertEquals(spans1.size, 1)
    assert(spans1.head.color eq style.commentColor)

    val (state2, spans2) = highlight("still */ uniform", state1)
    assertEquals(state2, 0)
    assertEquals(spans2.map(s => (s.start, s.end)), Vector((0, 8), (9, 16)))
    assert(spans2(0).color eq style.commentColor)
    assert(spans2(1).color eq style.keywordColor)
  }

  test("字符串与转义") {
    val (_, spans) = highlight("""const char* s = "a\"b";""")
    val stringSpan = spans.find(_.color eq style.stringColor)
    assert(stringSpan.isDefined)
    assertEquals((stringSpan.get.start, stringSpan.get.end), (16, 22))
  }

  test("整型与浮点数字面量") {
    val (_, spans) = highlight("int a = 0x1Fu; float b = 1.5e-2f;")
    val numberSpans = spans.filter(_.color eq style.numberColor)
    assertEquals(numberSpans.map(s => (s.start, s.end)), Vector((8, 13), (25, 32)))
  }
}
