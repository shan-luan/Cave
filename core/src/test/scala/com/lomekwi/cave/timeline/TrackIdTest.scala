package com.lomekwi.cave.timeline

import com.lomekwi.cave.project.{Id, TestProject}
import com.lomekwi.cave.timeline.Duration.*

class TrackIdTest extends GdxTestBase {

  test("block 在轨道 map 里但不参与遍历，maxId 忽略它") {
    val timeline = new TestProject().timeline
    val track = timeline.getTrackOrCreate(0)
    assert(track.segmentOption(Id.noId()).isDefined)
    assert(!track.iterator.contains(Id.noId()))
    assertEquals(timeline.timeline.maxId, Id.noId())
  }
}
