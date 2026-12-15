package com.lomekwi.cave.ui.node

import com.badlogic.gdx.scenes.scene2d.Actor
import com.lomekwi.cave.pipeline.Node
import com.lomekwi.cave.pipeline.NodeGraph
import com.lomekwi.cave.pipeline.Time
import com.lomekwi.cave.pipeline.num.Num
import com.lomekwi.cave.pipeline.text.Text
import com.lomekwi.cave.timeline.Segment

import scala.collection.mutable

/**
 * 输入端口默认值编辑器和输出端口显示行的 widget 注册表。
 *
 * 按类型注册。
 * 越具体的类型越先命中（如 [[Time]] 先于 [[Num]]）。
 */
class CardWidgetsRegistry {
  import CardWidgetsRegistry.*

  private final val inEntries: mutable.HashMap[Class[?], InFactory] = mutable.HashMap.empty[Class[?], InFactory]
  private final val outEntries: mutable.HashMap[Class[?], OutFactory] = mutable.HashMap.empty[Class[?], OutFactory]

  registerIn(classOf[Num], (port, segment, _) => new NumPortEditor(port, segment))
  registerIn(classOf[Text], (port, segment, _) => new TextPortEditor(port, segment))
  registerIn(classOf[NodeGraph], (port, segment, owner) => new NodeGraphPortEditor(port, owner, segment))
  registerOut(classOf[Time], port => new TimeOutputRow(port))
  registerOut(classOf[Num], port => new NumOutputRow(port))

  /** 注册输入端口的 widget 工厂。目标类型为端口声明类型，查找时取最近的已注册父类。 */
  private def registerIn(pType: Class[?], factory: InFactory): Unit = {
    inEntries.put(pType, factory)
  }

  /** 注册输出端口的只读显示工厂。目标类型为端口声明类型，查找时取最近的已注册父类。 */
  private def registerOut(pType: Class[?], factory: OutFactory): Unit = {
    outEntries.put(pType, factory)
  }

  /** 为输入端口创建编辑 widget；没有可用的已注册类型时返回 null（该端口不显示）。 */
  def createEditor(port: Node.InPort[?], segment: Segment, owner: Node): Actor = {
    val constraints: Set[Class[?]] = port.constraint(null)
    if (constraints.isEmpty) {
      null
    } else {
      supertypes(constraints.head)
        .find(candidate => constraints.forall(candidate.isAssignableFrom))
        .flatMap(inEntries.get)
        .map(factory => factory(port, segment, owner))
        .orNull
    }
  }

  /** 为输出端口创建只读显示行；没有可用的已注册类型时返回 null（该端口不显示）。 */
  def createOutputRow(port: Node.OutPort[?]): Actor = {
    val pType: Class[?] = port.getType(null)
    if (pType == null) {
      null
    } else {
      supertypes(pType)
        .iterator
        .flatMap(outEntries.get)
        .nextOption()
        .map(factory => factory(port))
        .orNull
    }
  }
}

object CardWidgetsRegistry {
  private type InFactory = (Node.InPort[?], Segment, Node) => Actor
  private type OutFactory = Node.OutPort[?] => Actor

  /** 从 start 起按宽度优先顺序枚举自身及全部父类与接口，最近的在前。 */
  private def supertypes(start: Class[?]): Vector[Class[?]] = {
    val seen = mutable.HashSet.empty[Class[?]]
    val queue = mutable.Queue.empty[Class[?]]
    val result = Vector.newBuilder[Class[?]]
    queue.enqueue(start)
    while (queue.nonEmpty) {
      val current = queue.dequeue()
      if (current != null && seen.add(current)) {
        result.addOne(current)
        val superclass = current.getSuperclass
        if (superclass != null) queue.enqueue(superclass)
        current.getInterfaces.foreach(queue.enqueue)
      }
    }
    result.result()
  }
}
