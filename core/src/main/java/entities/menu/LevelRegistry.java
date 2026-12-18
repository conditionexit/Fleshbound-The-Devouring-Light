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

    /** One level: the name shown on the button and its map file in {@code assets/}. */
    public static final class Level {
        /** Display name shown on the level select button. */
        public final String name; // hold the name of the level
        /** Map file name inside {@code assets/}. */
        public final String file; // hold the file

        /**
         * Creates a level registry entry.
         *
         * @param name display label shown in menus
         * @param file map file name inside {@code assets/}
         */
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

    /** Utility class; do not instantiate. */
    private LevelRegistry() {
    }

    /**
     * Returns the total number of registered levels.
     *
     * @return level count
     */
    public static int count() {
        return LEVELS.length;
    }

    /**
     * Returns the {@link Level} entry at {@code index}.
     *
     * @param index 0-based level index
     * @return the corresponding {@link Level}
     * @throws ArrayIndexOutOfBoundsException if {@code index} is not valid
     */
    public static Level get(int index) {
        return LEVELS[index];
    }

    /**
     * Returns whether {@code index} is a valid 0-based level index.
     *
     * @param index candidate level index
     * @return {@code true} if {@code 0 <= index < count()}
     */
    public static boolean isValid(int index) {
        return index >= 0 && index < LEVELS.length;
    } //
}
