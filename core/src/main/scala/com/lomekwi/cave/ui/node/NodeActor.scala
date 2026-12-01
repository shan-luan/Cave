package com.lomekwi.cave.ui.node

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.utils.DragListener
import com.kotcrab.vis.ui.widget.VisTable
import com.lomekwi.cave.app.App
import com.lomekwi.cave.pipeline.Node
import com.lomekwi.cave.ui.TextInputs
import com.lomekwi.cave.ui.widget.Card

import scala.collection.mutable

class NodeActor(node0: Node) extends Card(node0.name) {
  final val node: Node = node0
  private final val inTable: VisTable = new VisTable()
  private final val outTable: VisTable = new VisTable()
  private final val portActors: mutable.HashMap[Node.Port, PortActor] = mutable.HashMap.empty[Node.Port, PortActor]

  inTable.top().left()
  inTable.defaults().left()
  outTable.top().right()
  outTable.defaults().right()
  add(inTable).top().left()
  add(outTable).top().right().growX()

  for (in <- node.inPorts) {
    val editor: Actor = App.cardWidgetsRegistry.createEditor(in, null, node)
    val portActor = new InPortActor(in, editor.asInstanceOf[PortEditor & Actor])
    portActors.put(in, portActor)
    inTable.add(portActor).growX().row()
  }

  for (out <- node.outPorts) {
    val portActor = new OutPortActor(out)
    portActors.put(out, portActor)
    outTable.add(portActor).row()
  }

  /** 本卡片中承载指定端口的端口圆点，没有则返回 null。 */
  def getPortActor(port: Node.Port): PortActor = {
    portActors.getOrElse(port, null)
  }

  if (node.canRemove) {
    addCloseButton()
  }

  private final val dragPos: Vector2 = new Vector2()
  // 按下时鼠标在卡片本地坐标系中的位置，拖拽目标是鼠标回到这个偏移
  private var grabX: Float = 0f
  private var grabY: Float = 0f
  private var startX: Float = 0f
  private var startY: Float = 0f

  private final val dragListener: DragListener = new DragListener {
    setButton(Input.Buttons.LEFT)

    override def touchDown(event: InputEvent, x: Float, y: Float, pointer: Int, button: Int): Boolean = {
      // 在端口编辑器的文本框上拖拽是在选字，不该把节点一起拖走
      if (nodeEditorView == null || TextInputs.contains(event.getTarget) || !super.touchDown(event, x, y, pointer, button)) {
        false
      } else {
        grabX = x
        grabY = y
        startX = getX
        startY = getY
        true
      }
    }

    override def drag(event: InputEvent, x: Float, y: Float, pointer: Int): Unit = {
      applyDrag(x, y)
    }

    override def dragStop(event: InputEvent, x: Float, y: Float, pointer: Int): Unit = {
      if (getX != startX || getY != startY) {
        val view: NodeEditorView = nodeEditorView
        if (view != null) {
          view.setPosition(node, new Vector2(getX, getY))
        }
      }
    }
  }
  addListener(dragListener)

  /** 把卡片贴到鼠标下；x/y 是鼠标在卡片本地坐标系中的位置。 */
  private def applyDrag(x: Float, y: Float): Unit = {
    moveBy(x - grabX, y - grabY)
  }

  /** 拖拽中每帧重算鼠标位置，画布在拖拽期间平移缩放后卡片仍跟手。 */
  override def act(delta: Float): Unit = {
    super.act(delta)
    if (dragListener.isDragging && getStage != null) {
      dragPos.set(Gdx.input.getX.toFloat, Gdx.input.getY.toFloat)
      getStage.screenToStageCoordinates(dragPos)
      stageToLocalCoordinates(dragPos)
      applyDrag(dragPos.x, dragPos.y)
    }
  }

  override protected def close(): Unit = {
    val view: NodeEditorView = nodeEditorView
    if (view != null) {
      view.removeNode(node)
    }
    remove()
  }

  def nodeEditorView: NodeEditorView = {
    Option(getParent)
      .flatMap(parent => Option(parent.getParent))
      .flatMap(parent => Option(parent.getParent))
      .collect { case view: NodeEditorView => view }
      .orNull
  }
}
