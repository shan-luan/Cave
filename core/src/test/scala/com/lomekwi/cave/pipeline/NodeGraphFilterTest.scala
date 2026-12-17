package com.lomekwi.cave.pipeline

import com.lomekwi.cave.pipeline.FilterChainTest.{AddFilter, NumCont}
import com.lomekwi.cave.project.{IdSource, TestIds}
import com.lomekwi.cave.timeline.Segment
import com.lomekwi.cave.timeline.Duration.*

class NodeGraphFilterTest extends munit.FunSuite {
  given IdSource = TestIds

  test("图输入把帧转发给内部滤镜") {
    val add = new AddFilter(5.0)
    val base = NodeGraphFilter()
    val sinkIn = sink(base).in
    val edited = base.innerNodes
      .add(add)
      .link(add.filterIn, graphIn(base).out)
      .link(sinkIn, add.filterOut)
    val ngf = base.withInnerNodes(edited)
    val segment: Segment = new NumCont(10).addFilter(ngf)

    assertEqualsDouble(segment.get(0.micros, null).asInstanceOf[FilterChainTest.Numable].`val`, 15.0, 0)
  }

  private def graphIn(ngf: NodeGraphFilter): GraphInNode =
    ngf.innerNodes.collectFirst { case node: GraphInNode => node }.orNull

  private def sink(ngf: NodeGraphFilter): Sink =
    ngf.innerNodes.collectFirst { case node: Sink => node }.orNull
}
