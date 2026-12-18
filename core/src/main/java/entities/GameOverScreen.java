package entities;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import entities.menu.LevelRegistry;
import entities.menu.UiScreen;

/**
 * Screen displayed when the player loses all lives in a level.
 *
 * <p>Offers options to retry the current level, open level select, or return
 * to the main menu.</p>
 */
public final class GameOverScreen extends UiScreen {
    private Sound deathSound;

    /**
     * Creates the game-over screen and wires up its menu buttons.
     *
     * @param game the main game instance used to switch screens and read the current level
     */
    public GameOverScreen(Main game) {
        super(game, "GAME OVER");

        // Only show RETRY if we know which valid level the player just died on.
        int level = game.currentLevel();
        if (LevelRegistry.isValid(level)) {
            addButton("RETRY", () -> game.startLevel(level));
        }
        addButton("LEVEL SELECT", () -> game.showLevelSelect());
        addButton("RETURN TO MENU", () -> game.showMenu());
    }

    /** Loads and plays the death sound effect when this screen becomes active. */
    @Override
    public void show() {
        deathSound = Gdx.audio.newSound(Gdx.files.internal("Sounds/DeathSound.ogg"));
        deathSound.play(game.audio().sfxVolume() * 0.8f);
    }

    /** Frees the death sound effect and underlying UI rendering resources. */
    @Override
    public void dispose() {
        if (deathSound != null) deathSound.dispose();
        super.dispose();
    }
}
