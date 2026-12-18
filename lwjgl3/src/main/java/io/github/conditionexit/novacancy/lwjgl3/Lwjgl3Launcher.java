package io.github.conditionexit.novacancy.lwjgl3;   

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
/** Launches the desktop (LWJGL3) application. */
public class Lwjgl3Launcher {
    // this is where java actually begins executing, its job is to open up a windows/macos/linux window

    /** Utility launcher class; do not instantiate. */
    private Lwjgl3Launcher() {
    }

    /**
     * Application entry point. Restarts the JVM if needed for macOS/Windows
     * compatibility, then starts the LWJGL3 game window.
     *
     * @param args command-line arguments (unused)
     */
    public static void main(String[] args) {
        if (StartupHelper.startNewJvmIfRequired()) return; // This handles macOS support and helps on Windows.
        createApplication();
    }

    /**
     * Creates and launches the {@link Lwjgl3Application} hosting {@link entities.Main}.
     *
     * @return the created desktop application instance
     */
    private static Lwjgl3Application createApplication() {
        return new Lwjgl3Application(new entities.Main(), getDefaultConfiguration());

        /*
      Creates the desktop window using the settings from getDefaultConfiguration() and plugs in new entities.Main() as the game to run.
      From this moment on,Aw
      libGDX owns the main loop—it calls methods on your Main object automatically (create(), then render() ~60 times per second,
      and finally dispose() when you close the window).
      */
    }

    /**
     * Builds the default LWJGL3 window configuration (title, VSync, FPS cap,
     * initial 1280x720 window size, and window icons).
     *
     * @return configured {@link Lwjgl3ApplicationConfiguration} instance
     */
    private static Lwjgl3ApplicationConfiguration getDefaultConfiguration() {
        Lwjgl3ApplicationConfiguration configuration = new Lwjgl3ApplicationConfiguration();
        configuration.setTitle("Fleshbound"); // windows title bar
        //// Vsync limits the frames per second to what yo  ur hardware can display, and helps eliminate
        //// screen tearing. This setting doesn't always work on Linux, so the line after is a safeguard.
        configuration.useVsync(true); // sync frames to the monitor's refresh rate so image doesn't tear
        //// Limits FPS to the refresh rate of the currently active monitor, plus 1 to try to match fractional
        //// refresh rates. The Vsync setting above should limit the actual FPS to match the monitor.
        configuration.setForegroundFPS(Lwjgl3ApplicationConfiguration.getDisplayMode().refreshRate + 1); // → safety cap in case VSync is ignored on Linux.
        //// If you remove the above line and set Vsync to false, you can get unlimited FPS, which can be
        //// useful for testing performance, but can also be very stressful to some hardware.
        //// You may also need to configure GPU drivers to fully disable Vsync; this can cause screen tearing.

        configuration.setWindowedMode(1280, 720); // initial windows size before DisplaySettings.load() possibly overrides it.
        //// You can change these files; they are in lwjgl3/src/main/resources/ .
        //// They can also be loaded from the root of assets/ .

        configuration.setWindowIcon(
            "fleshbound-icon-128.png",
            "fleshbound-icon-64.png",
            "fleshbound-icon-32.png",
            "fleshbound-icon-16.png"
        ); // set window icon

        //// This could improve compatibility with Windows machines with buggy OpenGL drivers, Macs
        //// with Apple Silicon that have to emulate compatibility with OpenGL anyway, and more.
        //// This uses the dependency `com.badlogicgames.gdx:gdx-lwjgl3-angle` to function.
        //// You would need to add this line to lwjgl3/build.gradle , below the dependency on `gdx-backend-lwjgl3`:
        ////     implementation "com.badlogicgames.gdx:gdx-lwjgl3-angle:$gdxVersion"
        //// You can choose to add the following line and the mentioned dependency if you want; they
        //// are not intended for games that use GL30 (which is compatibility with OpenGL ES 3.0).
        //// Know that it might not work well in some cases.
//        configuration.setOpenGLEmulation(Lwjgl3ApplicationConfiguration.GLEmulation.ANGLE_GLES20, 0, 0);

        return configuration;
    }
}

