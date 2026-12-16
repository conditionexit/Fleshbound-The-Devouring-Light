package entities.menu;

import entities.Main;

/** Shows all levels. Locked levels are grey and cannot be clicked. */
public final class LevelSelectScreen extends UiScreen {
    public LevelSelectScreen(Main game) {
        super(game, "SELECT LEVEL");

        for (int i = 0; i < LevelRegistry.count(); i++) {
            final int index = i;
            boolean unlocked = game.save().isUnlocked(i);
            String label = LevelRegistry.get(i).name;
            if (!unlocked) label += " (LOCKED)";
            addButton(label, unlocked, () -> game.startLevel(index));
            addButton(label, unlocked, () -> game.startPracticeLevel(index));
        }
        addButton("BACK", () -> game.showMenu());

    }
}
