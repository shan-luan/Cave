package com.lomekwi.cave.pipeline.audio

import com.lomekwi.cave.pipeline.Filter
import com.lomekwi.cave.pipeline.num.Num
import com.lomekwi.cave.pipeline.{FilterChain, Node, NodeGraph}
import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*

@SerialVersionUID(1L)
class GainNode extends Filter[Aud] {
  private final val gain: Node.InPort[Num] = new Node.InPort[Num](("音量".in(Zh) | "Volume".in(En)).str(), Num(1.0), classOf[Num])

  override val filterIn: FilterIn = new FilterIn(("输入".in(Zh) | "Input".in(En)).str())

  override val otherInPorts: Vector[Node.InPort[?]] = Vector(gain)

  override val filterOut: FilterOut = new FilterOut(("输出".in(Zh) | "Output".in(En)).str()) {
    override def getData(context: FilterChain | NodeGraph): Aud = {
      val product: Aud = filterIn.getData(context)
      if (product != null) {
        val copy = product.copy()
        val gainValue = gain.getData(context).value.toFloat
        val samples = copy.samples
        var i = 0
        while (i < samples.length) {
          samples(i) *= gainValue
          i += 1
        }
        copy
      } else {
        product
      }
    }
  }

  override val otherOutPorts: Vector[Node.OutPort[?]] = Vector.empty

  def getGain: Double = {
    gain.defaultData.value
  }

  override val name: String = ("音量".in(Zh) | "Volume".in(En)).str()
}
