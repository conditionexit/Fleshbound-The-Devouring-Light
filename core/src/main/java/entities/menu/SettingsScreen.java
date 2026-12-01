package entities.menu;

import display.DisplaySettings;
import entities.Main;

public final class SettingsScreen extends UiScreen {
    public SettingsScreen(Main game) {
        super(game, "SETTINGS");
        AudioManager audio = game.audio();

        addSlider("MASTER", audio::getMaster, v -> audio.setMaster((float) v), audio::save);
        addSlider("MUSIC", audio::getMusic, v -> audio.setMusic((float) v), audio::save);
        addSlider("SFX", audio::getSfx, v -> audio.setSfx((float) v), audio::save);
        addButton(() -> audio.isMuted() ? "MUTE: ON" : "MUTE: OFF", () -> {
            audio.setMuted(!audio.isMuted());
            audio.save();
        });
        addButton(() -> DisplaySettings.isFullscreen()
            ? "RESOLUTION: FULLSCREEN"
            : "RESOLUTION: " + DisplaySettings.current().w + "x" + DisplaySettings.current().h,
            () -> {
                if (DisplaySettings.isFullscreen()) DisplaySettings.setFullscreen(false);
                else DisplaySettings.nextMode();
            });
        addButton(() -> DisplaySettings.isFullscreen() ? "FULLSCREEN: ON" : "FULLSCREEN: OFF",
            () -> DisplaySettings.setFullscreen(!DisplaySettings.isFullscreen()));
        addButton("BACK", game::showMenu);
    }

    @Override
    public void hide() {
        game.audio().save();
    }
}
