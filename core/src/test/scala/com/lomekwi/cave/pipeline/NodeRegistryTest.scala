package com.lomekwi.cave.pipeline

import com.lomekwi.cave.pipeline.FilterChainTest.NumCont
import com.lomekwi.cave.pipeline.num.RandomNode
import com.lomekwi.cave.project.{IdSource, TestIds}

class NodeRegistryTest extends munit.FunSuite {
  given IdSource = TestIds

  test("滤镜菜单排除非滤镜节点") {
    val registry = new NodeRegistry()
    val segment = new NumCont(1)
    val compatible = (0 until registry.getCompatibleCount(segment))
      .flatMap(i => registry.createCompatible(segment, i))

    assert(compatible.nonEmpty)
    assert(compatible.forall(_.isInstanceOf[Filter[?]]))
    assert(!compatible.exists(_.isInstanceOf[RandomNode]))
  }
}
