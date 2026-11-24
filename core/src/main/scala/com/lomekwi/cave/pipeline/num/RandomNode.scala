package com.lomekwi.cave.pipeline.num

import com.lomekwi.cave.pipeline.{FilterChain, Node, NodeGraph}
import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*

/** 输出端口每次求值返回 [0,1) 的随机数。 */
@SerialVersionUID(1L)
final class RandomNode extends Node {
  val out: Node.OutPort[Double] = new Node.OutPort[Double](("输出".in(Zh) | "Output".in(En)).str(), classOf[Double]) {
    override def getData(context: FilterChain | NodeGraph): Double = Math.random()
  }

  override val inPorts: Vector[Node.InPort[?]] = Vector.empty

  override val outPorts: Vector[Node.OutPort[?]] = Vector(out)

  override val name: String = ("随机数".in(Zh) | "Random Number".in(En)).str()
}
