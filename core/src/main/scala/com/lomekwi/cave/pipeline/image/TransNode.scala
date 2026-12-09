package com.lomekwi.cave.pipeline.image

import com.lomekwi.cave.pipeline.Filter
import com.lomekwi.cave.pipeline.num.Num
import com.lomekwi.cave.pipeline.{FilterChain, Node, NodeGraph}
import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*

class TransNode(dx0: Double, dy0: Double, scaleX0: Double, scaleY0: Double, dRotation0: Double) extends Filter[Transformable] {

  def this() = this(0.0, 0.0, 1.0, 1.0, 0.0)

  final val dx: Node.InPort[Num] = new Node.InPort[Num](("位移 X".in(Zh) | "Offset X".in(En)).str(), Num(dx0), classOf[Num])
  final val dy: Node.InPort[Num] = new Node.InPort[Num](("位移 Y".in(Zh) | "Offset Y".in(En)).str(), Num(dy0), classOf[Num])
  final val scaleX: Node.InPort[Num] = new Node.InPort[Num](("缩放 X".in(Zh) | "Scale X".in(En)).str(), Num(scaleX0), classOf[Num])
  final val scaleY: Node.InPort[Num] = new Node.InPort[Num](("缩放 Y".in(Zh) | "Scale Y".in(En)).str(), Num(scaleY0), classOf[Num])
  final val dRotation: Node.InPort[Num] = new Node.InPort[Num](("旋转".in(Zh) | "Rotation".in(En)).str(), Num(dRotation0), classOf[Num])

  final val flipXState: Boolean = false
  final val flipYState: Boolean = false

  override val filterIn: FilterIn = new FilterIn(("输入".in(Zh) | "Input".in(En)).str()) {
  }

  override val otherInPorts: Vector[Node.InPort[?]] = Vector(dx, dy, scaleX, scaleY, dRotation)

  override val filterOut: FilterOut = new FilterOut(("输出".in(Zh) | "Output".in(En)).str()) {
    override def getData(context: FilterChain | NodeGraph): Transformable = {
      val product: Transformable = filterIn.getData(context)
      if (product != null) {
        var t: Transform = product.getTransform
        if (t == null) {
          t = new Transform()
        }
        product.withTransform(t.applyLocal(dx.getData(context).value.toFloat, dy.getData(context).value.toFloat, scaleX.getData(context).value.toFloat, scaleY.getData(context).value.toFloat,
                dRotation.getData(context).value.toFloat, flipXState, flipYState))
      } else {
        product
      }
    }
  }

  override val otherOutPorts: Vector[Node.OutPort[?]] = Vector.empty

  def getDx: Double = dx.defaultData.value

  def getDy: Double = dy.defaultData.value

  def getScaleX: Double = scaleX.defaultData.value

  def getScaleY: Double = scaleY.defaultData.value

  def getDRotation: Double = dRotation.defaultData.value

  def flipX(): Boolean = flipXState

  def flipY(): Boolean = flipYState

  override val name: String = ("变换".in(Zh) | "Transform".in(En)).str()
}
