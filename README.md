# Calculation Solitaire — CS2001 Term Project

| | |
|---|---|
| Course | CS2001 Object-Oriented Programming |
| Team | Student 1: **Sueda Zeynep Yılmaz**, ID **250201049**, assigned number **94**<br>Student 2: **Melis Akduman**, ID **250201047**, assigned number **65** |
| Selected project | **Project 94 — Calculation Solitaire** |
| Language / GUI | Java, Swing (no external libraries at run time) |
| JDK | Developed and tested with **OpenJDK 21.0.13**; source/target level **Java 17** (`--release 17`), so JDK 17 or newer works |
| Test library | JUnit **4.13.2** + Hamcrest-core **1.3** (in `lib/`, only needed for the tests) |

## 1. What the program does

A complete desktop version of the single-player card game *Calculation* (Broken Intervals):

- Four foundations built in steps of +1, +2, +3 and +4 (modulo 13), four waste piles and a stock.
- Moves by **drag and drop**, by **click-then-click**, or by **double-click** (to a foundation).
- Unlimited **undo/redo**, **auto-play** (one undo step), live rule feedback in the status bar.
- **Hints** with two strategies: *Quick* (1 move ahead) and *Look-ahead* (bounded depth-first search). Hints use only visible cards.
- **Save / open** unfinished games, **unsaved-changes warning** on New / Open / Exit.
- **History & statistics** tab (sortable, filterable JTable, per-rule-set statistics).
- Two rule sets: **Classic** and **Suited (harder)**.

### Additional features (for the "up to 10% extra")
1. **Solver + replay**: a beam-search solver (runs in a `SwingWorker`, can be cancelled) that sees the hidden stock, finds a full solution and replays it move by move with adjustable speed. Games where it was used are marked *assisted*.
2. **Game numbers (seeds)**: every deal has a number; any deal can be replayed exactly (New Game dialog, or "Play this deal again" in the history).
3. **History and statistics** stored between sessions (win rate, best time, average foundation cards).
4. **Suited rule set** (each foundation must be a single suit) – added through the `FoundationRule` interface.
5. **Play hinted move** button and hint arrow on the board.

## 2. Build and run

Requirements: a JDK 17+ on the PATH (`java -version`, `javac -version`).

**Windows**
```
build.bat          (compiles, runs all tests, creates CalculationSolitaire.jar)
java -jar CalculationSolitaire.jar
```
**macOS / Linux**
```
./build.sh         (compiles, runs all tests, creates CalculationSolitaire.jar)
java -jar CalculationSolitaire.jar
```
`build.sh run` / `build.bat run` builds and starts the game.

**IntelliJ IDEA**: *File → Open* the project folder → mark `src/main/java` as *Sources Root* and `src/test/java` as *Test Sources Root* → *Project Structure → Libraries → + Java* → add the two jars in `lib/` → run `calcsol.CalculationSolitaireApp`. Tests: right-click `src/test/java` → *Run All Tests*.

**Eclipse**: *File → Import → General → Existing Projects into Workspace* → select this folder → *Finish*. The included `.project`, `.classpath` and `.settings/` already set the source folders, the JUnit jars, UTF-8 and Java 17 (do **not** add a `module-info.java`). Run `calcsol.CalculationSolitaireApp` (*Run As → Java Application*); tests: right-click `src/test/java` → *Run As → JUnit Test*.

### Running the tests by hand
```
javac --release 17 -encoding UTF-8 -d build/classes  (all files in src/main/java)
javac --release 17 -encoding UTF-8 -cp build/classes:lib/junit-4.13.2.jar:lib/hamcrest-core-1.3.jar -d build/test-classes (all files in src/test/java)
java -cp build/classes:build/test-classes:lib/junit-4.13.2.jar:lib/hamcrest-core-1.3.jar org.junit.runner.JUnitCore calcsol.AllTests
```
(Windows: use `;` instead of `:` in the class path.) Last run: **36 tests, all passed** (`OK (36 tests)`).

## 3. Sample workflow (for the demo video)

