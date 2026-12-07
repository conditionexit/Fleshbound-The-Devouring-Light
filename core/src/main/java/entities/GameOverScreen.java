package entities;

import entities.menu.LevelRegistry;
import entities.menu.UiScreen;

public final class GameOverScreen extends UiScreen {
    public GameOverScreen(Main game) {
        super(game, "GAME OVER");

        int level = game.currentLevel();
        if (LevelRegistry.isValid(level)) {
            addButton("RETRY", () -> game.startLevel(level));
        }
        addButton("LEVEL SELECT", () -> game.showLevelSelect());
        addButton("RETURN TO MENU", () -> game.showMenu());
    }
}
