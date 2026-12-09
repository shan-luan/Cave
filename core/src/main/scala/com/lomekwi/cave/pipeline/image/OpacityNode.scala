package com.lomekwi.cave.pipeline.image

import com.lomekwi.cave.pipeline.Filter
import com.lomekwi.cave.pipeline.num.Num
import com.lomekwi.cave.pipeline.{FilterChain, Node, NodeGraph}
import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*

@SerialVersionUID(1L)
class OpacityNode extends Filter[Renderable] {
  private final val opacity: Node.InPort[Num] = new Node.InPort[Num](("透明度".in(Zh) | "Opacity".in(En)).str(), Num(1.0), classOf[Num])

  override val filterIn: FilterIn = new FilterIn(("输入".in(Zh) | "Input".in(En)).str())

  override val otherInPorts: Vector[Node.InPort[?]] = Vector(opacity)

  override val filterOut: FilterOut = new FilterOut(("输出".in(Zh) | "Output".in(En)).str()) {
    override def getData(context: FilterChain | NodeGraph): Renderable = {
      val product: Renderable = filterIn.getData(context)
      if (product == null) {
        null
      } else {
        product.withOpacity(product.getOpacity * opacity.getData(context).value.toFloat)
      }
    }
  }

  override val otherOutPorts: Vector[Node.OutPort[?]] = Vector.empty

  def getOpacity: Double = {
    opacity.defaultData.value
  }

  override val name: String = ("透明度".in(Zh) | "Opacity".in(En)).str()
}