1. Start the program → a random Classic deal appears.
2. Drag the stock card onto a waste pile; click a waste card, then click a foundation.
3. Try an illegal move (waste → waste) → red message in the status bar, nothing changes.
4. Press **Hint**, then **Play it**. Switch the hint type to *Quick* and compare.
5. **Undo**, **Redo**, **Auto**.
6. *Game → Save* (`Ctrl+S`), then *Game → New Random Deal* (`F2`), then *Game → Open Saved Game* → the saved position returns.
7. Open `sample-data/invalid/illegal-move.calcsol` → a clear error; the current game is unchanged.
8. Press **Solve...** → confirm → **Replay** → the deal is won; see it in **History & Statistics**.
9. In the history, sort by a column, filter "Won only", select a row → **Play this deal again**; delete a row (confirmation).
10. Close the window with unsaved moves → Save / Don't save / Cancel.

## 4. Where data is stored

Folder: `<user home>/.calculation-solitaire/` (shown in *Help → About*). It can be changed with `java -Dcalcsol.dataDir=SOME_FOLDER -jar CalculationSolitaire.jar`.

| File | Format | Content |
|---|---|---|
| `history.csv` | CSV, UTF-8 | finished games |
| `settings.properties` | Java properties | player name, last rule set, hint type |
| `saves/*.calcsol` | key=value text, UTF-8 | saved games (default folder for Save) |

To see a filled history at once, copy `sample-data/sample-history.csv` to the data folder as `history.csv` (program closed).

### Save file format (`.calcsol`, version 1)
```
# comment
format=CALCSOL-SAVE
version=1
variant=CLASSIC            (CLASSIC or SUITED)
seed=20261209
player=Demo Öğrenci        (UTF-8; escapes: \\ \n \r \t)
elapsedSeconds=40
undoCount=0
hintCount=18
solverUsed=false
foundationCards=10         (check value)
moves=S>F1 S>W1 ... {W1>F3|S>F2}
```
Piles: `S` stock, `W1..W4` waste, `F1..F4` foundations; `{...|...}` is one auto-play step.
Only the seed and the moves are stored. **Loading deals the seed again and replays every move with the normal rule checks**, then compares `foundationCards`. Any problem (missing key, wrong number, unsupported version, illegal move, invalid UTF-8, file > 2 MB) is reported and the current game stays unchanged. Unknown keys are ignored.

### History file format (`history.csv`)
Header: `id,finishedAt,player,seed,variant,result,foundationCards,moves,seconds,assisted`.
Fields containing a comma, a quote or leading/trailing spaces are quoted; a quote inside is doubled (`"Zoë ""Z"", Test"`). Dates are ISO-8601. If the file is malformed, the program reports the line, starts with an empty history and **does not overwrite** the file in that session.

### Safe writing
All files are written to a temporary file in the same folder first and then moved over the old file (`AtomicFileWriter`), so a failed write never destroys the last valid file.

## 5. Architecture

```
calcsol
├── CalculationSolitaireApp      main(): creates the window on the event-dispatch thread
├── model    Card, Deck, Pile (abstract) + StockPile/WastePile/FoundationPile,
│            FoundationRule (interface) + ModularStepRule/SuitedStepRule, GameVariant,
│            GameState, Move (interface) + CardMove/CompositeMove, MoveCodec
├── logic    SolitaireGame (session, undo/redo), MoveGenerator, PositionEvaluator,
│            HintStrategy (interface) + QuickHintStrategy/LookaheadHintStrategy,
│            Solver, GameHistory, GameRecord, VariantStats, MoveResult, Hint
├── storage  GameFileStore, HistoryCsvStore, CsvFormat, AppSettings, AtomicFileWriter,
│            TextFiles, AppPaths, StorageException
└── gui      MainFrame, BoardPanel, CardPainter, HistoryPanel, HistoryTableModel,
             NewGameDialog, RulesPanel, BoardListener (interface)
```
The GUI never changes the game directly: event handlers call `SolitaireGame` methods, which validate first and change nothing on failure. All rules can be tested without the GUI.

UML class diagram: `docs/uml-class-diagram.png` (source `docs/uml-class-diagram.dot`, render with `dot -Tpng`).

