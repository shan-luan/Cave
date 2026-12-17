package com.lomekwi.cave.pipeline

import com.lomekwi.cave.project.{IdSource, TestIds}

class NodeGraphTest extends munit.FunSuite {
  given IdSource = TestIds

  test("边界节点不可删除") {
    val ngf = NodeGraphFilter()
    val nodes = ngf.innerNodes.toSeq
    assert(!nodes.collectFirst { case n: GraphInNode => n }.get.canRemove)
    assert(!nodes.collectFirst { case n: Sink => n }.get.canRemove)
  }
}
