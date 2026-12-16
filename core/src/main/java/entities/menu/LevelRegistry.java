package entities.menu;

/**
 * The list of levels in the game.
 * To add a new level, put its .tmx file in assets/ and add a line to LEVELS.
 *
 * @author zarifa
 */
public final class LevelRegistry {
    // Java concept (Utility Class):  Main uses this class to know what levels exist.
    // making the class final prevents inheritance (extends LevelRegistry is illegal)
    // Making the constructor private prevents anyone from writing new LevelRegistry().
    // Why?
    // Because there's no need to create objects of it—all its methods are static (belong to the class itself).

    /** One level: the name shown on the button and its .tmx file in assets/. */
    public static final class Level {
        public final String name; // hold the name of the level
        public final String file; // hold the file

        public Level(String name, String file) {
            this.name = name;
            this.file = file;
        }
    }

    private static final Level[] LEVELS = {
        new Level("LEVEL 1", "level1.properties"),
        new Level("LEVEL 2", "level2.properties"),
        new Level("LEVEL 3", "level3.properties"),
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
    } //
}
