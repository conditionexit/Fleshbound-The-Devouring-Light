package entities;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Screen;
import display.DisplaySettings;
import entities.menu.*;

/**
 * The start of the game. It switches between all screens: main menu, level
 * select, settings, pause, game over, victory, and the game itself ({@link GameScreen}).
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

    /**
     * Opens the game-over screen after the player dies.
     * Keeps {@code currentLevel} unchanged so the {@code RETRY} button can restart it.
     */
    public void showGameOver() {
        queue(new GameOverScreen(this));
    }

    /** Opens the victory screen after the player finishes the final level. */
    public void showGameWin() {
        queue(new GameWinScreen(this));
    }

    /**
     * Pauses the active {@link GameScreen} without disposing it and opens {@link PauseScreen}.
     * Keeping the screen in {@code pausedGame} freezes all level state in memory.
     */
    public void pauseGame() {
        if (getScreen() instanceof GameScreen) {
            pausedGame = (GameScreen) getScreen();
            queue(new PauseScreen(this));
        }
    }

    /**
     * Resumes the previously paused {@link GameScreen}, if one exists.
     */
    public void resumeGame() {
        if (pausedGame == null) return;
        // Clear pausedGame before queueing so render() knows this screen is active again
        // and properly disposes the PauseScreen we are leaving.
        GameScreen resume = pausedGame;
        pausedGame = null;
        queue(resume);
    }

    /** Disposes the stored paused {@link GameScreen} when starting a fresh level. */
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

    /**
     * "CONTINUE" button: resumes the paused game if one is in progress,
     * otherwise opens the last level the player played (restoring saved progress).
     */
    public void continueGame() {
        if (pausedGame != null) {
            resumeGame();
            return;
        }
        openLevel(save.lastLevel());
    }

    /**
     * Starts level number {@code index} from the beginning and saves it for "CONTINUE".
     * Any previously paused run or saved mid-level progress is cleared before loading.
     *
     * @param index 0-based level index in {@link LevelRegistry}
     */
    public void startLevel(int index) {
        if (!LevelRegistry.isValid(index)) return;
        discardPausedGame();
        save.clearProgress();
        openLevel(index);
    }

    private void openLevel(int index) {
        if (!LevelRegistry.isValid(index)) return;
        discardPausedGame();
        currentLevel = index;
        save.recordStarted(index);
        queue(new GameScreen(this, LevelRegistry.get(index).file, index));
    }

    /**
     * Returns the 0-based index of the currently active level, or {@code -1} when in a menu.
     *
     * @return current level index, or {@code -1}
     */
    public int currentLevel() { return currentLevel; }

    /**
     * Advances to the next level in {@link LevelRegistry}, or opens
     * {@link GameWinScreen} if the player just completed the final level.
     */
    public void nextLevel() {
        // Level 1 (0) -> Level 2 (1) -> Level 3 (2) -> no Level 4 (3), so show GameWinScreen.
        if (currentLevel >= 0 && LevelRegistry.isValid(currentLevel + 1)) startLevel(currentLevel + 1);
        else showGameWin();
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
            if (pending instanceof GameScreen) audio.playMusic(AudioManager.GAME_MUSIC);
            else if (pending instanceof PauseScreen) audio.playMusic(AudioManager.PAUSE_MUSIC);
            else audio.playMusic(AudioManager.MENU_MUSIC);
            setScreen(pending); // calls hide() on the old screen and show() on the new one
            pending = null;
            // Do not dispose the old screen if we just tucked it into pausedGame to resume later.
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
        // Avoid double-disposing if pausedGame happens to also be the current screen.
        if (pausedGame != null && pausedGame != current) pausedGame.dispose();
        if (pending != null) pending.dispose();
        if (audio != null) audio.dispose();
    }
}
