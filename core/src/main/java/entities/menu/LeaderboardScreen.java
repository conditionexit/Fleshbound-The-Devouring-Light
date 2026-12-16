package entities.menu;

import com.badlogic.gdx.utils.Array;
import entities.Main;
import entities.RunTimer;

import java.text.SimpleDateFormat;
import java.util.Date;

/** Shows the player's 5 fastest full runs. */
public final class LeaderboardScreen extends UiScreen {
    private static final int SHOWN = 5;

    public LeaderboardScreen(Main game) {
        super(game, "BEST TIMES");

        Array<SaveData.Score> scores = game.save().leaderboard();
        if (scores.size == 0) {
            addButton("NO TIMES YET", false, () -> { });
        }
        SimpleDateFormat fmt = new SimpleDateFormat("dd.MM.yyyy");
        for (int i = 0; i < Math.min(SHOWN, scores.size); i++) {
            SaveData.Score s = scores.get(i);
            addButton((i + 1) + ".  " + RunTimer.format(s.time) + "   " + fmt.format(new Date(s.date)),
                false, () -> { }); // disabled = grey text, not clickable
        }
        addButton("BACK", () -> game.showMenu());
    }
}
