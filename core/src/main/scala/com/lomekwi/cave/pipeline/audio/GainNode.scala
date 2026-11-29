package com.lomekwi.cave.pipeline.audio

import com.lomekwi.cave.pipeline.Filter
import com.lomekwi.cave.pipeline.{FilterChain, Node, NodeGraph}
import com.lomekwi.cave.util.i18n.*
import com.lomekwi.cave.util.i18n.BasicLang.*

@SerialVersionUID(1L)
class GainNode extends Filter[AudProduct] {
  private final val gain: Node.InPort[Double] = new Node.InPort[Double](("音量".in(Zh) | "Volume".in(En)).str(), 1.0, classOf[Double])

  override val filterIn: FilterIn = new FilterIn(("输入".in(Zh) | "Input".in(En)).str())

  override val otherInPorts: Vector[Node.InPort[?]] = Vector(gain)

  override val filterOut: FilterOut = new FilterOut(("输出".in(Zh) | "Output".in(En)).str()) {
    override def getData(context: FilterChain | NodeGraph): AudProduct = {
      val product: AudProduct = filterIn.getData(context)
      if (product != null) {
        val gainValue = gain.getData(context).toFloat
        val samples = product.samples
        var i = 0
        while (i < samples.length) {
          samples(i) *= gainValue
          i += 1
        }
      }
      product
    }
  }

  override val otherOutPorts: Vector[Node.OutPort[?]] = Vector.empty

  def getGain: Double = {
    gain.defaultData
  }

  override val name: String = ("音量".in(Zh) | "Volume".in(En)).str()
}
