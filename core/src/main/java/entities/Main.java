package entities;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Screen;
import display.DisplaySettings;
import entities.menu.*;

/**
 * The start of the game. It switches between the screens: main menu, level
 * select, settings and the game itself ({@link GameScreen}).
 *
 * <p>The music (AudioManager) and save file (SaveData) are made once here and
 * shared by all screens, so the music keeps playing when the screen changes.</p>
 */
public class Main extends Game {
    private AudioManager audio;
    private SaveData save;
    private Screen pending; // the screen we switch to at the start of the next frame
    private GameScreen pausedGame; // kept alive while paused so CONTINUE resumes it

    // Number of the level being played, or -1 when we are in a menu.
    private int currentLevel = -1;

    @Override
    public void create() {
        DisplaySettings.load();
        audio = new AudioManager();
        save = new SaveData();
        audio.playMusic();
        showMenu();
    }

    public AudioManager audio() { return audio; }

    public SaveData save() { return save; }

    // ---------- going to other screens ----------

    public void showMenu() {
        currentLevel = -1;
        queue(new MenuScreen(this));
    }

    public void showLevelSelect() {
        currentLevel = -1;
        queue(new LevelSelectScreen(this));
    }

    public void showSettings() {
        queue(new SettingsScreen(this));
    }

    public void showGameOver() {
        queue(new GameOverScreen(this));
    }

    public void showGameWin() {
        queue(new GameWinScreen(this));
    }

    public void pauseGame() {
        if (getScreen() instanceof GameScreen) {
            pausedGame = (GameScreen) getScreen();
            queue(new PauseScreen(this));
        }
    }

    public void resumeGame() {
        if (pausedGame == null) return;
        GameScreen resume = pausedGame;
        pausedGame = null;
        queue(resume);
    }

    private void discardPausedGame() {
        if (pausedGame != null) {
            pausedGame.dispose();
            pausedGame = null;
        }
    }

    /** "START GAME" button: starts from level 1. */
    public void startNewGame() {
        startLevel(0);
    }

    /** "CONTINUE" button: opens the level the player played last. */
    public void continueGame() {
        if (pausedGame != null) {
            resumeGame();
            return;
        }
        startLevel(save.lastLevel());
    }

    /** Starts level number {@code index} and saves it for "CONTINUE". */
    public void startLevel(int index) {
        if (!LevelRegistry.isValid(index)) return;
        discardPausedGame();
        currentLevel = index;
        save.recordStarted(index);
        queue(new GameScreen(this, LevelRegistry.get(index).file));
    }

    public int currentLevel() { return currentLevel; }

    /** Goes to the next level, or to level select after the last level. */
    public void nextLevel() {
        if (currentLevel >= 0 && LevelRegistry.isValid(currentLevel + 1)) startLevel(currentLevel + 1);
        else showGameWin();

        /*
        *   Finish Level 1 (0) → isValid(1) is true → loads Level 2
  •         Finish Level 2 (1) → isValid(2) is true → loads Level 3
  •         Finish Level 3 (2) → isValid(3) is false → opens GameWinScreen
        * */


    }

    /**
     * We do not switch screens right away. A button click happens inside the
     * old screen's render(), and deleting that screen while it is still
     * drawing would crash. So we remember the new screen and switch in render().
     */
    private void queue(Screen next) {
        if (pending != null) pending.dispose(); // two requests in one frame: the last one wins
        pending = next;
    }

    // ---------- libGDX methods ----------

    @Override
    public void render() {
        if (pending != null) {
            Screen old = getScreen();
            setScreen(pending); // calls hide() on the old screen and show() on the new one
            pending = null;
            if (old != null && old != pausedGame) old.dispose();
        }
        super.render(); // draws the current screen
    }

    @Override
    public void dispose() {
        Screen current = getScreen();
        super.dispose();
        Shadow.dispose();
        if (current != null) current.dispose();
        if (pausedGame != null && pausedGame != current) pausedGame.dispose();
        if (pending != null) pending.dispose();
        if (audio != null) audio.dispose();
    }
}
