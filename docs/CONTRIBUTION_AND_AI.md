# Contribution table (template — fill in honestly)

Both students must implement, test and document parts of the project and be able to explain all of it.
Team: Sueda Zeynep Yılmaz (250201049, number 94) and Melis Akduman (250201047, number 65).
In the table, Student A / Student B stand for the two of you. A suggested split (change it to what you really did):

| Task or module | Main contributor | Reviewer | Evidence |
|---|---|---|---|
| Model: Card, Deck, Pile hierarchy, GameState | Student A | Student B | `calcsol/model/*`, ModelTest, commits |
| Rules: FoundationRule, ModularStepRule, SuitedStepRule (design exercise) | Student B | Student A | rule classes, ModelTest rule tests |
| Moves, undo/redo, auto-play (Move, CardMove, CompositeMove, SolitaireGame) | Student A | Student B | LogicTest |
| Hints and solver (HintStrategy, Quick/Lookahead, Solver) | Student B | Student A | LogicTest, solver measurement |
| Storage (GameFileStore, HistoryCsvStore, AtomicFileWriter) | Student A | Student B | StorageTest, sample-data/invalid |
| GUI: MainFrame, BoardPanel, CardPainter | Student B | Student A | screenshots, listener code |
| GUI: History tab, NewGameDialog, Rules tab | Student A | Student B | screenshots, G9–G13 |
| Report, UML, test table, video | both | both | report PDF, video |

Repository: [link to your Git repository]. Commit your work regularly in your own names.

# AI-use statement (draft — adapt it)

Tools used: Claude (Anthropic).

Main purposes:
- Choosing between projects 65 and 94, planning the class design and the rules.
- Generating a first version of the code, tests and documentation, based on our course material (Card/Deck example, polymorphism notes, Swing chapter).
- Explaining concepts (beam search, SwingWorker, atomic file writing).

What we checked or corrected (replace with your own examples):
- Ran all automated tests and the GUI workflows ourselves; recorded only results we obtained.
- Verified the foundation sequences (+1..+4, modulo 13) by hand against the rules.
- Measured the solver on seeds 1–40 ourselves.
- [Your own example: a change you made, a bug you found, a part you rewrote.]

Each of us can explain the class hierarchy, the interfaces, the event handlers and the important methods.
