package entities;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import entities.menu.UiScreen;

/**
 * Victory screen displayed when the player completes the final level of the game.
 *
 * <p>Offers options to start a new run from Level 1, open level select, or
 * return to the main menu.</p>
 */
public final class GameWinScreen extends UiScreen {
    private Sound winSound;

    /**
     * Creates the victory screen and wires up its menu buttons.
     *
     * @param game the main game instance used to switch screens
     */
    public GameWinScreen(Main game, float time, boolean counted, int rank) {
        super(game, buildTitle(rank));

        String t = RunTimer.format(time);
        setSubtitle(counted ? "Congrats! You finished in " + t
            : "Finished in " + t + " (not ranked)");

        addButton("PLAY AGAIN", () -> game.startNewGame());
        addButton("LEADERBOARD", () -> game.showLeaderboard());
        addButton("LEVEL SELECT", () -> game.showLevelSelect());
        addButton("RETURN TO MENU", () -> game.showMenu());
    }

    private static String buildTitle(int rank) {
        if (rank == 1) return "YOU WIN! NEW BEST!";
        if (rank > 1) return "YOU WIN! RANK #" + rank;
        return "YOU WIN!";
    }

    @Override
    public void show() {
        winSound = Gdx.audio.newSound(Gdx.files.internal("Sounds/GameWin.ogg"));
        winSound.play(game.audio().sfxVolume() * 0.8f);
    }

    @Override
    public void dispose() {
        if (winSound != null) winSound.dispose();
        super.dispose();
    }
}
