package entities;

import entities.menu.LevelRegistry;
import entities.menu.UiScreen;

public final class GameWinScreen extends UiScreen {
    public GameWinScreen(Main game) {
        super(game, "YOU WIN!");

        addButton("PLAY AGAIN", () -> game.startNewGame());
        addButton("LEVEL SELECT", () -> game.showLevelSelect());
        addButton("RETURN TO MENU", () -> game.showMenu());
    }
}
