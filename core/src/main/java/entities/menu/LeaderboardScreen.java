package entities.menu;

import com.badlogic.gdx.utils.Array;
import entities.Main;
import entities.RunTimer;

import java.text.SimpleDateFormat;
import java.util.Date;

/** Shows the player's 5 fastest full runs. */
public final class LeaderboardScreen extends UiScreen {
    private static final int SHOWN = 5;

    /**
     * Creates the leaderboard screen and populates up to the 5 fastest recorded
     * full runs from {@link SaveData}.
     *
     * @param game the main game instance used to read saved times and return to the menu
     */
    public LeaderboardScreen(Main game) {
        super(game, "BEST TIMES");

        Array<SaveData.Score> scores = game.save().leaderboard();
        if (scores.size == 0) {
            addLabel("NO TIMES YET");
        }
        SimpleDateFormat fmt = new SimpleDateFormat("dd.MM.yyyy");
        for (int i = 0; i < Math.min(SHOWN, scores.size); i++) {
            SaveData.Score s = scores.get(i);
            addLabel((i + 1) + ".  " + RunTimer.format(s.time) + "   " + fmt.format(new Date(s.date))); // grey text, not clickable
        }
        addButton("BACK", () -> game.showMenu());
    }
}
