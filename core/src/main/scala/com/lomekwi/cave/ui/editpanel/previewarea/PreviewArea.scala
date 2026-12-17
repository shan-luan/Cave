package com.lomekwi.cave.ui.editpanel.previewarea

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.scenes.scene2d.{Group, InputEvent}
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener
import com.google.common.eventbus.Subscribe
import com.lomekwi.cave.app.App
import com.lomekwi.cave.app.selection.SegmentSetSelectedEvent
import com.lomekwi.cave.project.{Id, ProducedAt, ProjectSession}
import com.lomekwi.cave.pipeline.Product
import com.lomekwi.cave.pipeline.image.Renderable
import com.lomekwi.cave.playback.{PlayState, RefreshRequestEvent}
import com.lomekwi.cave.task.{ExportOptionsSet, ExportPresetsChangedEvent}
import com.lomekwi.cave.timeline.{Segment, TimeAt, Track}
import com.lomekwi.cave.ui.{Colors, Focusable}
import com.lomekwi.cave.ui.widget.PanZoomCanvas
import com.lomekwi.cave.util.niceInterval

import scala.collection.mutable
import scala.jdk.CollectionConverters.*
import java.util.concurrent.{ForkJoinPool, RecursiveAction}
import java.util.concurrent.atomic.AtomicReferenceArray

class PreviewArea(private final val session: ProjectSession) extends Group with Focusable {

  private final val panZoom: PanZoomCanvas = new PanZoomCanvas(0.07f, 30f, 1000f)
  private final val canvas: Group = panZoom.canvas
  private final val products: mutable.ArrayBuffer[Renderable] = mutable.ArrayBuffer.empty[Renderable]
  private final val pool: ForkJoinPool = new ForkJoinPool()
  @volatile private var pulling: Boolean = false
  @volatile private var refreshRequested: Boolean = true
  @volatile private var disposed: Boolean = false
  private var refViewportArea: Float = -1f
  private var lastWidth: Float = 0
  private var exportOpts: Option[ExportOptionsSet] = None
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
          App.root.getFrontendEditPanel.foreach { editPanel =>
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
  def onRefreshRequested(event: RefreshRequestEvent.type): Unit = {
    refreshRequested = true
  }

  private def requestPull(): Unit = {
    if (disposed || !session.active || pulling) return
    val playhead = session.playhead
    val playing = playhead.state == PlayState.Playing
    if (!playing && !refreshRequested) return
    refreshRequested = false
    pulling = true
    val time = playhead.getTime
    val tracks = session.timeline.getTracks.toVector
    if (tracks.isEmpty) {
      pulling = false
      return
    }
    val frame = new AtomicReferenceArray[(Track, Product, Option[Id])](tracks.size)
    pool.execute(() => {
      try {
        val tasks = tracks.indices.map { index =>
          val task = new RecursiveAction {
            override def compute(): Unit = {
              val track = tracks(index)
              try {
                frame.set(index, frameAt(track, time))
              } catch {
                case e: Exception =>
                  Gdx.app.error("PreviewArea", "Failed to pull the preview frame", e)
                  frame.set(index, (track, null, Option.empty[Id]))
              }
            }
          }
          task.fork()
          task
        }
        tasks.foreach(_.join())
        val result = (0 until frame.length()).map(frame.get).toVector
        if (!disposed) {
          Gdx.app.postRunnable(() => if (!disposed) applyFrame(result))
        }
      } catch {
        case e: Exception =>
          Gdx.app.error("PreviewArea", "Failed to pull the preview frame", e)
      } finally {
        pulling = false
      }
    })
  }

  private def frameAt(track: Track, time: TimeAt): (Track, Product, Option[Id]) = {
    track.get(time) match {
      case s: Segment if classOf[Renderable].isAssignableFrom(s.getType) =>
        val current = track.segment(s.id)
        (track, track.frameAt(current, time), Option(s.id))
      case _ =>
        (track, null, Option.empty[Id])
    }
  }

  private def applyFrame(frame: Vector[(Track, Product, Option[Id])]): Unit = {
    for ((track, product, segmentId) <- frame) {
      if (product == null) {
        clearProducts(track.index)
      } else {
        val renderable = product.asInstanceOf[Renderable]
        session.producedAt.put(renderable, ProducedAt(track.index, segmentId.get))
        setProduct(renderable, track.index)
        canvas.addActor(renderable.actor)
      }
    }
  }

  private def setProduct(product: Renderable, idx: Int): Unit = {
    while (idx >= products.size) {
      products.append(null)
    }
    val legacy = products(idx)
    if (legacy eq product) return
    products(idx) = product
    if (legacy != null && legacy.actor != null) {
      canvas.removeActor(legacy.actor)
    }
  }

  //TODO:减少对象分配开销
  private def clearProducts(idx: Int): Unit = {
    val inBounds = idx >= 0 && idx < products.size
    val product = if (inBounds) products(idx) else null
    if (product != null && product.actor != null) {
      products(idx) = null
      canvas.removeActor(product.actor)
    }
  }

  @Subscribe
  def onSelectionChanged(event: SegmentSetSelectedEvent): Unit = {
    if (!(event.set.timeline eq session.timeline)) return
    for (product <- products) {
      if (product != null) {
        product.actor match {
          case tfa: TransActor =>
            val segId = session.producedAt.get(product).segmentId
            val selected = segId != Id.noId() && event.set.contains(segId)
            tfa.setSelected(selected)
          case _ =>
        }
      }
    }
  }

  override def act(delta: Float): Unit = {
    super.act(delta)
    requestPull()
    canvas.setZIndex(0)
    var i = 0
    for (product <- products) {
      if (product != null) {
        val actor = product.actor
        if (actor != null && (actor.getParent eq canvas)) {
          actor.setZIndex(i)
          i += 1
        }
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
  def onExportPresetsChanged(e: ExportPresetsChangedEvent.type): Unit = {
    exportOpts = None
  }

  private def drawPresetOutlines(): Unit = {
    val opts = exportOpts.getOrElse {
      val loaded = ExportOptionsSet.load()
      exportOpts = Some(loaded)
      loaded
    }
    val drawer = App.root.shapeDrawer
    val ox = getX + canvas.getX
    val oy = getY + canvas.getY
    val s = canvas.getScaleX
    for (preset <- opts.presets.asScala) {
      if (!(preset.width <= 0 || preset.height <= 0)) {
        drawer.rectangle(ox, oy, preset.width * s, preset.height * s, Colors.PREVIEW_GUIDE, 1f)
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
    disposed = true
    pool.shutdownNow()
    session.bus.unregister(this)
    App.appEventBus.unregister(this)
  }
}

object PreviewArea {
  private val TICK_PIXEL_TARGET: Int = 80
  private val guidePos: Vector2 = new Vector2()
}
