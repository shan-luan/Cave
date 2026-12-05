package com.lomekwi.cave.ui.editpanel.tlarea

import com.badlogic.gdx.{Gdx, Input}
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.{Batch, BitmapFont}
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.scenes.scene2d.{InputEvent, InputListener}
import com.badlogic.gdx.scenes.scene2d.ui.Widget
import com.kotcrab.vis.ui.VisUI
import com.lomekwi.cave.app.App
import com.lomekwi.cave.timeline.{TimeAt, Duration}
import com.lomekwi.cave.timeline.Duration.*
import com.lomekwi.cave.util.niceScale

class TlRuler(private final val timelineView: TimelineView) extends Widget {
  private final val font: BitmapFont = VisUI.getSkin.getFont("default-font")
  private final val sb: java.lang.StringBuilder = new java.lang.StringBuilder(8)
  private final val pointer: Vector2 = new Vector2()

  /** 左键按下即进入播放头刷动会话。 */
  private var scrubbing: Boolean = false


  addListener(new InputListener {
    override def touchDown(event: InputEvent, x: Float, y: Float, pointer: Int, button: Int): Boolean = {
      if (button == Input.Buttons.LEFT) {
        timelineView.playhead.beginScrub()
        timelineView.clearSelection()
        timelineView.seekPlayheadAtX(x)
        scrubbing = true
        true
      } else {
        false
      }
    }
    override def touchDragged(event: InputEvent, x: Float, y: Float, pointer: Int): Unit = {
      timelineView.seekPlayheadAtX(x)
    }
    override def touchUp(event: InputEvent, x: Float, y: Float, pointer: Int, button: Int): Unit = {
      if (button == Input.Buttons.LEFT) {
        scrubbing = false
        timelineView.playhead.endScrub()
      }
    }
  })

  override def act(delta: Float): Unit = {
    super.act(delta)
    if (scrubbing) {
      pointer.set(Gdx.input.getX.toFloat, Gdx.input.getY.toFloat)
      getStage.screenToStageCoordinates(pointer)
      stageToLocalCoordinates(pointer)
      timelineView.seekPlayheadAtX(pointer.x)
    }
    if (App.shortcutManager.isActive(TimelineView.Actions.SEEK)) {
      pointer.set(Gdx.input.getX.toFloat, Gdx.input.getY.toFloat)
      getStage.screenToStageCoordinates(pointer)
      stageToLocalCoordinates(pointer)
      if (pointer.x >= 0 && pointer.x <= getWidth && pointer.y >= 0 && pointer.y <= getHeight) {
        timelineView.seekPlayheadAtX(pointer.x)
      }
    }
  }

  override def getPrefHeight: Float = {
    16
  }

  override def draw(batch: Batch, parentAlpha: Float): Unit = {
    super.draw(batch, parentAlpha)
    App.root.shapeDrawer.filledRectangle(getX, getY, getWidth, getHeight, Color.DARK_GRAY)

    val rawInterval = timelineView.view.durationTime * (TlRuler.PIXELS_PER_TICK / getWidth)
    val interval = niceScale(rawInterval.value).micros
    val start = timelineView.view.startTime.floorTo(interval)

    var t = start
    while (t < timelineView.view.startTime + timelineView.view.durationTime) {
      val x: Float = timelineView.absoluteTimeToX(t) + getX
      App.root.shapeDrawer.filledRectangle(x, getY, 1, getHeight, Color.WHITE)
      formatTime(t, interval)
      font.setColor(Color.WHITE)
      font.draw(batch, sb, x + 2, getY + getHeight - 2)
      t += interval
    }
  }

  private def formatTime(t: TimeAt, interval: Duration): Unit = {
    val sinceZero = t - TimeAt.Zero
    var seconds: Long = sinceZero / 1.seconds
    val minutes: Long = seconds / 60
    seconds = seconds % 60
    sb.setLength(0)
    if (minutes < 10) sb.append('0')
    sb.append(minutes).append(':')
    if (seconds < 10) sb.append('0')
    sb.append(seconds)
    if (interval < 1.seconds) {
      val cs: Long = (sinceZero % 1.seconds).value / 10000
      sb.append('.')
      if (cs < 10) sb.append('0')
      sb.append(cs)
    }
  }
}

object TlRuler {
  private val PIXELS_PER_TICK: Float = 200f
}
