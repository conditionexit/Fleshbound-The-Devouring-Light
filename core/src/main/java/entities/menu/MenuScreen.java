package entities.menu;

import com.badlogic.gdx.Gdx;
import entities.Main;

/** The main menu shown when the game opens. */
public class MenuScreen extends UiScreen {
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
