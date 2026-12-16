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
    public GameWinScreen(Main game, float time, boolean counted, int rank) {
        super(game, rank == 1 ? "YOU WIN! NEW BEST!" : rank > 1 ? "YOU WIN! RANK #" + rank : "YOU WIN!");

        String t = RunTimer.format(time);
        setSubtitle(counted ? "Congrats! You finished in " + t
            : "Finished in " + t + " (not ranked)");

        addButton("PLAY AGAIN", () -> game.startNewGame());
        addButton("LEADERBOARD", () -> game.showLeaderboard());
        addButton("LEVEL SELECT", () -> game.showLevelSelect());
        addButton("RETURN TO MENU", () -> game.showMenu());
    }
}
