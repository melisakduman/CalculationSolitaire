# Test cases

**Automated tests** (JUnit 4, `calcsol.AllTests`, 36 test methods). The table lists the main ones.
"Actual" = result of running `build.sh` on the final version (JUnit output: `OK (36 tests)`).
**Re-run them yourselves before submitting and update this column if anything changes.**

| # | Type | Test (class.method) | Setup / input | Expected | Actual | Pass |
|---|---|---|---|---|---|---|
| T1 | Core, normal | ModelTest.cardCodeRoundTrip | all 52 cards → code → card | same card back | same card | ✔ |
| T2 | Core, invalid | ModelTest.cardRejectsInvalidValue | `new Card(14, SPADES)` | IllegalArgumentException | exception thrown | ✔ |
| T3 | Core, boundary | ModelTest.modularRuleProducesClassicSequenceEndingWithKing | +3 rule from 3 | 3,6,9,Q,2,5,8,J,A,4,7,10,K | as expected | ✔ |
| T4 | Interface impls | ModelTest.ruleImplementationsDifferOnlyInSuitCheck | top 5♥, candidates 7♥/7♠/6♥ | Modular accepts 7♥,7♠; Suited only 7♥; nobody 6♥ | as expected | ✔ |
| T5 | Overridden methods | ModelTest.pileSubclassesOverrideBehaviour | stock/waste/foundation via `Pile` refs | stock rejects, waste accepts only from stock, foundation not removable | as expected | ✔ |
| T6 | Encapsulation | ModelTest.pileCardListIsReadOnly | `getCards().clear()` | UnsupportedOperationException | thrown | ✔ |
| T7 | Core, normal | ModelTest.dealHasBasesAndFullStock / sameSeedGivesSameDeal | seed 123 / 777 | A,2,3,4 bases, 48 stock, same seed = same order | as expected | ✔ |
| T8 | Invalid op. | ModelTest.illegalMoveChangesNothing | move F1→W1 | IllegalMoveException, state unchanged | as expected | ✔ |
| T9 | Interface impls | ModelTest.cardMoveUndoRestoresPosition / compositeMoveRollsBackOnFailure | S→W3 then undo; composite with illegal 2nd part | position restored; composite rolled back | as expected | ✔ |
| T10 | Logic, repeated ops | LogicTest.legalMoveIsCountedAndCanBeUndoneAndRedone | move, undo, redo | counts 1/0/1, same card positions | as expected | ✔ |
| T11 | Invalid input | LogicTest.invalidActionsGiveMessagesAndChangeNothing | undo with empty history, move from empty pile, unknown pile "X9" | failure messages, 0 moves, not modified | as expected | ✔ |
| T12 | Logic | LogicTest.autoPlayIsOneUndoStep | play until a foundation move exists, Auto, Undo | +1 move, one undo restores all | as expected | ✔ |
| T13 | Both strategies | LogicTest.bothHintStrategiesSuggestLegalMoves | 15 hinted moves per strategy | every hint legal and executable | as expected | ✔ |
| T14 | Solver | LogicTest.solverFindsVerifiedSolution / solverStopsAtNodeLimit | seed 4; limit 10 nodes | SOLVED + verified win; LIMIT_REACHED | as expected | ✔ |
| T15 | Save/reload | StorageTest.saveAndLoadRestoresTheSameGame | played game, name "Şule Öz" | same seed, moves, counters, piles, Unicode name; no temp file left | as expected | ✔ |
| T16 | Malformed files | StorageTest.unsupportedVersionIsReported / tamperedMoveIsReported / malformedNumberAndMissingKeyAreReported / missingFileIsReported | edited save texts | StorageException with specific message | as expected | ✔ |
| T17 | CSV special chars | StorageTest.historyRoundTripWithSpecialCharacters / csvQuotingRoundTrip | name `Ece "Ace", Çağ` | identical after reload | as expected | ✔ |
| T18 | First use / malformed | StorageTest.historyFirstUseAndMalformedFile | missing file; WON with 30 cards | empty history; error naming line 2 | as expected | ✔ |
| T19 | Write failure | StorageTest.failedWriteKeepsOldFile | write into a path whose folder is a file | StorageException, old file unchanged | as expected | ✔ |

**GUI workflow tests** (manual). We ran all GUI tests by hand on the final build. Screenshots are in docs/screenshots/.
**Repeat them by hand for the report/video and fill in your own results.**

| # | Workflow | Steps | Expected | Actual | Pass |
|---|---|---|---|---|---|
| G1 | Drag & drop | drag stock card onto Waste 1 | card moves, Moves = 1 | card moved (03) | ✔ |
| G2 | Click-click | click stock, click Waste 2 | yellow selection + green targets, then move | as expected | ✔ |
| G3 | Illegal move | click Waste 1, then Waste 2 | red message "Waste piles only accept…", no change | as expected (03) | ✔ |
| G4 | Hint + Play it | Ctrl+H, Ctrl+J repeated 22× | arrow + explanation; moves executed | as expected (02) | ✔ |
| G5 | Unsaved warning | make moves, close window, choose Cancel | dialog Yes/No/Cancel; window stays open | as expected (04) | ✔ |
| G6 | Save | Ctrl+S, accept name | file in `saves/`, title without `*` | file written (05) | ✔ |
| G7 | Solver + replay | Solve… → Yes → Replay | progress, solution, replay to win, win dialog says "assisted" | as expected (06) | ✔ |
| G8 | History | open History tab after G7 | new row WON, Solver used ✔, statistics updated | as expected (07) | ✔ |
| G9 | Open invalid file | Open `sample-data/invalid/illegal-move.calcsol` | error dialog, current game unchanged |as expected|✔|
| G10 | Open valid file | Open `sample-data/sample-game-in-progress.calcsol` | 18 moves, 10 foundation cards, Undo works |as expected|✔|
| G11 | New game validation | Ctrl+N, seed "abc", then "-5", then empty name | specific error under the fields, dialog stays |as expected|✔|
| G12 | Sorted table action | sort history by Moves, filter "Won only", select a row, Play this deal again | the selected deal number is started |as expected|✔|
| G13 | Delete with confirm | select a row, Delete record…, No / Yes | No: kept; Yes: removed and saved |as expected|✔|
| G14 | Resize | make the window small and large | board scales; scroll bars when too small; controls visible |as expected|✔|
| G15 | Cancel solver | Solve… on a hard deal (e.g. 10), Cancel | "Search cancelled", board usable again |as expected|✔|

## Design-evaluation exercise
See README section 5: Suited rule added through `FoundationRule`; all tests re-run (36/36 pass).
Measurement (seeds 1–40, default solver limits): Classic 31/40 solved, Suited 0/40.
