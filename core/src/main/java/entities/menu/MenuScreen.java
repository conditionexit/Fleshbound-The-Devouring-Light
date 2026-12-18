package entities.menu;

import com.badlogic.gdx.Gdx;
import entities.Main;

/** The main menu shown when the game opens. */
public class MenuScreen extends UiScreen {
    /**
     * Creates the main menu and wires up navigation buttons, showing
     * {@code CONTINUE} only when saved progress exists.
     *
     * @param game the main game instance used to launch levels and switch screens
     */
    public MenuScreen(Main game) {
        super(game, "FLESHBOUND");
        addButton("START GAME", () -> game.startNewGame());
        if (game.save().hasSave()) {
            addButton("CONTINUE", () -> game.continueGame());
        }
        addButton("LEVELS", () -> game.showLevelSelect());
        addButton("LEADERBOARD", () -> game.showLeaderboard());
        addButton("SETTINGS", () -> game.showSettings());
        addButton("QUIT", () -> Gdx.app.exit());
    }
}
