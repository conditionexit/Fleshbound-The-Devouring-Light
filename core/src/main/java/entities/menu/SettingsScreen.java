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

    /**
     * Creates the settings screen and populates its sliders and display toggles.
     *
     * @param game      the main game instance used to read audio and switch screens
     * @param fromPause {@code true} if opened from {@link PauseScreen} so {@code ESC} resumes gameplay
     */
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

    /**
     * Renders the settings menu and intercepts {@code ESC} to resume gameplay
     * when this screen was opened from the pause menu.
     *
     * @param delta elapsed time since the last frame, in seconds
     */
    @Override
    public void render(float delta) {
        if (fromPause && Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            game.resumeGame();
            return;
        }
        super.render(delta);
    }

    /**
     * Returns the current audio volume for the given slider ID.
     *
     * @param sliderId one of {@code MASTER}, {@code MUSIC}, or {@code SFX}
     * @return current volume in {@code [0, 1]}
     */
    @Override
    protected float getSliderValue(int sliderId) {
        if (sliderId == MASTER) return audio.getMaster();
        if (sliderId == MUSIC) return audio.getMusic();
        return audio.getSfx();
    }

    /**
     * Updates the audio volume corresponding to {@code sliderId}.
     *
     * @param sliderId one of {@code MASTER}, {@code MUSIC}, or {@code SFX}
     * @param value    new volume in {@code [0, 1]}
     */
    @Override
    protected void setSliderValue(int sliderId, float value) {
        if (sliderId == MASTER) audio.setMaster(value);
        else if (sliderId == MUSIC) audio.setMusic(value);
        else audio.setSfx(value);
    }

    /** Persists the current audio volume settings to disk when leaving this screen. */
    @Override
    public void hide() {
        audio.save();
    }
}
