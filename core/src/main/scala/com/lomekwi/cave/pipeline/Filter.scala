package com.lomekwi.cave.pipeline

import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*

import java.io.Serializable

import scala.reflect.ClassTag

/**
 * 过滤器节点，单一 [[Filter.FilterIn]] 与 [[Filter.FilterOut]]，可挂载到某个 [[Segment]] 的 filter 链上。
 */
@SerialVersionUID(1L)
abstract class Filter[T <: Product](using protected val classTag: ClassTag[T]) extends Node with Serializable {

  val filterIn: FilterIn

  val filterOut: FilterOut

  val otherInPorts: Vector[Node.InPort[?]]

  val otherOutPorts: Vector[Node.OutPort[?]]

  final lazy val inPorts: Vector[Node.InPort[?]] = if (filterIn == null) otherInPorts else filterIn +: otherInPorts

  final lazy val outPorts: Vector[Node.OutPort[?]] = filterOut +: otherOutPorts

  final def getType: Class[T] = classTag.runtimeClass.asInstanceOf[Class[T]]

  class FilterIn(name: String, defaultValue: T) extends Node.InPort[T](name, defaultValue, Filter.this.getType) {
    def this(name: String) = {
      this(name, null.asInstanceOf[T])
    }

    def this() = {
      this(("输入".in(Zh) | "Input".in(En)).str())
    }

    override def constraint(context: FilterChain | NodeGraph): Set[Class[?]] = {
      context match {
        case graph: NodeGraph => graph.next(filterOut).flatMap(_.constraint(context)).toSet + Filter.this.getType
        case _ => Set(Filter.this.getType)
      }
    }
  }

  abstract class FilterOut(name: String) extends Node.OutPort[T](name, Filter.this.getType) {
    protected def this() = {
      this(("输出".in(Zh) | "Output".in(En)).str())
    }

    /**
     * @return 上游实际类型
     */
    override def getType(context: FilterChain | NodeGraph): Class[? <: T] = {
      filterIn.prev(context) match {
        case Some(up) => up.getType(context).asInstanceOf[Class[? <: T]]
        case None => null
      }
    }
  }
}
