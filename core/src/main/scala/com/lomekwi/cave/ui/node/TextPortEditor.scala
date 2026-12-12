package com.lomekwi.cave.ui.node

import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener
import com.badlogic.gdx.utils.Align
import com.kotcrab.vis.ui.widget.VisLabel
import com.kotcrab.vis.ui.widget.VisTable
import com.kotcrab.vis.ui.widget.VisTextArea
import com.lomekwi.cave.app.App
import com.lomekwi.cave.pipeline.Node
import com.lomekwi.cave.pipeline.text.Text
import com.lomekwi.cave.timeline.Segment
import com.lomekwi.cave.playback.RefreshRequestEvent

import java.util.Objects

/**
 * [[Text]] 输入端口编辑 widget，[[VisTextArea]] 行。模型值保存在所属容器里，修改回写容器并刷新预览。
 */
final class TextPortEditor(port0: Node.InPort[?], segment: Segment) extends VisTable with PortEditor {
  override val port: Node.InPort[?] = port0
  override val label: VisLabel = new VisLabel(port.name)
  private val textArea: VisTextArea = {
    val defaultValue: String = currentDefault
    val area: VisTextArea = new VisTextArea(if (defaultValue == null) "" else defaultValue)
    // 撑高 prefHeight，否则 X2 皮肤下 linesShowing 为 0，文字不会绘制
    area.setPrefRows(3f)
    area.addListener(new ChangeListener {
      override def changed(event: ChangeListener.ChangeEvent, actor: Actor): Unit = {
        val newVal: String = area.getText
        val oldVal: String = currentDefault
        if (!Objects.equals(oldVal, newVal)) {
          setDefault(newVal)
        }
      }
    })
    area
  }
  {
    align(Align.topLeft)
    defaults().left()
    add(label).pad(2f).left().row()
    add(textArea).growX().pad(2f)
  }

  override def control: Actor = textArea

  private def currentSegment: Option[Segment] = {
    if (segment == null) {
      None
    } else {
      App.root.getFrontendSession.fold(Some(segment))(_.timeline.segment(segment.id))
    }
  }

  private def editorView: Option[NodeEditorView] = {
    var current: Actor = getParent
    while (current != null) {
      current match {
        case view: NodeEditorView => return Some(view)
        case _ => current = current.getParent
      }
    }
    None
  }

  private def currentDefault: String = currentSegment match {
    case Some(current) => current.defaultOf(port).asInstanceOf[Text].text
    case None => editorView match {
      case Some(view) => view.defaultOf(port).asInstanceOf[Text].text
      case None => port.defaultData.asInstanceOf[Text].text
    }
  }

  private def setDefault(v: String): Unit = {
    val current = currentSegment
    val c = App.root.getFrontendSession
    current match {
      case Some(seg) =>
        c.foreach { s =>
          s.updateSegment(seg.id)(_.setFilterDefault(port, Text(v)))
          s.bus.post(RefreshRequestEvent)
        }
      case None =>
        editorView.foreach(_.setDefault(port, Text(v)))
        c.foreach(_.bus.post(RefreshRequestEvent))
    }
  }
}
