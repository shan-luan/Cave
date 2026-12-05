package com.lomekwi.cave.resource.media

import com.badlogic.gdx.graphics.Texture
import com.lomekwi.cave.timeline.Duration

trait Previewable {
  def getPreview(time: Duration): Texture
  def getPreviewInterval: Duration
}
