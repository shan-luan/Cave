package com.lomekwi.cave.pipeline.image

import com.badlogic.gdx.math.Matrix4

class Transform(private final val matrix: Matrix4, final val flipX: Boolean, final val flipY: Boolean) {

  def this(x: Float, y: Float, rotation: Float) = {
    this(new Matrix4().translate(x, y, 0).rotate(0, 0, 1, rotation), false, false)
  }

  def this() = this(0, 0, 0)

  def applyLocal(dx: Float, dy: Float, scaleX: Float, scaleY: Float, dRotation: Float,
                 flipX: Boolean, flipY: Boolean): Transform = {
    val local = new Matrix4()
    local.translate(dx, dy, 0)
    if (dRotation != 0) {
      local.rotate(0, 0, 1, dRotation)
    }
    local.scale(scaleX, scaleY, 1)

    new Transform(new Matrix4(matrix).mul(local),
      if (flipX) !this.flipX else this.flipX,
      if (flipY) !this.flipY else this.flipY)
  }

  def getX: Float = {
    matrix.`val`(Matrix4.M03)
  }

  def getY: Float = {
    matrix.`val`(Matrix4.M13)
  }

  def getRotation: Float = {
    val a = matrix.`val`(Matrix4.M00)
    val b = matrix.`val`(Matrix4.M01)
    val c = matrix.`val`(Matrix4.M10)
    val d = matrix.`val`(Matrix4.M11)
    Math.toDegrees(Math.atan2(c - b, a + d)).toFloat
  }

  def getScaleX: Float = {
    val a = matrix.`val`(Matrix4.M00)
    val c = matrix.`val`(Matrix4.M10)
    Math.sqrt(a * a + c * c).toFloat
  }

  def getScaleY: Float = {
    val b = matrix.`val`(Matrix4.M01)
    val d = matrix.`val`(Matrix4.M11)
    Math.sqrt(b * b + d * d).toFloat
  }

  def getRotationRadians: Float = {
    val a = matrix.`val`(Matrix4.M00)
    val b = matrix.`val`(Matrix4.M01)
    val c = matrix.`val`(Matrix4.M10)
    val d = matrix.`val`(Matrix4.M11)
    Math.atan2(c - b, a + d).toFloat
  }

}
