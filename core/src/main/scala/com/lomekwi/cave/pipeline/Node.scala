package com.lomekwi.cave.pipeline

import java.io.Serializable

@SerialVersionUID(1L)
abstract class Node extends Serializable {
  def inPorts: Vector[Node.InPort[?]]

  def outPorts: Vector[Node.OutPort[?]]

  /**
   * 是否允许从节点图中移除。
   */
  def canRemove: Boolean = true

  def name: String
}

object Node {
  sealed trait Port extends Serializable {
    def name: String = toString

    def hidden: Boolean = false
  }

  @SerialVersionUID(1L)
  class InPort[T <: Product](override val name: String, val defaultData: T, constraints: Class[?]*) extends Port {
    private final val constraintSet: Set[Class[?]] = constraints.toSet

    def this(name: String, constraints: Class[?]*) = this(name, null.asInstanceOf[T], constraints*)

    private[pipeline] def prev(context: FilterChain | NodeGraph): Option[Node.OutPort[?]] = context match {
      case chain: FilterChain => chain.prev(this)
      case graph: NodeGraph => graph.prev(this)
    }

    def getData(context: FilterChain | NodeGraph): T = context match {
      case _ =>
        prev(context) match {
          case Some(up) =>
            up.getData(context).asInstanceOf[T]
          case None =>
            val value: Any = context match {
              case chain: FilterChain => chain.defaultOf(this)
              case graph: NodeGraph => graph.defaultOf(this)
            }
            value.asInstanceOf[T]
        }
    }

    /**
     * @return 可连接到此输入端口的输出端口需满足的全部约束
     */
    def constraint(context: FilterChain | NodeGraph): Set[Class[?]] = constraintSet

    def canLinkFrom(p: Node.OutPort[?], context: FilterChain | NodeGraph): Boolean = {
      val outType = p.getType(context)
      outType == null || constraint(context).forall(c => c.isAssignableFrom(outType))
    }
  }


  @SerialVersionUID(1L)
  abstract class OutPort[T <: Product](override val name: String, portType: Class[? <: T]) extends Port {
    def getData(context: FilterChain | NodeGraph): T

    def getType(context: FilterChain | NodeGraph): Class[? <: T] = portType

    def canLinkTo(p: Node.InPort[?], context: FilterChain | NodeGraph): Boolean = p.canLinkFrom(this, context)
  }
}
