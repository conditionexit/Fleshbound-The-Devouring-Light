package entities.menu;

import display.DisplaySettings;
import entities.Main;

/** The settings menu: volume sliders, mute, window size and fullscreen. */
public final class SettingsScreen extends UiScreen {
    // Slider ids, so getSliderValue / setSliderValue know which volume is meant.
    private static final int MASTER = 0, MUSIC = 1, SFX = 2;

    private final AudioManager audio;

    public SettingsScreen(Main game) {
        super(game, "SETTINGS");
        audio = game.audio();

        addSlider("MASTER", MASTER);
        addSlider("MUSIC", MUSIC);
        addSlider("SFX", SFX);

        // After each of these buttons we open the settings screen again,
        // so the button texts are created again with the new values.
        addButton(audio.isMuted() ? "MUTE: ON" : "MUTE: OFF", () -> {
            audio.setMuted(!audio.isMuted());
            game.showSettings();
        });

        boolean fullscreen = DisplaySettings.isFullscreen();
        DisplaySettings.Mode mode = DisplaySettings.current();
        addButton(fullscreen ? "RESOLUTION: FULLSCREEN" : "RESOLUTION: " + mode.w + "x" + mode.h, () -> {
            if (DisplaySettings.isFullscreen()) DisplaySettings.setFullscreen(false);
            else DisplaySettings.nextMode();
            game.showSettings();
        });

        addButton(fullscreen ? "FULLSCREEN: ON" : "FULLSCREEN: OFF", () -> {
            DisplaySettings.setFullscreen(!DisplaySettings.isFullscreen());
            game.showSettings();
        });

        addButton("BACK", () -> game.showMenu());
    }

    @Override
    protected float getSliderValue(int sliderId) {
        if (sliderId == MASTER) return audio.getMaster();
        if (sliderId == MUSIC) return audio.getMusic();
        return audio.getSfx();
    }

    @Override
    protected void setSliderValue(int sliderId, float value) {
        if (sliderId == MASTER) audio.setMaster(value);
        else if (sliderId == MUSIC) audio.setMusic(value);
        else audio.setSfx(value);
    }

    /** Save the volumes when we leave this screen. */
    @Override
    public void hide() {
        audio.save();
    }
}
