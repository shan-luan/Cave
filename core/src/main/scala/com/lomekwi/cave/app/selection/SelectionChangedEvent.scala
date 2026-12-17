package com.lomekwi.cave.app.selection

import com.lomekwi.cave.project.{Id, ProjectSession}

case class SelectionChangedEvent(selectedIds: Vector[Id], session: ProjectSession) {
  def selectedCount: Int = selectedIds.size
}
