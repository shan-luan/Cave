package com.lomekwi.cave.pipeline.image

import com.lomekwi.cave.pipeline.Filter
import com.lomekwi.cave.pipeline.{FilterChain, Node, NodeGraph}
import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*

@SerialVersionUID(1L)
class OpacityNode extends Filter[Renderable] {
  private final val opacity: Node.InPort[Double] = new Node.InPort[Double](("透明度".in(Zh) | "Opacity".in(En)).str(), 1.0, classOf[Double])

  override val filterIn: FilterIn = new FilterIn(("输入".in(Zh) | "Input".in(En)).str())

  override val otherInPorts: Vector[Node.InPort[?]] = Vector(opacity)

  override val filterOut: FilterOut = new FilterOut(("输出".in(Zh) | "Output".in(En)).str()) {
    override def getData(context: FilterChain | NodeGraph): Renderable = {
      val product: Renderable = filterIn.getData(context)
      if (product != null) {
        product.opacity *= opacity.getData(context).toFloat
      }
      product
    }
  }

  override val otherOutPorts: Vector[Node.OutPort[?]] = Vector.empty

  def getOpacity: Double = {
    opacity.defaultData
  }

  override val name: String = ("透明度".in(Zh) | "Opacity".in(En)).str()
}
