package com.lomekwi.cave.pipeline

import com.lomekwi.cave.pipeline.num.Num
import com.lomekwi.cave.project.{IdSource, TestIds}
import com.lomekwi.cave.timeline.{Boundless, Segment, Duration}
import com.lomekwi.cave.timeline.Duration.*

import FilterChainTest.*

class FilterChainTest extends munit.FunSuite {
  given IdSource = TestIds

  test("滤镜按链中顺序求值") {
    var segment: Segment = new NumCont(10)
    val a = new AddFilter()
    val b = new AddFilter()
    val c = new AddFilter()
    segment = segment.addFilter(a).addFilter(c).insertFilter(1, b)
    segment = segment.setFilterDefault(a.delta, Num(1.0))
    segment = segment.setFilterDefault(b.delta, Num(2.0))
    segment = segment.setFilterDefault(c.delta, Num(3.0))
    assertEqualsDouble(segment.get(0.micros, null).asInstanceOf[Numable].`val`, 16.0, 0)
    assertEquals(segment.filters, Vector(a, b, c))

    segment = segment.removeFilter(b)
    assertEquals(segment.filters, Vector(a, c))
  }
}

object FilterChainTest {

  private[pipeline] final class AddFilter(delta0: Double = 0.0) extends Filter[Numable] {
    override val filterIn: FilterIn = new FilterIn("in") {}
    private[FilterChainTest] val delta: Node.InPort[Num] = new Node.InPort[Num]("delta", Num(delta0), classOf[Num]) {}

    override val otherInPorts: Vector[Node.InPort[?]] = Vector(delta)

    override val filterOut: FilterOut = new FilterOut("out") {
      override def getData(context: FilterChain | NodeGraph): Numable = {
        val f = filterIn.getData(context)
        if (f != null) f.`val` += delta.getData(context).value
        f
      }
    }

    override val otherOutPorts: Vector[Node.OutPort[?]] = Vector.empty

    override def name: String = "加数"
  }

  private[pipeline] final class Numable(private[pipeline] var `val`: Double) extends Product

  private[pipeline] final class NumCont(base: Double) extends Boundless(TestIds.nextId(), new NumSource(base))

  private[pipeline] final class NumSource(private val base: Double) extends Source[Numable] {
    override protected def produce(time: Duration, track: com.lomekwi.cave.timeline.Track, segment: Segment): Numable =
      new Numable(base)

    override def getDuration: Duration = Duration.Inf

    override def getDefaultDuration: Option[Duration] = None

    override def displayName: String = "数字源"

    override def createTlSegmentActor(segment: Segment): com.lomekwi.cave.ui.editpanel.tlarea.TlSegmentActor = null

    override def copy(): NumSource = new NumSource(base)
  }
}
