package com.lomekwi.cave.pipeline.text

import com.lomekwi.cave.pipeline.Filter
import com.lomekwi.cave.pipeline.{FilterChain, Node, NodeGraph}
import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*

import java.util.regex.{Pattern, PatternSyntaxException}

/**
 * 对 [[Text]] 的文本执行正则替换的滤镜。
 */
@SerialVersionUID(1L)
class TextFilter extends Filter[Text] {
  private[text] final val regexIn: Node.InPort[Text] = new Node.InPort[Text](("正则".in(Zh) | "Regex".in(En)).str(), Text(""), classOf[Text])
  private[text] final val replaceIn: Node.InPort[Text] = new Node.InPort[Text](("替换".in(Zh) | "Replace".in(En)).str(), Text(""), classOf[Text])

  @transient private var compiled: Option[Pattern] = None
  @transient private var compiledFrom: Option[String] = None

  override val filterIn: FilterIn = new FilterIn(("输入".in(Zh) | "Input".in(En)).str())

  override val otherInPorts: Vector[Node.InPort[?]] = Vector(regexIn, replaceIn)

  override val filterOut: FilterOut = new FilterOut(("输出".in(Zh) | "Output".in(En)).str()) {
    override def getData(context: FilterChain | NodeGraph): Text = {
      var product: Text = filterIn.getData(context)
      if (product != null) {
        val text = product.text
        val regex = regexIn.getData(context)
        val replacement = replaceIn.getData(context)
        if (text != null && regex != null && replacement != null) {
          try {
            val replaced = patternFor(regex.text).matcher(text).replaceAll(replacement.text)
            if (replaced != text) {
              product = product.withText(replaced)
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

  private def patternFor(regex: String): Pattern =
    compiled match {
      case Some(p) if compiledFrom.contains(regex) => p
      case _ =>
        val p = Pattern.compile(regex)
        compiled = Some(p)
        compiledFrom = Some(regex)
        p
    }

  def getRegex: String = regexIn.defaultData.text

  def getReplacement: String = replaceIn.defaultData.text

  override val name: String = ("文本替换".in(Zh) | "Text Replace".in(En)).str()
}
