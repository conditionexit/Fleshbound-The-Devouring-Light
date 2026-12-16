package entities.menu;

/**
 * The list of levels in the game.
 * To add a new level, put its .tmx file in assets/ and add a line to LEVELS.
 *
 * @author zarifa
 */
public final class LevelRegistry {

    /** One level: the name shown on the button and its .tmx file in assets/. */
    public static final class Level {
        public final String name;
        public final String file;

        public Level(String name, String file) {
            this.name = name;
            this.file = file;
        }
    }

    private static final Level[] LEVELS = {
        new Level("LEVEL 1", "level1.tmx"),
        new Level("LEVEL 2", "level2.tmx"),
        new Level("LEVEL 3", "level3.tmx"),
    };

    private LevelRegistry() {
    }

    public static int count() {
        return LEVELS.length;
    }

    public static Level get(int index) {
        return LEVELS[index];
    }

    /** True if {@code index} is a real level number (0 to count - 1). */
    public static boolean isValid(int index) {
        return index >= 0 && index < LEVELS.length;
    }
}