### OOP requirements — where to find them
| Requirement | Where |
|---|---|
| Encapsulation | All fields private; `Pile.getCards()` returns an unmodifiable view; `pushUnchecked/popUnchecked` are package-private; constructors validate (`Card`, `GameRecord`, `SolitaireGame.validateName`). |
| Abstract class + 2 subclasses | `Pile` (shared id + card list) → `StockPile`, `WastePile`, `FoundationPile`. |
| Polymorphism | `CardMove.findProblem()` calls `to.canAccept(...)`, `from.allowsRemoval()`, `to.explainRejection(...)` through `Pile`; `BoardPanel.paintComponent` draws every pile via `getVisibleCards()`; `SolitaireGame.undo()` calls `Move.undo()` on whatever is on the stack; `MainFrame.showHint()` calls the selected `HintStrategy`. |
| Interfaces (2 implementations each) | `Move` (CardMove, CompositeMove), `HintStrategy` (Quick, Lookahead), `FoundationRule` (ModularStepRule, SuitedStepRule), plus `BoardListener`. |
| Composition | `GameState` owns 9 piles; `FoundationPile` has a `FoundationRule`; `SuitedStepRule` has a `ModularStepRule`; `CompositeMove` has a list of `Move`; `GameHistory` owns `GameRecord`s. Inheritance is used only for real is-a relations (a waste pile *is a* pile). |
| Private inner event-handler class | `MainFrame.ActionHandler implements ActionListener`, `NewGameDialog.DialogHandler implements ActionListener`, `HistoryPanel.HistoryHandler implements ActionListener`, `BoardPanel.BoardMouseHandler extends MouseAdapter`. |
| Layout managers | BorderLayout (frame, tabs), GridBagLayout (side panel, dialog), GridLayout (button rows), FlowLayout; no null layout; board scales with the window and sits in a JScrollPane. |
| JTable | History tab, with `TableRowSorter`, `RowFilter` and `convertRowIndexToModel` for actions. |
| EDT / SwingWorker | `SwingUtilities.invokeLater` in `main`; solver runs in `SwingWorker`; `javax.swing.Timer` for clock and replay. |
| Generics / collections / Map | `List<Move>`, `List<Card>`, `Map<String, Rectangle>` (board layout), `Map<GameVariant, VariantStats>` (statistics), Iterator in `GameHistory.removeById`. |

### Design-evaluation exercise (rule added through an existing abstraction)
The **Suited** rule set was added after the Classic game worked:
- **New class**: `SuitedStepRule implements FoundationRule` (reuses `ModularStepRule` by composition).
- **Changed**: `GameVariant` (new constant + one branch in `createRule`), `GameState.deal` (bases must have four different suits), `PositionEvaluator`/`Solver` (respect the suit when estimating needs).
- **Unchanged**: `FoundationPile`, `Pile` subclasses, `CardMove`, `CompositeMove`, `SolitaireGame`, all storage classes, `BoardPanel` (the foundation label shows the rule name via the interface).
- Tests re-run: all 36 pass; new tests `ruleImplementationsDifferOnlyInSuitCheck` and `suitedDealUsesFourDifferentSuits`.
- Measured result (40 deals, seeds 1–40, `Solver` with default limits): Classic **31/40** solutions found, Suited **0/40**. The Suited variant is therefore presented as a score challenge.

## 6. Known limitations
- The solver is a beam search: when it reports *no solution found* the deal may still be solvable. In our measurement it found solutions for 31 of 40 Classic deals (longest search ~1.8 s on the development machine).
- Statistics count a game when it is won, lost (no moves left) or discarded; a game that is saved and closed is not counted until it ends.
- Only one game is open at a time. The redo list is not saved (undo works for every move in a loaded file).
- Card graphics are drawn with Java 2D; suit symbols need a font with the ♠♥♦♣ characters (standard on Windows/macOS/Linux).
- The look-ahead hint is a heuristic; it does not guarantee a win.

## 7. Sample data
- `sample-data/sample-game-in-progress.calcsol` – valid saved game (18 moves).
- `sample-data/sample-history.csv` – fictional history with Unicode names and quoted fields.
- `sample-data/invalid/` – files for the error-handling tests: unsupported version, illegal move, inconsistent count, missing key, not a save file, invalid UTF-8, malformed CSV.

## 8. Third-party material
- JUnit 4.13.2 (Eclipse Public License 1.0) and Hamcrest-core 1.3 (BSD) – tests only.
- No images or code copied from other sources; card graphics are drawn by `CardPainter`.

## 9. Documents in `docs/`
- `uml-class-diagram.png/.svg/.dot` – UML class diagram.
- `TEST_CASES.md` – test-case table (automated and GUI).
- `CONTRIBUTION_AND_AI.md` – contribution table template and AI-use statement draft.
- `screenshots/` – GUI screenshots taken from the running program.
