# No-Vacancy

No-Vacancy is a small maze game made for our Fundamentals of Programming project at AZSET. The goal is to get through each level, avoid traps and enemies, collect the key, and reach the exit.

## Running the game

You need JDK 21. From the project folder, run:

```bash
./gradlew lwjgl3:run
```

On Windows, use `gradlew.bat lwjgl3:run` instead. Gradle downloads the required libraries the first time it runs.

## Controls

- `W`, `A`, `S`, `D` — move
- `Esc` — pause or resume

## What is included

The game has three levels, a level selection menu, settings for audio and display, and pause, game over, and victory screens. During a level, the player can find a key and health potions while avoiding traps and enemies. Progress and settings are saved locally.

Levels are currently Tiled `.tmx` maps kept in the `assets` folder. The three level files are listed in the game's level registry.

## Project layout

- `core/` — game screens, gameplay, and shared code
- `lwjgl3/` — desktop launcher
- `assets/` — maps, images, and audio

## Notes

Movement uses WASD, and the available levels are set in code. The game does not currently load `.properties` maps or custom key bindings.

The project code is under the MIT License; see [LICENSE](LICENSE). Asset sources and individual asset licenses have not yet been collected in this repository.
