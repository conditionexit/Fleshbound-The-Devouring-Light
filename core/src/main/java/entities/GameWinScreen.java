package entities;

import entities.menu.UiScreen;

/**
 * Victory screen displayed when the player completes the final level of the game.
 *
 * <p>Offers options to start a new run from Level 1, open level select, or
 * return to the main menu.</p>
 */
public final class GameWinScreen extends UiScreen {

    /**
     * Creates the victory screen and wires up its menu buttons.
     *
     * @param game the main game instance used to switch screens
     */
    public GameWinScreen(Main game) {
        super(game, "YOU WIN!");
        setSubtitle("But at what cost?");

        addButton("PLAY AGAIN", () -> game.startNewGame());
        addButton("LEVEL SELECT", () -> game.showLevelSelect());
        addButton("RETURN TO MENU", () -> game.showMenu());
    }
}
