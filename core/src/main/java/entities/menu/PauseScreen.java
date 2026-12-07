package entities.menu;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import entities.Main;

/** Shown when the player presses ESC during gameplay. */
public final class PauseScreen extends UiScreen {
    public PauseScreen(Main game) {
        super(game, "PAUSED");
        addButton("CONTINUE", () -> game.resumeGame());
        addButton("LEVEL SELECT", () -> game.showLevelSelect());
        addButton("RETURN TO MENU", () -> game.showMenu());
        addButton("QUIT", () -> Gdx.app.exit());
    }

    /** Pressing ESC again resumes the game instead of going to the main menu. */
    @Override
    public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            game.resumeGame();
            return;
        }
        super.render(delta);
    }
}
