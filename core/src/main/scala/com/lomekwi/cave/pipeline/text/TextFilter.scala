package com.lomekwi.cave.pipeline.text

import com.lomekwi.cave.pipeline.Filter
import com.lomekwi.cave.pipeline.{FilterChain, Node, NodeGraph}
import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*

import java.util.regex.{Pattern, PatternSyntaxException}

import scala.compiletime.uninitialized

/**
 * 对 [[Text]] 的文本执行正则替换的滤镜。
 */
@SerialVersionUID(1L)
class TextFilter extends Filter[Text] {
  private[text] final val regexIn: Node.InPort[String] = new Node.InPort[String](("正则".in(Zh) | "Regex".in(En)).str(), "", classOf[String])
  private[text] final val replaceIn: Node.InPort[String] = new Node.InPort[String](("替换".in(Zh) | "Replace".in(En)).str(), "", classOf[String])

  @transient private var compiled: Pattern = uninitialized
  @transient private var compiledFrom: String = uninitialized
  @transient private var filtered: Text = uninitialized

  override val filterIn: FilterIn = new FilterIn(("输入".in(Zh) | "Input".in(En)).str())

  override val otherInPorts: Vector[Node.InPort[?]] = Vector(regexIn, replaceIn)

  override val filterOut: FilterOut = new FilterOut(("输出".in(Zh) | "Output".in(En)).str()) {
    override def getData(context: FilterChain | NodeGraph): Text = {
      var product: Text = filterIn.getData(context)
      if (product != null) {
        val text = product.getText
        val regex = regexIn.getData(context)
        val replacement = replaceIn.getData(context)
        if (text != null && regex != null && replacement != null) {
          try {
            val replaced = patternFor(regex).matcher(text).replaceAll(replacement)
            filtered = if (filtered == null) product.setText(replaced) else filtered.setText(replaced).setFont(product.getFont)
            if (replaced != text) {
              product = filtered
            }
          } catch {
            case e: PatternSyntaxException =>
              throw new RuntimeException(e)
          }
        }
      }
      product
    }
  }

  override val otherOutPorts: Vector[Node.OutPort[?]] = Vector.empty

  private def patternFor(regex: String): Pattern = {
    if (compiled == null || compiledFrom != regex) {
      compiled = Pattern.compile(regex)
      compiledFrom = regex
    }
    compiled
  }

  def getRegex: String = regexIn.defaultData

  def getReplacement: String = replaceIn.defaultData

  override val name: String = ("文本替换".in(Zh) | "Text Replace".in(En)).str()
}
