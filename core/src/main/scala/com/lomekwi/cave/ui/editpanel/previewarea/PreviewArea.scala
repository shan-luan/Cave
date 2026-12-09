package com.lomekwi.cave.ui.editpanel.previewarea

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.scenes.scene2d.{Actor, Group, InputEvent}
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener
import com.google.common.eventbus.Subscribe
import com.lomekwi.cave.app.App
import com.lomekwi.cave.app.selection.SegmentSetSelectedEvent
import com.lomekwi.cave.project.Id
import com.lomekwi.cave.pipeline.GapEvent
import com.lomekwi.cave.pipeline.image.{BiRender, Renderable, Transformable}
import com.lomekwi.cave.project.ProjectSession
import com.lomekwi.cave.task.{ExportOptionsSet, ExportPresetsChangedEvent}
import com.lomekwi.cave.ui.{Colors, Focusable}
import com.lomekwi.cave.ui.widget.PanZoomCanvas
import com.lomekwi.cave.util.niceInterval

import scala.collection.mutable
import scala.compiletime.uninitialized
import scala.jdk.CollectionConverters.*

class PreviewArea(private final val session: ProjectSession) extends Group with Focusable {

  private final val panZoom: PanZoomCanvas = new PanZoomCanvas(0.07f, 30f, 1000f)
  private final val canvas: Group = panZoom.canvas
  private final val products: mutable.ArrayBuffer[Renderable] = mutable.ArrayBuffer.empty[Renderable]
  private final val actorByTrack: mutable.ArrayBuffer[Actor] = mutable.ArrayBuffer.empty[Actor]
  private var refViewportArea: Float = -1f
  private var lastWidth: Float = 0
  private var exportOpts: ExportOptionsSet = uninitialized
  private var lastHeight: Float = 0

  session.bus.register(this)
  App.appEventBus.register(this)
  addActor(panZoom)
  setupDragListener()

  private def recalcScale(): Unit = {
    val vr: Float = if (refViewportArea > 0) Math.sqrt(getWidth.toDouble * getHeight / refViewportArea).toFloat else 1f
    panZoom.setBaseScale(vr)
  }

  private def setupDragListener(): Unit = {
    addListener(new ClickListener {
      override def touchDown(event: InputEvent, x: Float, y: Float, pointer: Int, button: Int): Boolean = {
        if (x < 0 || x > getWidth || y < 0 || y > getHeight) false
        else super.touchDown(event, x, y, pointer, button)
      }

      override def clicked(event: InputEvent, x: Float, y: Float): Unit = {
        if (!event.getTarget.isInstanceOf[TransActor]) {
          val editPanel = App.root.getFrontendEditPanel
          if (editPanel != null) {
            val timelineView = editPanel.getTimelineView
            timelineView.clearSelection()
          }
        }
      }

      override def scrolled(event: InputEvent, x: Float, y: Float, amountX: Float, amountY: Float): Boolean = {
        panZoom.zoomAt(event.getStageX, event.getStageY, amountY)
        true
      }
    })

  }

  @Subscribe
  def sink(product: Renderable): Unit = {
    val idx: Int = session.producedAt.get(product).trackIndex
    session.worker(idx).sinkPhaser.register()
    Gdx.app.postRunnable(() => {
      setProduct(product)
      session.worker(idx).sinkPhaser.arriveAndDeregister()
    })
  }

  private def setProduct(product: Renderable): Unit = {
    val idx: Int = session.producedAt.get(product).trackIndex
    while (idx >= products.size) {
      products.append(null)
    }
    while (idx >= actorByTrack.size) {
      actorByTrack.append(null)
    }
    if (products(idx) eq product) return
    products(idx) = product
    val existing = actorByTrack(idx)
    if (rebind(existing, product)) return
    if (existing != null) {
      canvas.removeActor(existing)
    }
    val actor = createActor(product)
    actorByTrack(idx) = actor
    if (actor != null) {
      canvas.addActor(actor)
    }
  }

  private def createActor(product: Renderable): Actor = product match {
    case bi: BiRender => new BiRenderActor(bi)
    case t: Transformable => new TransActor(t)
    case _ => null
  }

  private def rebind(actor: Actor, product: Renderable): Boolean = (actor, product) match {
    case (a: BiRenderActor, bi: BiRender) =>
      a.rebind(bi)
      true
    case (a: TransActor, t: Transformable) =>
      a.rebind(t)
      true
    case _ => false
  }

  private def clearProducts(idx: Int): Unit = {
    Gdx.app.postRunnable(() => {
      if (idx >= 0 && idx < products.size) {
        products(idx) = null
        if (idx < actorByTrack.size && actorByTrack(idx) != null) {
          canvas.removeActor(actorByTrack(idx))
          actorByTrack(idx) = null
        }
      }
    })
  }

  @Subscribe
  def clear(event: GapEvent): Unit = {
    clearProducts(event.trackIndex)
  }

