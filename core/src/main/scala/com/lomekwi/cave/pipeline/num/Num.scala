package com.lomekwi.cave.pipeline.num

import com.lomekwi.cave.pipeline.Product

import java.io.Serializable

@SerialVersionUID(1L)
open class Num(val value: Double) extends Product with Serializable

object Num {
  def apply(value: Double): Num = new Num(value)
}
