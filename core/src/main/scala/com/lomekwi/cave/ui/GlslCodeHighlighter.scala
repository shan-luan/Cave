package com.lomekwi.cave.ui

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.utils.Array as GdxArray
import com.lzt841.editor.CodeEditor
import com.lzt841.editor.highlight.*

class GlslCodeHighlighter extends AbstractIncrementalHighlighter {
  import GlslCodeHighlighter.*

  override def highlightLine(
      line: CharSequence,
      startState: Int,
      style: CodeEditor.CodeEditorStyle,
      spans: GdxArray[CodeHighlightSpan],
      bracketIgnoreSpans: GdxArray[CodeBracketIgnoreSpan]
  ): Int = {
    val wantSpans = spans != null && style != null
    var inBlockComment = startState == StateBlockComment
    var index = 0
    val length = line.length
    var atLineStart = true

    while (index < length) {
      if (inBlockComment) {
        val end = indexOf(line, "*/", index)
        if (end < 0) {
          if (wantSpans) addSpan(spans, index, length, style.commentColor)
          addIgnoreSpan(bracketIgnoreSpans, index, length)
          return StateBlockComment
        }
        if (wantSpans) addSpan(spans, index, end + 2, style.commentColor)
        addIgnoreSpan(bracketIgnoreSpans, index, end + 2)
        index = end + 2
        inBlockComment = false
      } else {
        val c = line.charAt(index)
        var handled = false

        if (atLineStart) {
          if (c == ' ' || c == '\t') {
            index += 1
            handled = true
          } else {
            atLineStart = false
            if (c == '#') {
              var end = index + 1
              while (end < length && (line.charAt(end) == ' ' || line.charAt(end) == '\t')) end += 1
              val directiveStart = end
              while (end < length && isIdentifierPart(line.charAt(end))) end += 1
              val spanEnd = if (end > directiveStart) end else index + 1
              if (wantSpans) addSpan(spans, index, spanEnd, style.annotationColor)
              index = spanEnd
              handled = true
            }
          }
        }

        if (!handled) {
          if (c == '/' && index + 1 < length && line.charAt(index + 1) == '/') {
            if (wantSpans) addSpan(spans, index, length, style.commentColor)
            addIgnoreSpan(bracketIgnoreSpans, index, length)
            return 0
          } else if (c == '/' && index + 1 < length && line.charAt(index + 1) == '*') {
            val end = indexOf(line, "*/", index + 2)
            if (end < 0) {
              if (wantSpans) addSpan(spans, index, length, style.commentColor)
              addIgnoreSpan(bracketIgnoreSpans, index, length)
              return StateBlockComment
            }
            if (wantSpans) addSpan(spans, index, end + 2, style.commentColor)
            addIgnoreSpan(bracketIgnoreSpans, index, end + 2)
            index = end + 2
          } else if (c == '"' || c == '\'') {
            val end = readString(line, index, c)
            if (wantSpans) addSpan(spans, index, end, style.stringColor)
            addIgnoreSpan(bracketIgnoreSpans, index, end)
            index = end
          } else if (isNumberStart(line, index)) {
            val end = readNumber(line, index)
            if (wantSpans) addSpan(spans, index, end, style.numberColor)
            index = end
          } else if (isIdentifierStart(c)) {
            val end = readIdentifier(line, index)
            if (wantSpans) addSpan(spans, index, end, colorForWord(line, index, end, style))
            index = end
          } else {
            index += 1
          }
        }
      }
    }

    if (inBlockComment) StateBlockComment else 0
  }
}

object GlslCodeHighlighter {
  private val StateBlockComment: Int = 1

  private val Keywords: Set[String] = Set(
    "attribute", "const", "uniform", "varying", "buffer", "shared",
    "coherent", "volatile", "restrict", "readonly", "writeonly",
    "layout", "centroid", "flat", "smooth", "noperspective", "patch", "sample",
    "break", "continue", "do", "for", "while", "switch", "case", "default",
    "if", "else", "subroutine", "in", "out", "inout",
    "discard", "return", "invariant", "precise",
    "lowp", "mediump", "highp", "precision", "struct"
  )

  private val Types: Set[String] = {
    val vectorTypes = Seq("vec", "dvec", "bvec", "ivec", "uvec").flatMap { prefix =>
      Seq("2", "3", "4").map(suffix => prefix + suffix)
    }
    val matrixTypes = Seq("mat", "dmat").flatMap { prefix =>
      val shortForms = Seq("2", "3", "4").map(suffix => prefix + suffix)
      val fullForms = for {
        columns <- 2 to 4
        rows <- 2 to 4
      } yield prefix + columns + "x" + rows
      shortForms ++ fullForms
    }
    val samplerSuffixes = Seq(
      "1D", "2D", "3D", "Cube", "2DRect", "1DArray", "2DArray", "CubeArray",
      "Buffer", "2DMS", "2DMSArray"
    )
    val samplerTypes = Seq("", "i", "u").flatMap { prefix =>
      samplerSuffixes.map(suffix => prefix + "sampler" + suffix)
    } ++ Seq(
      "sampler1DShadow", "sampler2DShadow", "samplerCubeShadow",
      "sampler2DRectShadow", "sampler1DArrayShadow", "sampler2DArrayShadow",
      "samplerCubeArrayShadow", "sampler3DRect"
    )
    val imageTypes = Seq("", "i", "u").flatMap { prefix =>
      samplerSuffixes.map(suffix => prefix + "image" + suffix)
    }
    Set(
      "void", "bool", "int", "uint", "float", "double", "atomic_uint"
    ) ++ vectorTypes ++ matrixTypes ++ samplerTypes ++ imageTypes
  }

