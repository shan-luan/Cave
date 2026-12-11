package com.lomekwi.cave.ui.editpanel.inspector

import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*

import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import com.google.common.eventbus.Subscribe
import com.lomekwi.cave.app.App
import com.lomekwi.cave.app.selection.{SegmentSet, SegmentSetSelectedEvent}
import com.kotcrab.vis.ui.widget.MenuItem
import com.kotcrab.vis.ui.widget.PopupMenu
import com.kotcrab.vis.ui.widget.VisLabel
import com.kotcrab.vis.ui.widget.VisScrollPane
import com.kotcrab.vis.ui.widget.VisTable
import com.kotcrab.vis.ui.widget.VisTextButton
import com.lomekwi.cave.pipeline.Filter
import com.lomekwi.cave.pipeline.Node
import com.lomekwi.cave.timeline.{TimeAt, Segment}
import com.lomekwi.cave.project.{Id, UndoManager}


import scala.collection.mutable
import scala.compiletime.uninitialized


class Inspector extends VisTable {
  private final val content: VisTable = new VisTable()
  private var currentSegment: Option[Id] = None
  private var currentSet: SegmentSet = uninitialized

  {
    val scrollPane = new VisScrollPane(content)
    add(scrollPane).grow()
    showEmpty()
  }

  @Subscribe
  def onSelectionChanged(e: SegmentSetSelectedEvent): Unit = {
    val count = e.selectedCount
    if (count == 0) {
      showEmpty()
    } else if (count == 1) {
      showInfo(e.set.head)
    } else {
      showMultiInfo(e.set)
    }
  }

  private def rebuildContent(): Unit = {
    if (currentSet != null) {
      showMultiInfo(currentSet)
    } else {
      currentSegment.foreach(showInfo)
    }
  }

  private def showEmpty(): Unit = {
    currentSegment = None
    currentSet = null
    content.clear()
    content.setFillParent(true)
    content.add(new VisLabel(("未选择源".in(Zh) | "No source selected".in(En)).str())).expand().center()
  }

  private def showMultiInfo(set: SegmentSet): Unit = {
    currentSegment = None
    currentSet = set
    content.clear()
    content.setFillParent(false)
    content.top()
    val ids: mutable.ArrayBuffer[Id] = mutable.ArrayBuffer.from(set)
    sortByPlacement(ids)
    var first = true
    for (id <- ids) {
      val segment = resolve(id)
      if (segment != null) {
        if (!first) {
          content.row()
        }
        first = false
        appendSegmentInfo(segment)
      }
    }
  }

  private def showInfo(id: Id): Unit = {
    val segment = resolve(id)
    if (segment != null) {
      currentSegment = Some(id)
      currentSet = null
      content.clear()
      content.setFillParent(false)
      content.top()
      appendSegmentInfo(segment)
    }
  }

  private def resolve(id: Id): Segment = {
    val context = App.root.getFrontendSession
    if (context == null) null else context.timeline.segment(id).orNull
  }

  /** 按所在轨道、再按时间轴起点排序，让列表顺序与时间线一致。 */
  private def sortByPlacement(ids: mutable.ArrayBuffer[Id]): Unit = {
    val context = App.root.getFrontendSession
    if (context == null) return
    val timeline = context.timeline
    ids.sortInPlaceWith((a: Id, b: Id) => {
      val ta = timeline.findTrackOf(a)
      val tb = timeline.findTrackOf(b)
      val ia = ta.map(_.index).getOrElse(Integer.MAX_VALUE)
      val ib = tb.map(_.index).getOrElse(Integer.MAX_VALUE)
      val c = Integer.compare(ia, ib)
      if (c != 0) {
        c < 0
      } else {
        val ra = ta.map(_.interval(a).lo).getOrElse(TimeAt.Inf)
        val rb = tb.map(_.interval(b).lo).getOrElse(TimeAt.Inf)
        ra < rb
      }
    })
  }

  private def appendSegmentInfo(segment: Segment): Unit = {
    content.add(new SourceActor(segment.id)).growX().pad(4).row()
    for (filter <- segment.filters) {
      val actor = new FilterActor(segment.id, filter)
      actor.setRebuildCallback(() => rebuildContent())
      content.add(actor).growX().pad(4).row()
    }
    val addBtn = new VisTextButton(("+添加滤镜".in(Zh) | "+ Add Filter".in(En)).str())
    val filterMenu = new PopupMenu()
    val compatibleCount = App.nodeRegistry.getCompatibleCount(segment)
    val c = App.root.getFrontendSession
    if (c != null) {
      for (fi <- 0 until compatibleCount) {
        val idx = fi
        App.nodeRegistry.compatibleNameOf(segment, idx).foreach { name =>
          filterMenu.addItem(new MenuItem(name, (event: ChangeListener.ChangeEvent, actor: com.badlogic.gdx.scenes.scene2d.Actor) => {
            App.nodeRegistry.createCompatible(segment, idx)(using c.idSource).foreach { (created: Node) =>
              c.updateSegment(segment.id)(_.addFilter(created.asInstanceOf[Filter[?]])(using c.idSource))
              rebuildContent()
            }
          }))
        }
      }
    }
    addBtn.addListener(new ChangeListener {
      override def changed(event: ChangeListener.ChangeEvent, actor: com.badlogic.gdx.scenes.scene2d.Actor): Unit = {
        filterMenu.showMenu(getStage, addBtn)
      }
    })
    content.add(addBtn).pad(4).left()
  }
}
