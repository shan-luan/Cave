package com.lomekwi.cave.ui.node

import com.badlogic.gdx.{Gdx, Input}
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.scenes.scene2d.*
import com.lomekwi.cave.pipeline.Node
import com.lomekwi.cave.ui.Colors
import space.earlygrey.shapedrawer.ShapeDrawer

import scala.compiletime.uninitialized
import scala.jdk.CollectionConverters.*

/**
 * 端口圆点。
 */
trait PortActor extends Actor with PortHolder {
  private final val anchorTmp: Vector2 = new Vector2()
  private final val peerTmp: Vector2 = new Vector2()
  private final val cursor: Vector2 = new Vector2()
  private final val dragPos: Vector2 = new Vector2()
  private var dragging: Boolean = false
  private[node] var detached: Boolean = false
  private var pendingPeer: Option[PortActor] = None

  /**
   * 圆点在绘制坐标系中的位置。
   */
  def getAnchor(out: Vector2): Vector2

  addListener(new InputListener {
    override def touchDown(event: InputEvent, x: Float, y: Float, pointer: Int, button: Int): Boolean = {
      if (button != Input.Buttons.LEFT || !isDotAt(x, y)) {
        false
      } else {
        event.stop()
        dragging = true
        detached = false
        pendingPeer = None
        setCursor(event.getStageX, event.getStageY)
        true
      }
    }

    override def touchDragged(event: InputEvent, x: Float, y: Float, pointer: Int): Unit = {
      if (dragging) {
        if (!detached) {
          detached = true
          pendingPeer = detachForDrag()
        }
        setCursor(event.getStageX, event.getStageY)
      }
    }

    override def touchUp(event: InputEvent, x: Float, y: Float, pointer: Int, button: Int): Unit = {
      if (dragging) {
        dragging = false
        if (detached) {
          detached = false
          dropLink(event.getStageX, event.getStageY)
        }
      }
    }
  })

  /**
   * 连线拖拽开始后每帧重算鼠标位置。
   */
  override def act(delta: Float): Unit = {
    super.act(delta)
    if (detached && getStage != null) {
      dragPos.set(Gdx.input.getX.toFloat, Gdx.input.getY.toFloat)
      getStage.screenToStageCoordinates(dragPos)
      setCursor(dragPos.x, dragPos.y)
    }
  }

  override def hit(x: Float, y: Float, touchable: Boolean): Actor = {
    if (touchable && (getTouchable eq Touchable.disabled)) {
      null
    } else if (isDotAt(x, y)) {
      this
    } else {
      super.hit(x, y, touchable)
    }
  }

  protected def drawDot(drawer: ShapeDrawer): Unit = {
    getAnchor(anchorTmp)
    drawer.filledCircle(anchorTmp.x, anchorTmp.y, PortActor.DOT_RADIUS, Color.WHITE)
  }

  /** 绘制拖拽中的临时连线。 */
  protected def drawPendingLink(drawer: ShapeDrawer): Unit = {
    if (detached) {
      pendingPeer match {
        case Some(peer) =>
          val dir: Float = dirOf(peer.port)
          drawCurve(drawer, peerAnchor(peer, anchorTmp), dir, cursor, -dir, Colors.ACCENT_LIGHT)
        case None =>
          val dir: Float = dirOf(port)
          drawCurve(drawer, getAnchor(anchorTmp), dir, cursor, -dir, Colors.ACCENT_LIGHT)
      }
    }
  }

  /**
   * 开始拖拽连线时返回端口上已有连接另一端的圆点，连接本身保留到松手再改图。
   */
  protected def detachForDrag(): Option[PortActor] = None

  /** 绘制从自身圆点到另一个端口圆点的连线。 */
  protected def drawLink(drawer: ShapeDrawer, peer: PortActor): Unit = {
    getAnchor(anchorTmp)
    drawCurve(drawer, anchorTmp, dirOf(port), peerAnchor(peer, peerTmp), dirOf(peer.port), Colors.ACCENT)
  }

  /** 出口向右引出，入口向左引出。 */
  private def dirOf(p: Node.Port): Float = p match {
    case _: Node.OutPort[?] => 1f
    case _: Node.InPort[?] => -1f
  }

  /** 另一个端口圆点的 anchor，折算到当前绘制坐标系。 */
  private def peerAnchor(peer: PortActor, out: Vector2): Vector2 = {
    peer.getAnchor(out)
    peer.getParent.localToStageCoordinates(out)
    toDrawingFrame(out)
  }