  private val Literals: Set[String] = Set("true", "false")

  private def isIdentifierStart(c: Char): Boolean = Character.isLetter(c) || c == '_'

  private def isIdentifierPart(c: Char): Boolean = Character.isLetterOrDigit(c) || c == '_'

  private def startsWith(text: CharSequence, prefix: String, offset: Int): Boolean = {
    val length = prefix.length
    if (offset < 0 || offset + length > text.length) {
      false
    } else {
      var i = 0
      while (i < length) {
        if (text.charAt(offset + i) != prefix.charAt(i)) return false
        i += 1
      }
      true
    }
  }

  private def indexOf(text: CharSequence, needle: String, from: Int): Int = {
    val limit = text.length - needle.length
    var i = Math.max(0, from)
    while (i <= limit) {
      if (startsWith(text, needle, i)) return i
      i += 1
    }
    -1
  }

  private def addSpan(
      spans: GdxArray[CodeHighlightSpan],
      start: Int,
      end: Int,
      color: Color
  ): Unit = {
    if (spans != null && color != null && end > start) {
      spans.add(new CodeHighlightSpan(start, end, color))
    }
  }

  private def addIgnoreSpan(
      spans: GdxArray[CodeBracketIgnoreSpan],
      start: Int,
      end: Int
  ): Unit = {
    if (spans != null && end > start) {
      spans.add(new CodeBracketIgnoreSpan(start, end))
    }
  }

  private def readString(line: CharSequence, start: Int, quote: Char): Int = {
    var escaped = false
    var index = start + 1
    val length = line.length
    while (index < length) {
      val c = line.charAt(index)
      if (escaped) {
        escaped = false
      } else if (c == '\\') {
        escaped = true
      } else if (c == quote) {
        return index + 1
      }
      index += 1
    }
    length
  }

  private def readIdentifier(line: CharSequence, start: Int): Int = {
    var index = start
    val length = line.length
    while (index < length && isIdentifierPart(line.charAt(index))) index += 1
    index
  }

  private def isNumberStart(line: CharSequence, index: Int): Boolean = {
    if (index < 0 || index >= line.length) {
      false
    } else {
      val c = line.charAt(index)
      if (Character.isDigit(c)) {
        true
      } else {
        c == '.' && index + 1 < line.length && Character.isDigit(line.charAt(index + 1))
      }
    }
  }

  private def readNumber(line: CharSequence, start: Int): Int = {
    var index = start
    val length = line.length
    if (index < length && line.charAt(index) == '.') {
      index += 1
      while (index < length && (Character.isDigit(line.charAt(index)) || line.charAt(index) == '_')) index += 1
    } else if (
      index + 1 < length &&
      line.charAt(index) == '0' &&
      (line.charAt(index + 1) == 'x' || line.charAt(index + 1) == 'X')
    ) {
      index += 2
      var scanning = true
      while (index < length && scanning) {
        val c = line.charAt(index)
        if (Character.digit(c, 16) >= 0 || c == '_' || c == '.' || c == 'p' || c == 'P') {
          index += 1
        } else {
          scanning = false
        }
      }
    } else {
      while (index < length && (Character.isDigit(line.charAt(index)) || line.charAt(index) == '_')) index += 1
      if (index < length && line.charAt(index) == '.') {
        index += 1
        while (index < length && (Character.isDigit(line.charAt(index)) || line.charAt(index) == '_')) index += 1
      }
      if (index < length && (line.charAt(index) == 'e' || line.charAt(index) == 'E')) {
        var exponent = index + 1
        if (exponent < length && (line.charAt(exponent) == '+' || line.charAt(exponent) == '-')) exponent += 1
        val digitsStart = exponent
        while (exponent < length && (Character.isDigit(line.charAt(exponent)) || line.charAt(exponent) == '_')) {
          exponent += 1
        }
        if (exponent > digitsStart) index = exponent
      }
    }
    consumeNumberSuffix(line, index)
  }

  private def consumeNumberSuffix(line: CharSequence, start: Int): Int = {
    var index = start
    val length = line.length
    while (index < length && Character.isLetter(line.charAt(index))) index += 1
    index
  }

  private def colorForWord(
      line: CharSequence,
      start: Int,
      end: Int,
      style: CodeEditor.CodeEditorStyle
  ): Color = {
    val token = line.subSequence(start, end).toString
    if (Keywords.contains(token)) {
      style.keywordColor
    } else if (Types.contains(token)) {
      style.typeColor
    } else if (Literals.contains(token)) {
      style.literalColor
    } else if (token.startsWith("gl_")) {
      style.literalColor
    } else {
      null
    }
  }
}