  @Subscribe
  def onSelectionChanged(event: SegmentSetSelectedEvent): Unit = {
    if (!(event.set.timeline eq session.timeline)) return
    var i = 0
    while (i < products.size) {
      val product = products(i)
      if (product != null && i < actorByTrack.size) {
        actorByTrack(i) match {
          case tfa: TransActor =>
            val segId = session.producedAt.get(product).segmentId
            val selected = segId != Id.noId() && event.set.contains(segId)
            tfa.setSelected(selected)
          case _ =>
        }
      }
      i += 1
    }
  }

  override def act(delta: Float): Unit = {
    super.act(delta)
    canvas.setZIndex(0)
    var i = 0
    for (actor <- actorByTrack) {
      if (actor != null && (actor.getParent eq canvas)) {
        actor.setZIndex(i)
        i += 1
      }
    }
  }

  override def draw(batch: Batch, parentAlpha: Float): Unit = {
    App.root.shapeDrawer.filledRectangle(getX, getY, getWidth, getHeight, Color.BLACK)
    drawAxes()
    drawPresetOutlines()
    super.draw(batch, parentAlpha)
    drawSnapGuides()
  }

  private def drawSnapGuides(): Unit = {
    val drawer = App.root.shapeDrawer
    canvas.getChildren.asScala.foreach {
      case tfa: TransActor =>
        val lx = tfa.snapLineX
        val ly = tfa.snapLineY
        if (!(java.lang.Float.isNaN(lx) && java.lang.Float.isNaN(ly))) {
          if (!java.lang.Float.isNaN(lx)) {
            PreviewArea.guidePos.set(lx, 0f)
            canvas.localToParentCoordinates(PreviewArea.guidePos)
            drawer.line(PreviewArea.guidePos.x, getY, PreviewArea.guidePos.x, getY + getHeight, Colors.SNAP_GUIDE, 2f)
          }
          if (!java.lang.Float.isNaN(ly)) {
            PreviewArea.guidePos.set(0f, ly)
            canvas.localToParentCoordinates(PreviewArea.guidePos)
            drawer.line(getX, PreviewArea.guidePos.y, getX + getWidth, PreviewArea.guidePos.y, Colors.SNAP_GUIDE, 2f)
          }
        }
      case _ =>
    }
  }

  @Subscribe
  def onExportPresetsChanged(e: ExportPresetsChangedEvent): Unit = {
    exportOpts = null
  }

  private def drawPresetOutlines(): Unit = {
    if (exportOpts == null) exportOpts = ExportOptionsSet.load()
    val drawer = App.root.shapeDrawer
    val ox = getX + canvas.getX
    val oy = getY + canvas.getY
    val s = canvas.getScaleX
    for (opts <- exportOpts.presets.asScala) {
      if (!(opts.width <= 0 || opts.height <= 0)) {
        drawer.rectangle(ox, oy, opts.width * s, opts.height * s, Colors.PREVIEW_GUIDE, 1f)
      }
    }
  }

  private def drawAxes(): Unit = {
    val drawer = App.root.shapeDrawer
    val ox = getX + canvas.getX
    val oy = getY + canvas.getY
    val x0 = getX
    val x1 = getX + getWidth
    val y0 = getY
    val y1 = getY + getHeight

    drawer.line(x0, oy, x1, oy, Colors.PREVIEW_GUIDE)
    drawer.line(ox, y0, ox, y1, Colors.PREVIEW_GUIDE)

    val tickHalf = 4f
    val interval = niceInterval(PreviewArea.TICK_PIXEL_TARGET / canvas.getScaleX)

    var startV = (x0 - ox) / canvas.getScaleX
    var endV = (x1 - ox) / canvas.getScaleX
    var first = Math.ceil((startV / interval).toDouble) * interval
    var v = first
    while (v <= endV) {
      if (!(Math.abs(v) < interval * 0.01f)) {
        val sx = ox + v.toFloat * canvas.getScaleX
        drawer.line(sx, oy - tickHalf, sx, oy + tickHalf, Colors.PREVIEW_GUIDE)
      }
      v += interval
    }

    startV = (y0 - oy) / canvas.getScaleX
    endV = (y1 - oy) / canvas.getScaleX
    first = Math.ceil((startV / interval).toDouble) * interval
    v = first
    while (v <= endV) {
      if (!(Math.abs(v) < interval * 0.01f)) {
        val sy = oy + v.toFloat * canvas.getScaleX
        drawer.line(ox - tickHalf, sy, ox + tickHalf, sy, Colors.PREVIEW_GUIDE)
      }
      v += interval
    }
  }

  override def sizeChanged(): Unit = {
    panZoom.setSize(getWidth, getHeight)
    if (lastWidth > 0 && lastHeight > 0) {
      if (refViewportArea < 0) {
        refViewportArea = lastWidth * lastHeight
      }
      recalcScale()
    }
    lastWidth = getWidth
    lastHeight = getHeight
  }

  def resetView(): Unit = {
    panZoom.resetView()
  }

  def dispose(): Unit = {
    session.bus.unregister(this)
    App.appEventBus.unregister(this)
  }
}

object PreviewArea {
  private val TICK_PIXEL_TARGET: Int = 80
  private val guidePos: Vector2 = new Vector2()
}
