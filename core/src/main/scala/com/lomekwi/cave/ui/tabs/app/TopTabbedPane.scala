package com.lomekwi.cave.ui.tabs.app

import com.google.common.eventbus.Subscribe
import com.kotcrab.vis.ui.widget.tabbedpane.Tab
import com.kotcrab.vis.ui.widget.tabbedpane.TabbedPaneListener
import com.lomekwi.cave.project.ProjectBackgroundedEvent
import com.lomekwi.cave.project.ProjectFrontedEvent
import com.lomekwi.cave.project.ProjectLoadedEvent
import com.lomekwi.cave.app.App
import com.lomekwi.cave.playback.PlayState
import com.lomekwi.cave.ui.widget.AutoHideTabbedPane

class TopTabbedPane extends AutoHideTabbedPane {
  private var currentProjectTab: Option[ProjectTab] = None

  {
    App.appEventBus.register(this)
    addListener(new TabbedPaneListener {
      override def switchedTab(tab: Tab): Unit = {
        currentProjectTab.foreach { current =>
          if (current ne tab) {
            current.session.playhead.state = PlayState.Paused
          }
        }

        App.root.majorArea.setActor(tab.getContentTable)

        currentProjectTab.foreach { current =>
          if (current ne tab) {
            current.session.bus.post(ProjectBackgroundedEvent)
          }
        }

        tab match {
          case pt: ProjectTab =>
            currentProjectTab = Some(pt)
            pt.session.bus.post(ProjectFrontedEvent)
          case _ =>
            currentProjectTab = None
        }

        App.appEventBus.post(TabSwitchedEvent)
      }

      override def removedTab(tab: Tab): Unit = {
        tab match {
          case pt: ProjectTab =>
            pt.session.playhead.state = PlayState.Paused
            pt.session.bus.post(ProjectBackgroundedEvent)
            if (currentProjectTab.contains(pt)) {
              currentProjectTab = None
            }
          case _ =>
        }
      }

      override def removedAllTabs(): Unit = {
        App.root.majorArea.setActor(null)
        App.appEventBus.post(TabSwitchedEvent)
      }
    })
  }

  def add(tabs: Tab*): Unit = {
    for (tab <- tabs) {
      super.add(tab)
    }
  }
  @Subscribe
  def onNewProject(event: ProjectLoadedEvent): Unit = {
    val pt = new ProjectTab(event.newProject)
    super.add(pt)
    switchTab(pt)
  }
}
