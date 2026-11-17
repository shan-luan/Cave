package com.lomekwi.cave.lwjgl3;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3WindowAdapter;
import com.lomekwi.cave.Main;

import games.spooky.gdx.nativefilechooser.desktop.DesktopFileChooser;

/** Launches the desktop (LWJGL3) application. */
public class Lwjgl3Launcher {
    public static void main(String[] args) {
        if (StartupHelper.startNewJvmIfRequired()) return;
        createApplication();
    }

    private static Lwjgl3Application createApplication() {
        Main main = new Main(new DesktopFileChooser());
        return new Lwjgl3Application(main, getDefaultConfiguration(main));
    }

    private static Lwjgl3ApplicationConfiguration getDefaultConfiguration(Main main) {
        Lwjgl3ApplicationConfiguration configuration = new Lwjgl3ApplicationConfiguration();
        configuration.setTitle("Cave");
        configuration.setWindowListener(new Lwjgl3WindowAdapter() {
            @Override
            public void filesDropped(String[] files) {
                main.importDroppedFiles(files);
            }
        });
        configuration.useVsync(false);
        configuration.setForegroundFPS(Math.max(Lwjgl3ApplicationConfiguration.getDisplayMode().refreshRate + 1, 61));

        configuration.setWindowedMode(1920, 1080);
        configuration.setWindowIcon("libgdx128.png", "libgdx64.png", "libgdx32.png", "libgdx16.png");
        configuration.setPauseWhenLostFocus(false);
        configuration.setPauseWhenMinimized(false);
        configuration.setStencilBits(8);
        return configuration;
    }
}
