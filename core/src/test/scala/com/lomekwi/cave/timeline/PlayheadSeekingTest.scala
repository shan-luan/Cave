package com.lomekwi.cave.timeline

import com.lomekwi.cave.project.TestProject
import com.lomekwi.cave.playback.PlayState
import com.lomekwi.cave.timeline.Duration.*

/**
 * seek 的 SEEKING 过渡语义：seek 后进入 Seeking，所有轨道都报到后恢复 seek 前的状态。
 */
class PlayheadSeekingTest extends GdxTestBase {

  private final val SETTLE_MILLIS = 500L

  private def at(value: Long): TimeAt = TimeAt(value.micros)

  test("暂停时跳转后在目标处恢复暂停") {
    val project = new TestProject()
    val duration = 1.seconds.value
    val cont = new TestCont(duration)
    val track = project.timeline.getTrackOrCreate(0)
    assert(project.timeline.add(track, cont, at(0) ~~ at(duration), TimeAt.Zero), "源应被加入轨道")

    try {
      val target = at(duration / 2)
      project.playhead.seek(target)
      assertEquals(project.playhead.state, PlayState.Seeking, "seek 后应进入 SEEKING")
      assert(awaitState(project, PlayState.Paused), "跳转完成后应恢复 Paused")
    } finally {
      project.close()
    }
  }

  test("播放中跳转后在目标处继续播放") {
    val project = new TestProject()
    val duration = 1.seconds.value
    val cont = new TestCont(duration)
    val track = project.timeline.getTrackOrCreate(0)
    assert(project.timeline.add(track, cont, at(0) ~~ at(duration), TimeAt.Zero), "源应被加入轨道")

    try {
      project.playhead.state = PlayState.Playing
      val target = at(duration / 2)
      project.playhead.seek(target)
      assertEquals(project.playhead.state, PlayState.Seeking, "播放中 seek 也应进入 SEEKING")
      assert(awaitState(project, PlayState.Playing), "恢复后应为 Playing")
      assert(project.playhead.getTime >= target, "恢复后应从 seek 目标处继续")
    } finally {
      project.close()
    }
  }

  test("跳转等待所有轨道完成（含空轨道）") {
    val project = new TestProject()
    val duration = 1.seconds.value
    val cont = new TestCont(duration)
    val track0 = project.timeline.getTrackOrCreate(0)
    assert(project.timeline.add(track0, cont, at(0) ~~ at(duration), TimeAt.Zero), "源应被加入轨道")
    val track1 = project.timeline.getTrackOrCreate(1)
    project.session.applyProject(p => p.withTimeline(p.timeline.withTracks(Seq(1 -> track1))))

    try {
      val target = at(duration / 2)
      project.playhead.seek(target)
      assertEquals(project.playhead.state, PlayState.Seeking)
      assert(awaitState(project, PlayState.Paused), "所有轨道（含空轨道）报到后才应恢复")
    } finally {
      project.close()
    }
  }

  private def awaitState(project: TestProject, expected: PlayState): Boolean = {
    var remain = SETTLE_MILLIS * 4
    while (project.playhead.state != expected && remain > 0) {
      Thread.sleep(10)
      remain -= 10
    }
    project.playhead.state == expected
  }
}
