package entities.menu;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import entities.Main;

/**
 * Pause menu shown when the player presses {@code ESC} during gameplay.
 *
 * <p>While this screen is active, the underlying {@link entities.GameScreen}
 * is kept alive in {@link Main} so clicking {@code CONTINUE} (or pressing
 * {@code ESC} again) resumes the level from the exact same state.</p>
 */
public final class PauseScreen extends UiScreen {

    /**
     * Creates the pause menu and wires up its buttons.
     *
     * @param game the main game instance used to resume or switch screens
     */
    public PauseScreen(Main game) {
        super(game, "PAUSED");
        addButton("CONTINUE", () -> game.resumeGame());
        addButton("LEVEL SELECT", () -> game.showLevelSelect());
        addButton("RETURN TO MENU", () -> game.showMenu());
        addButton("QUIT", () -> Gdx.app.exit());
    }

    /**
     * Renders the pause menu and intercepts {@code ESC} to resume gameplay.
     *
     * @param delta time in seconds since the last frame
     */
    @Override
    public void render(float delta) {
        // Intercept ESC before UiScreen.render(), which would otherwise jump to the main menu.
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            game.resumeGame();
            return;
        }
        super.render(delta);
    }
}
