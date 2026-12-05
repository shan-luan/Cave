package com.lomekwi.cave.pipeline.text

import com.badlogic.gdx.graphics.Color.WHITE

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.GlyphLayout
import com.badlogic.gdx.math.Matrix4
import com.badlogic.gdx.scenes.scene2d.Actor
import com.lomekwi.cave.pipeline.Product
import com.lomekwi.cave.pipeline.image.Transform
import com.lomekwi.cave.pipeline.image.Transformable
import com.lomekwi.cave.ui.editpanel.previewarea.TransActor

import scala.compiletime.uninitialized
import scala.jdk.CollectionConverters.*

class Text(private final val text: String, private final val font: BitmapFont) extends Product with Transformable {
  private final val layout: GlyphLayout = new GlyphLayout()
  override var transform: Transform = uninitialized
  private final val tmpMatrix: Matrix4 = new Matrix4()
  private var laidOut: Boolean = false
  private var glyphsMissing: Boolean = false
  private var cachedWidth: Float = 0f
  private var cachedHeight: Float = 0f
  private var cachedCenterY: Float = 0f

  override protected def createActor(): Actor = new TransActor(this)

  override def baseWidth: Float = {
    ensureLayout()
    cachedWidth
  }

  override def baseHeight: Float = {
    ensureLayout()
    cachedHeight
  }

  def setText(text: CharSequence): Text = {
    val s = if (text == null) null else text.toString
    if (s == this.text) this else new Text(s, font)
  }

  def setFont(font: BitmapFont): Text = {
    if (font eq this.font) this else new Text(this.text, font)
  }

  def getText: String = text

  def getFont: BitmapFont = font

  override def render(batch: Batch): Unit = {
    ensureLayout()
    if (font != null && text != null && !glyphsMissing) {
      val t = transform
      val scaleX = if (t.flipX) -1f else 1f
      val scaleY = if (t.flipY) -1f else 1f
      val w = cachedWidth
      val h = cachedHeight

      val saved = new Matrix4(batch.getTransformMatrix)
      val sx = scaleX * t.getScaleX
      val sy = scaleY * t.getScaleY
      tmpMatrix.set(saved)
      tmpMatrix.translate(t.getX + w * sx / 2, t.getY + h * sy / 2, 0)
      tmpMatrix.rotate(0, 0, 1, t.getRotation)
      tmpMatrix.scale(sx, sy, 1)
      batch.setTransformMatrix(tmpMatrix)
      font.setColor(1f, 1f, 1f, opacity)
      try {
        font.draw(batch, layout, -w / 2, -cachedCenterY)
      } catch {
        case _: NullPointerException =>
          glyphsMissing = true
      }
      batch.setTransformMatrix(saved)
    }
  }

  private def ensureLayout(): Unit = {
    if (!laidOut) {
      rebuildLayout()
      laidOut = true
    }
  }

  private def rebuildLayout(): Unit = {
    val f = font
    if (f == null || text == null || hasMissingGlyph(f, text)) {
      glyphsMissing = true
      cachedWidth = 0
      cachedHeight = 0
      cachedCenterY = 0
    } else {
      font.setColor(WHITE)
      layout.setText(f, text)
      glyphsMissing = false
      cachedWidth = layout.width

      var minBottom = Float.MaxValue
      var maxTop = -Float.MaxValue
      for (run <- layout.runs.asScala) {
        for (glyph <- run.glyphs.asScala) {
          val bottom = run.y + glyph.yoffset
          val top = bottom + glyph.height
          if (bottom < minBottom) minBottom = bottom
          if (top > maxTop) maxTop = top
        }
      }
      if (minBottom > maxTop) {
        cachedHeight = layout.height
        cachedCenterY = font.getAscent
      } else {
        cachedHeight = maxTop - minBottom
        cachedCenterY = font.getAscent + (maxTop + minBottom) / 2f
      }
    }
  }

  /** 文本中含有字体缺少字形的非空白字符。 */
  private def hasMissingGlyph(f: BitmapFont, t: String): Boolean = {
    var i = 0
    var missing = false
    while (i < t.length() && !missing) {
      val c = t.charAt(i)
      if (!(c == ' ' || c == '\n' || c == '\r' || c == '\t')) {
        missing = f.getData.getGlyph(c) == null
      }
      i += 1
    }
    missing
  }
}
