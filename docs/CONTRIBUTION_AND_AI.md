# Contribution table (template — fill in honestly)


Team: Sueda Zeynep Yılmaz (250201049, number 94) and Melis Akduman (250201047, number 65).
In the table, Student A / Student B stand for the two of you. A suggested split (change it to what you really did):

| Task or module | Main contributor | Reviewer | Evidence |
|---|---|---|---|
| Model: Card, Deck, Pile hierarchy, GameState | Sueda |Melis | `calcsol/model/*`, ModelTest, commits |
| Rules: FoundationRule, ModularStepRule, SuitedStepRule (design exercise) | Sueda| Melis| rule classes, ModelTest rule tests |
| Moves, undo/redo, auto-play (Move, CardMove, CompositeMove, SolitaireGame) | Sueda| Melis | LogicTest |
| Hints and solver (HintStrategy, Quick/Lookahead, Solver) | Sueda| Melis | LogicTest, solver measurement |
| Storage (GameFileStore, HistoryCsvStore, AtomicFileWriter) | Sueda | Melis | StorageTest, sample-data/invalid |
| GUI: MainFrame, BoardPanel, CardPainter |Sueda| Melis| screenshots, listener code |
| GUI: History tab, NewGameDialog, Rules tab | Sueda | Melis| screenshots, G9–G13 |
| Report, UML, test table, video | both | both | report PDF, video |

Repository: https://github.com/melisakduman/CalculationSolitaire.

# AI-use statement (draft — adapt it)

Collaborative AI: Claude by Anthropic
During the development of this project, we used AI tools as supplementary resources to support our learning and implementation process.
Main purposes of AI use:
Brainstorming project ideas and planning the class structure.
Assisting with code development and implementation.
Understanding object-oriented programming concepts and unfamiliar methods.
Identifying errors and suggesting possible solutions during debugging.
Assisting with the graphical user interface (GUI) design.
Improving the organization and clarity of the project documentation.
Our contributions and verification:
We worked collaboratively throughout the development process.
We reviewed the AI-generated suggestions and adapted them according to our project requirements and course material.
We tested the functionality of the application and corrected identified errors.
We reviewed the code to understand its logic, structure, and functionality.
AI was used as a supporting tool throughout the project. 
Choosing between projects 65 and 94, planning the class design and the rules.
Generating a first version of the code, tests and documentation, based on our course material (Card/Deck example, polymorphism notes, Swing chapter).
Explaining concepts (beam search, SwingWorker, atomic file writing).
What we checked or corrected (replace with your own examples):
Ran all automated tests and the GUI workflows ourselves; recorded only results we obtained.
Verified the foundation sequences (+1..+4, modulo 13) by hand against the rules.
Measured the solver on seeds 1–40 ourselves.
We checked if the JUnit tests are correct and the reading was 72/72.
Each of us can explain the class hierarchy, the interfaces, the event handlers and the important methods.
