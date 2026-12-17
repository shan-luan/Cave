package com.lomekwi.cave.ui.widget

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.Input
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.scenes.scene2d.{Actor, Group, InputEvent, InputListener}
import com.lomekwi.cave.app.App
import com.lomekwi.cave.app.selection.Selectable

import scala.collection.mutable
import scala.jdk.CollectionConverters.*

trait SelectableGroup { this: Group =>

  private final val selected: mutable.LinkedHashSet[Actor] = mutable.LinkedHashSet.empty
  private var marqueeDragging: Boolean = false
  private var marqueeStartX: Float = 0
  private var marqueeStartY: Float = 0
  private var marqueeEndX: Float = 0
  private var marqueeEndY: Float = 0
  private var marqueePressTarget: Actor = null

  addCaptureListener(new InputListener {
    override def touchDown(event: InputEvent, x: Float, y: Float, pointer: Int, button: Int): Boolean = {
      if (button != Input.Buttons.LEFT) {
        false
      } else if (isMarqueeModifierActive()) {
        marqueeDragging = true
        marqueeStartX = x
        marqueeStartY = y
        marqueeEndX = x
        marqueeEndY = y
        marqueePressTarget = directChild(event.getTarget).orNull
        true
      } else {
        directChild(event.getTarget) match {
          case Some(child) if isSelectableActor(child) =>
            clickActor(child, isAdditiveModifierActive())
          case Some(_) =>
          case None =>
            onEmptyClick(x, y)
        }
        false
      }
    }

    override def touchDragged(event: InputEvent, x: Float, y: Float, pointer: Int): Unit = {
      if (marqueeDragging) {
        marqueeEndX = x
        marqueeEndY = y
        event.stop()
      }
    }

    override def touchUp(event: InputEvent, x: Float, y: Float, pointer: Int, button: Int): Unit = {
      if (!marqueeDragging) return
      marqueeDragging = false
      event.stop()
      marqueeEndX = x
      marqueeEndY = y

      val minX: Float = Math.min(marqueeStartX, marqueeEndX)
      val maxX: Float = Math.max(marqueeStartX, marqueeEndX)
      val minY: Float = Math.min(marqueeStartY, marqueeEndY)
      val maxY: Float = Math.max(marqueeStartY, marqueeEndY)
      val target: Actor = marqueePressTarget
      marqueePressTarget = null

      if (maxX - minX < SelectableGroup.CLICK_SLOP && maxY - minY < SelectableGroup.CLICK_SLOP) {
        Option(target).foreach { t =>
          if (isSelectableActor(t)) {
            clickActor(t, true)
          }
        }
      } else if (maxX - minX < SelectableGroup.CLICK_SLOP || maxY - minY < SelectableGroup.CLICK_SLOP) {
        ()
      } else {
        finishMarquee(minX, minY, maxX, maxY)
      }
    }
  })

  def isMarqueeActive: Boolean = marqueeDragging

  def selectedActors: Seq[Actor] = selected.toSeq

  protected def selectableChildren: Seq[Actor] = getChildren.asScala.toSeq.filter(isSelectableActor)

  protected def isSelectableActor(actor: Actor): Boolean = actor.isInstanceOf[Selectable]

  protected def isSelectedActor(actor: Actor): Boolean = selected.contains(actor)

  protected def applySelected(actor: Actor, selected: Boolean): Unit = actor match {
    case s: Selectable => if (s.isSelected != selected) s.setSelected(selected)
    case _ =>
  }

  protected def replaceSelection(actors: Iterable[Actor]): Unit = {
    val next: mutable.LinkedHashSet[Actor] = mutable.LinkedHashSet.from(actors.filter(isSelectableActor))
    val previous: Seq[Actor] = selected.toSeq
    if (previous != next.toSeq) {
      for (actor <- previous if !next.contains(actor)) {
        applySelected(actor, false)
      }
      for (actor <- next if !selected.contains(actor)) {
        applySelected(actor, true)
      }
      selected.clear()
      selected ++= next
      onSelectionChanged()
    }
  }

  protected def addToSelection(actors: Iterable[Actor]): Unit = {
    var changed = false
    for (actor <- actors if isSelectableActor(actor) && !selected.contains(actor)) {
      applySelected(actor, true)
      selected.add(actor)
      changed = true
    }
    if (changed) onSelectionChanged()
  }

  protected def removeFromSelection(actors: Iterable[Actor]): Unit = {
    var changed = false
    for (actor <- actors) {
      if (selected.remove(actor)) {
        applySelected(actor, false)
        changed = true
      }
    }
    if (changed) onSelectionChanged()
  }

  def clearSelection(): Unit = replaceSelection(Seq.empty)

  protected def onSelectionChanged(): Unit = ()

  protected def selectionMembers(actor: Actor): Seq[Actor] = Seq(actor)

  protected def clickActor(actor: Actor, additive: Boolean): Unit = {
    val members: Seq[Actor] = selectionMembers(actor)
    if (additive) {
      if (members.exists(isSelectedActor)) {
        removeFromSelection(members)
      } else {
        addToSelection(members)
      }
    } else if (!isSelectedActor(actor)) {
      replaceSelection(members)
    }
  }

  protected def onEmptyClick(x: Float, y: Float): Unit = clearSelection()

  protected def isMarqueeModifierActive(): Boolean = Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT)

  protected def isAdditiveModifierActive(): Boolean = isMarqueeModifierActive()

  protected def marqueeActors(minX: Float, minY: Float, maxX: Float, maxY: Float): Seq[Actor] = {
    selectableChildren.filter { child =>
      val x: Float = child.getX
      val y: Float = child.getY
      x < maxX && x + child.getWidth > minX && y < maxY && y + child.getHeight > minY
    }
  }

  protected def finishMarquee(minX: Float, minY: Float, maxX: Float, maxY: Float): Unit = {
    val actors: Seq[Actor] = marqueeActors(minX, minY, maxX, maxY)
    if (actors.nonEmpty) {
      replaceSelection(actors)
    }
  }

  protected def updateMarquee(x: Float, y: Float): Unit = {
    if (marqueeDragging) {
      marqueeEndX = x
      marqueeEndY = y
    }
  }

  protected def drawMarquee(): Unit = {
    if (marqueeDragging) {
      val x: Float = Math.min(marqueeStartX, marqueeEndX)
      val y: Float = Math.min(marqueeStartY, marqueeEndY)
      val w: Float = Math.abs(marqueeEndX - marqueeStartX)
      val h: Float = Math.abs(marqueeEndY - marqueeStartY)
      val drawer = App.root.shapeDrawer
      drawer.filledRectangle(x, y, w, h, new Color(1, 1, 1, 0.3f))
      drawer.rectangle(x, y, w, h, Color.WHITE)
    }
  }

  private def directChild(actor: Actor): Option[Actor] = {
    if (actor == null || (actor eq this)) {
      return None
    }
    var current: Actor = actor
    while (current != null && (current.getParent ne this)) {
      current = current.getParent
    }
    Option(current)
  }
}

object SelectableGroup {
  private val CLICK_SLOP: Float = 2f
}
