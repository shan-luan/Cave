package com.lomekwi.cave.pipeline

import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*

final class Sink extends Node {
  val in: Node.InPort[Product] = new Node.InPort[Product](("输入".in(Zh) | "Input".in(En)).str())

  override val inPorts: Vector[Node.InPort[?]] = Vector(in)

  override val outPorts: Vector[Node.OutPort[?]] = Vector.empty

  override val name: String = ("总输出".in(Zh) | "Master Output".in(En)).str()

  def get(graph: NodeGraph): Product = {
    in.getData(graph)
  }

  override def canRemove: Boolean = false
}
