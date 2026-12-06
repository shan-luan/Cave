package com.lomekwi.cave.ui.node

import com.kotcrab.vis.ui.widget.VisLabel
import com.lomekwi.cave.pipeline.{EvalClock, Node, Time}
import com.lomekwi.cave.timeline.{TimeAt, Duration}
import com.lomekwi.cave.timeline.Duration.*
import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*

import java.util

/**
 * [[Time]] 输出端口的只读显示行，展示截断到小数点后两位的秒数并带单位后缀。
 * 与 [[FpOutputRow]] 一样，文本在构造时于时刻 0 的求值上下文中一次性采样。
 */
final class TimeOutputRow(port0: Node.OutPort[?]) extends VisLabel(port0.name + ": " + TimeOutputRow.formatSeconds(EvalClock.withTime(TimeAt.Zero, 0.micros)(port0.asInstanceOf[Node.OutPort[Time]].getData(null).value))) with PortRow {
  override val port: Node.OutPort[?] = port0
}

object TimeOutputRow {
  def formatSeconds(seconds: Double): String = {
    val truncated: Double = (seconds * 100).toLong / 100.0
    String.format(util.Locale.US, "%.2f", truncated) + ("秒".in(Zh) | "s".in(En)).str()
  }
}
