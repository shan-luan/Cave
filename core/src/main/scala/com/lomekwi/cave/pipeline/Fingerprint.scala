package com.lomekwi.cave.pipeline

/**
 * 用于标记[[A]]可提取指纹实例[[P]]的类型类。
 * 指纹就像object.hashCode返回的int一样使用。
 * 注意：P禁止引用A。因为P的生命周期可能比A长。且P作为快照不应该反映A的变化。
 */
trait Fingerprint[A] {
  type P
  def fingerprint(a: A): P

  extension (p:P)
    def mightFrom(a: A): Boolean = p == fingerprint(a)
}

object Fingerprint:
  /**
   * 一个默认实现，方便你理解其意图。
   */
  given reference[A <: AnyRef]: Fingerprint[A] with
    type P = Int

    def fingerprint(a: A): P =
      a.##
