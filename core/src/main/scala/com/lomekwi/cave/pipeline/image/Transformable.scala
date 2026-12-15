package com.lomekwi.cave.pipeline.image

trait Transformable extends Renderable {
  var transform: Transform
  def baseWidth: Float
  def baseHeight: Float
}
