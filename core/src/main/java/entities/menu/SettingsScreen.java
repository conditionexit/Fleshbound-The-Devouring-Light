package entities.menu;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import display.DisplaySettings;
import entities.Main;

/** The settings menu: volume sliders, mute, window size and fullscreen. */
public final class SettingsScreen extends UiScreen {
    // Slider ids, so getSliderValue / setSliderValue know which volume is meant.
    private static final int MASTER = 0, MUSIC = 1, SFX = 2;

    private final AudioManager audio;
    private final boolean fromPause;

    public SettingsScreen(Main game, boolean fromPause) {
        super(game, "SETTINGS");
        this.fromPause = fromPause;
        audio = game.audio();
        rebuild();
    }

    /** Rebuilds the menu rows so toggle labels show the latest values. */
    private void rebuild() {
        clearItems();

        addSlider("MASTER", MASTER);
        addSlider("MUSIC", MUSIC);
        addSlider("SFX", SFX);

        addButton(audio.isMuted() ? "MUTE: ON" : "MUTE: OFF", () -> {
            audio.setMuted(!audio.isMuted());
            rebuild();
        });

        boolean fullscreen = DisplaySettings.isFullscreen();
        DisplaySettings.Mode mode = DisplaySettings.current();
        addButton(fullscreen ? "RESOLUTION: FULLSCREEN" : "RESOLUTION: " + mode.w + "x" + mode.h, () -> {
            if (DisplaySettings.isFullscreen()) DisplaySettings.setFullscreen(false);
            else DisplaySettings.nextMode();
            rebuild();
        });

        addButton(fullscreen ? "FULLSCREEN: ON" : "FULLSCREEN: OFF", () -> {
            DisplaySettings.setFullscreen(!DisplaySettings.isFullscreen());
            rebuild();
        });

        addButton("BACK", () -> game.showMenu());
    }

    @Override
    public void render(float delta) {
        if (fromPause && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            game.resumeGame();
            return;
        }
        super.render(delta);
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
