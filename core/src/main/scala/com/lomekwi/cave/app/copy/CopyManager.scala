package com.lomekwi.cave.app.copy

import com.google.common.eventbus.Subscribe
import com.lomekwi.cave.app.selection.SegmentSetSelectedEvent

class CopyManager {
  var clipboard: Option[Copyable] = None
  private var latestCopyable: Option[Copyable] = None

  /** 复制以"当前选中集"为单位。 */
  @Subscribe
  def onSelection(e: SegmentSetSelectedEvent): Unit = {
    latestCopyable = Some(e.set)
  }

  @Subscribe
  def onCopyEvent(e: CopyEvent): Unit = {
    e.target match {
      case c: Copyable => clipboard = Some(c.copy())
      case _ =>
    }
  }

  def copy(): Unit = {
    latestCopyable.foreach(c => clipboard = Some(c.copy()))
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
