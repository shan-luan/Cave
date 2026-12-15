package com.lomekwi.cave.ui.node

import com.kotcrab.vis.ui.widget.VisLabel
import com.lomekwi.cave.pipeline.Node
import com.lomekwi.cave.pipeline.num.Num

/**
 * 输出端口的只读显示行，仅由 inspector 的源信息卡使用，节点编辑器按设计不显示输出行。
 * 文本在构造时一次性采样。
 */
final class NumOutputRow(port0: Node.OutPort[?]) extends VisLabel(port0.name + ": " + port0.asInstanceOf[Node.OutPort[Num]].getData(null).value) with PortRow {
  override val port: Node.OutPort[?] = port0
}
