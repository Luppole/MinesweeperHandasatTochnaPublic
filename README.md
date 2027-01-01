# Minesweeper for Android

Minesweeper with a pixel art look. Every board can be solved by thinking, so you never lose to a guess. It began as my final software engineering project in high school.

![The home screen, a game with a hint, a won game, a replay and the shop](docs/screens.png)

## What it does

- **No guessing.** The first tile is always safe, and a solver checks each board before you get it.
- **Hints that explain.** A hint marks tiles that are surely safe, and the numbers that prove it.
- **Replays.** Watch a finished game again, move by move. It counts your guesses, and for each one it shows the tiles that the numbers proved to be safe.
- **Play against a friend.** After a game you can send a code such as `K7QM-2PXA`. Your friend gets the same mines and the same start.
- **Board of the day.** Everybody gets the same one, and wins on days in a row are counted.
- **Points and a shop.** Wins bring points that buy hints, a mine detector and a shield.
- **Several players** on one phone, each with records, numbers, achievements and past games.
- A game that you leave waits for you, and the board turns with the phone.
- It works with a screen reader and with a keyboard.

It needs no account and no internet. Everything stays on the phone.

## Levels

| Level | Board | Mines | Points for a win |
| --- | --- | --- | --- |
| Easy | 8 x 8 | 10 | 1000 minus the seconds |
| Medium | 10 x 14 | 23 | 2 times (2000 minus the seconds) |
| Hard | 12 x 20 | 45 | 3 times (3000 minus the seconds) |

## Build it

Open the folder in Android Studio, or run:

```sh
./gradlew installDebug
```

It runs on Android 8 and newer.

## How it works

| File | What it does |
| --- | --- |
| [`Board`](app/src/main/java/io/github/luppole/minesweeper/Board.java) | The rules of one game |
| [`Solver`](app/src/main/java/io/github/luppole/minesweeper/Solver.java) | Plays by logic alone. It checks new boards and finds hints |
| [`Code`](app/src/main/java/io/github/luppole/minesweeper/Code.java) | Turns a board into a short code and back, and notices typing mistakes |
| [`Player`](app/src/main/java/io/github/luppole/minesweeper/Player.java) | Points, items, records and past games |
| [`Replay`](app/src/main/java/io/github/luppole/minesweeper/Replay.java) | Plays the saved moves again and finds the guesses |
| [`BoardView`](app/src/main/java/io/github/luppole/minesweeper/BoardView.java) | Draws the board and turns touches into tiles |

A new board is shuffled until the solver can finish it from the first tile. On a computer this takes about 2 milliseconds for a hard board.

## Development

```sh
./gradlew testDebugUnitTest lintDebug
```

The tests solve boards of every level and play on the real screens. `./gradlew testDebugUnitTest -Dscreenshots=/some/folder` also saves pictures of the screens.

## The school project

The [first version](https://github.com/Luppole/MinesweeperHandasatTochnaPublic/tree/f913295) used Firebase for accounts, friends and a shared leaderboard. That database no longer exists, so this version keeps the players on the phone and uses codes between friends.

## Credits

Graphics by Uri Bashkin. Music by Jorel.

## License

[MIT](LICENSE)
