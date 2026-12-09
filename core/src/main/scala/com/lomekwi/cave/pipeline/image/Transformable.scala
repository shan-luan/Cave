package com.lomekwi.cave.pipeline.image

import scala.compiletime.uninitialized

trait Transformable extends Renderable {
  private var transform: Transform = uninitialized

  final def getTransform: Transform = transform

  def withTransform(value: Transform): Transformable = {
    val copy = this.copy()
    copy.transform = value
    copy
  }

  override def copy(): Transformable
  def baseWidth: Float
  def baseHeight: Float
}
