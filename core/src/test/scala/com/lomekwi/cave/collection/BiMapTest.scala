package com.lomekwi.cave.collection

import scala.collection.immutable

class BiMapTest extends munit.FunSuite {

  private def sample() =
    BiMap(immutable.Map.empty[Int, String], immutable.Map.empty[String, Int])
      .updated(1, "one")
      .updated(2, "two")

  test("updated 两侧冲突时同时驱逐旧绑定") {
    val bimap = sample().updated(2, "one")
    assertEquals(bimap.forward, immutable.Map(2 -> "one"))
    assertEquals(bimap.reverse, immutable.Map("one" -> 2))
  }

  test("重绑键或值驱逐另一侧的旧绑定") {
    assertEquals(sample().updated(1, "uno").getKey("one"), None)
    assertEquals(sample().updated(3, "one").get(1), None)
  }
}
