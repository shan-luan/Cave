package com.lomekwi.cave.pipeline.text

import com.lomekwi.cave.pipeline.Product

import java.io.Serializable

@SerialVersionUID(1L)
open class Text(val text: String) extends Product with Serializable {
  def withText(text: String): Text = {
    if (text == this.text) this else new Text(text)
  }
}

object Text {
  def apply(text: String): Text = new Text(text)
}
