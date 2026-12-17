package com.lomekwi.cave.ui.editpanel.filetree

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.ui.Tree
import com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop
import com.kotcrab.vis.ui.widget.VisLabel

import com.lomekwi.cave.app.App
import com.lomekwi.cave.util.MimeType

import java.io.File

import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*

class FileTreeNode(file: File, label: String = null) extends Tree.Node[FileTreeNode, File, VisLabel]() {
  private var childrenLoaded: Boolean = false

  setActor(if (label != null) new VisLabel(label) else new DraggableLabel(if (file != null) file.getName else ""))
  if (label != null) getActor.setColor(Color.GRAY)
  setValue(file)

  if (file != null && file.isDirectory) {
    Gdx.app.debug("FileTreeNode", ("创建目录节点: ".in(Zh) | "Creating directory node: ".in(En)).str() + file.getName)
    add(FileTreeNode.PLACEHOLDER_NODE)
  }

  if (file != null && file.isFile) {
    MimeType.detectMimeType(file) match {
      case Some(mimeType) if App.mediaFactory.isSupported(mimeType) =>
      case _ => getActor.setColor(Color.GRAY)
    }
  }

  override def setExpanded(expanded: Boolean): Unit = {
    super.setExpanded(expanded)

    if (expanded && !childrenLoaded) {
      Gdx.app.debug("FileTreeNode", ("展开目录，开始加载子节点: ".in(Zh) | "Expanding directory, starting to load children: ".in(En)).str() + getValue.getName)
      loadChildren()
      childrenLoaded = true
      Gdx.app.debug("FileTreeNode", ("子节点加载完成: ".in(Zh) | "Children loaded: ".in(En)).str() + getValue.getName)
    }
  }

  private def loadChildren(): Unit = {
    val file = getValue
    if (file != null && file.isDirectory) {
      getChildren.removeValue(FileTreeNode.PLACEHOLDER_NODE, true)

      val children = file.listFiles()
      if (children != null) {
        Gdx.app.debug("FileTreeNode", ("找到 ".in(Zh) | "Found ".in(En)).str() + children.length + (" 个子项".in(Zh) | " items".in(En)).str())
      }
      var added = false
      if (children != null) {
        for (child <- children.sortBy(_.getName)) {
          if (!child.getName.startsWith(".")) {
            val childNode = new FileTreeNode(child)
            add(childNode)
            added = true
          }
        }
      }
      if (!added) {
        add(FileTreeNode.emptyNode(("(空)".in(Zh) | "(empty)".in(En)).str()))
      }
    }
  }
  private class DraggableLabel(text: String) extends VisLabel(text) {
    App.root.dragAndDrop.addSource(new DragAndDrop.Source(this) {
      override def dragStart(event: InputEvent, x: Float, y: Float, pointer: Int): DragAndDrop.Payload = {
        val payload = new DragAndDrop.Payload()
        payload.setObject(getValue)

        payload.setDragActor(new VisLabel(getText.toString))
        payload
      }
      override def drag(event: InputEvent, x: Float, y: Float, pointer: Int): Unit = {
        super.drag(event, x, y, pointer)
      }
    })
  }
}

object FileTreeNode {
  private val PLACEHOLDER_NODE: FileTreeNode = new FileTreeNode(null)

  private def emptyNode(label: String): FileTreeNode = new FileTreeNode(null, label)
}
