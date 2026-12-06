package com.lomekwi.cave.pipeline.num

import com.lomekwi.cave.pipeline.Filter
import com.lomekwi.cave.pipeline.{FilterChain, Node, NodeGraph}
import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*

@SerialVersionUID(1L)
final class MulNode extends Filter[Num] {
  override val filterIn: FilterIn = new FilterIn("A", Num(1.0))
  private val b: Node.InPort[Num] = new Node.InPort[Num]("B", Num(1.0), classOf[Num])

  override val otherInPorts: Vector[Node.InPort[?]] = Vector(b)

  override val filterOut: FilterOut = new FilterOut(("输出".in(Zh) | "Output".in(En)).str()) {
    override def getData(context: FilterChain | NodeGraph): Num = Num(filterIn.getData(context).value * b.getData(context).value)
  }

  override val otherOutPorts: Vector[Node.OutPort[?]] = Vector.empty

  override val name: String = ("乘法".in(Zh) | "Multiplication".in(En)).str()
}
