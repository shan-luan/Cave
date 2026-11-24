package com.lomekwi.cave.pipeline.num

import com.lomekwi.cave.pipeline.Filter
import com.lomekwi.cave.pipeline.{FilterChain, Node, NodeGraph}
import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*

@SerialVersionUID(1L)
final class MulNode extends Filter[Double] {
  override val filterIn: FilterIn = new FilterIn("A", 1.0)
  private val b: Node.InPort[Double] = new Node.InPort[Double]("B", 1.0, classOf[Double])

  override val otherInPorts: Vector[Node.InPort[?]] = Vector(b)

  override val filterOut: FilterOut = new FilterOut(("输出".in(Zh) | "Output".in(En)).str()) {
    override def getData(context: FilterChain | NodeGraph): Double = filterIn.getData(context) * b.getData(context)
  }

  override val otherOutPorts: Vector[Node.OutPort[?]] = Vector.empty

  override val name: String = ("乘法".in(Zh) | "Multiplication".in(En)).str()
}
