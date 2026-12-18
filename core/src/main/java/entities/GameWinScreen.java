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
     * Creates the victory screen, formats the finish time and rank subtitle,
     * and wires up its menu buttons.
     *
     * @param game    the main game instance used to switch screens
     * @param time    total elapsed run time in seconds
     * @param counted {@code true} if the run qualified for leaderboard ranking
     * @param rank    1-based leaderboard rank, or {@code -1} if unranked/outside top 10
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

    /**
     * Builds the victory banner title based on the achieved leaderboard rank.
     *
     * @param rank 1-based leaderboard rank, or {@code <= 0} if unranked
     * @return title string displayed at the top of the victory screen
     */
    private static String buildTitle(int rank) {
        if (rank == 1) return "YOU WIN! NEW BEST!";
        if (rank > 1) return "YOU WIN! RANK #" + rank;
        return "YOU WIN!";
    }

    /** Loads and plays the victory sound effect when this screen becomes active. */
    @Override
    public void show() {
        winSound = Gdx.audio.newSound(Gdx.files.internal("Sounds/GameWin.ogg"));
        winSound.play(game.audio().sfxVolume() * 0.8f);
    }

    /** Frees the victory sound effect and underlying UI rendering resources. */
    @Override
    public void dispose() {
        if (winSound != null) winSound.dispose();
        super.dispose();
    }
}
