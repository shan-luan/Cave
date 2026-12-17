package com.lomekwi.cave.app.copy

import com.google.common.eventbus.Subscribe
import com.lomekwi.cave.app.selection.SelectionChangedEvent
import com.lomekwi.cave.project.{Id, ProjectSession}

class CopyManager {
  var clipboard: Option[Copyable] = None
  private var latestSelection: Vector[Id] = Vector.empty
  private var selectionSession: Option[ProjectSession] = None

  /** 复制以"当前选中集"为单位。 */
  @Subscribe
  def onSelection(e: SelectionChangedEvent): Unit = {
    latestSelection = e.selectedIds
    selectionSession = Some(e.session)
  }

  @Subscribe
  def onCopyEvent(e: CopyEvent): Unit = {
    e.target match {
      case c: Copyable => clipboard = Some(c.copy())
      case _ =>
    }
  }

  def copy(): Unit = {
    selectionSession.foreach { session =>
      val segments = latestSelection.flatMap(id => session.timeline.segment(id))
      clipboard = Some(PasteTemplate.of(segments, session.timeline)(using session.idSource))
    }
  }

  def copy(copyable: Copyable): Unit = {
    clipboard = Some(copyable)
  }

  def clearClipboard(): Unit = {
    clipboard = None
  }

  def refreshClipboard(): Unit = {
    clipboard.foreach(c => clipboard = Some(c.copy()))
  }
}