  /** 绘制从 start 到 end 的三次贝塞尔曲线，两端沿各自方向水平引出。 */
  private def drawCurve(drawer: ShapeDrawer, start: Vector2, startDir: Float, end: Vector2, endDir: Float, color: Color): Unit = {
    val ctrl: Float = Math.max(PortActor.MIN_CTRL_OFFSET, Math.abs(end.x - start.x) * 0.5f)
    val ctrlStartX: Float = start.x + ctrl * startDir
    val ctrlEndX: Float = end.x + ctrl * endDir
    var prevX: Float = start.x
    var prevY: Float = start.y
    var i: Int = 1
    while (i <= PortActor.CURVE_SEGMENTS) {
      val t: Float = i.toFloat / PortActor.CURVE_SEGMENTS
      val u: Float = 1f - t
      val w0: Float = u * u * u
      val w1: Float = 3f * u * u * t
      val w2: Float = 3f * u * t * t
      val w3: Float = t * t * t
      val x: Float = w0 * start.x + w1 * ctrlStartX + w2 * ctrlEndX + w3 * end.x
      val y: Float = w0 * start.y + w1 * start.y + w2 * end.y + w3 * end.y
      drawer.line(prevX, prevY, x, y, color, PortActor.LINE_THICKNESS)
      prevX = x
      prevY = y
      i += 1
    }
  }

  /** 在所在画布中查找承载指定端口的端口圆点。 */
  protected def findPortActor(port: Node.Port): Option[PortActor] = {
    val owner: NodeActor = findNodeActor
    if (owner == null) {
      None
    } else {
      val canvas = owner.getParent
      if (canvas == null) {
        None
      } else {
        canvas.getChildren.asScala.iterator
          .collect { case card: NodeActor => card }
          .flatMap(_.getPortActor(port))
          .nextOption()
      }
    }
  }

  protected def editorView: NodeEditorView = {
    val owner: NodeActor = findNodeActor
    if (owner == null) null else owner.nodeEditorView
  }

  private def findNodeActor: NodeActor = {
    var current: Actor = getParent
    while (current != null) {
      current match {
        case card: NodeActor => return card
        case _ => current = current.getParent
      }
    }
    null
  }

  private def isDotAt(x: Float, y: Float): Boolean = {
    getAnchor(anchorTmp)
    parentToLocalCoordinates(anchorTmp)
    anchorTmp.dst(x, y) <= PortActor.GRAB_RADIUS
  }

  private def setCursor(stageX: Float, stageY: Float): Unit = {
    cursor.set(stageX, stageY)
    toDrawingFrame(cursor)
  }

  /** 绘制坐标系，即绘制时批次所在的坐标系。 */
  private def drawingFrame: Group = {
    var current: Group = getParent
    while (current != null && !current.isTransform) {
      current = current.getParent
    }
    current
  }

  private def toDrawingFrame(point: Vector2): Vector2 = {
    val frame = drawingFrame
    if (frame == null) {
      point
    } else {
      frame.stageToLocalCoordinates(point)
    }
  }

  private def dropLink(stageX: Float, stageY: Float): Unit = {
    val stage = getStage
    val view: NodeEditorView = editorView
    if (stage != null && view != null) {
      portActorAt(stage.hit(stageX, stageY, true)) match {
        case Some(target) =>
          (port, target.port) match {
            case (in: Node.InPort[?], out: Node.OutPort[?]) => view.link(in, out)
            case (out: Node.OutPort[?], in: Node.InPort[?]) => view.link(in, out)
            case (in1: Node.InPort[?], in2: Node.InPort[?]) if target ne this =>
              pendingPeer.foreach { peer =>
                peer.port match {
                  case out: Node.OutPort[?] =>
                    view.link(in2, out)
                    view.unlink(in1)
                  case _ =>
                }
              }
            case _ =>
          }
        case None =>
          port match {
            case in: Node.InPort[?] if pendingPeer.isDefined => view.unlink(in)
            case _ =>
          }
      }
    }
  }

  /** 命中的 actor 自身或其祖先中的端口圆点。 */
  private def portActorAt(target: Actor): Option[PortActor] = {
    var current: Actor = target
    while (current != null) {
      current match {
        case actor: PortActor => return Some(actor)
        case _ => current = current.getParent
      }
    }
    None
  }
}

object PortActor {
  private val DOT_RADIUS: Float = 5f
  private val GRAB_RADIUS: Float = 9f
  private val MIN_CTRL_OFFSET: Float = 30f
  private val CURVE_SEGMENTS: Int = 24
  private val LINE_THICKNESS: Float = 2f
}
