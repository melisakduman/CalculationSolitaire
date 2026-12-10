package calcsol.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.filechooser.FileNameExtensionFilter;

import calcsol.logic.GameHistory;
import calcsol.logic.GameResult;
import calcsol.logic.Hint;
import calcsol.logic.HintStrategy;
import calcsol.logic.LookaheadHintStrategy;
import calcsol.logic.MoveGenerator;
import calcsol.logic.MoveResult;
import calcsol.logic.QuickHintStrategy;
import calcsol.logic.SolitaireGame;
import calcsol.logic.Solver;
import calcsol.model.CardMove;
import calcsol.model.GameVariant;
import calcsol.storage.AppPaths;
import calcsol.storage.AppSettings;
import calcsol.storage.GameFileStore;
import calcsol.storage.HistoryCsvStore;
import calcsol.storage.StorageException;

/**
 * Main window. It builds the interface and connects user actions to the game
 * logic (SolitaireGame) and the file stores. It contains no game rules itself.
 *
 * Tabs: Game | History & Statistics | Rules.
 */
public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;
    private static final long SOLVER_NODE_LIMIT = 15000000L;
    private static final Color ERROR_COLOR = new Color(170, 0, 0);
    private static final Color OK_COLOR = new Color(0, 90, 0);

    // ----- logic and storage
    private SolitaireGame game;
    private GameHistory history;
    private AppSettings settings;
    private Path currentFile;               // where the current game was saved/loaded, or null
    private boolean historyWritable = true;  // false if the history file could not be read
    private boolean stuckNotified;
    private final GameFileStore gameStore = new GameFileStore();
    private final HistoryCsvStore historyStore = new HistoryCsvStore();
    private final Random random = new Random();

    // hint strategies: the combo box index chooses which object is used (polymorphism)
    private final HintStrategy[] hintStrategies = {
        new QuickHintStrategy(), new LookaheadHintStrategy()
    };

    // ----- solver and replay
    private SolverWorker solverWorker;
    private CardMove pendingHint;           // last hint shown, until the position changes
    private List<CardMove> solution = new ArrayList<CardMove>();
    private int replayIndex;
    private final Timer replayTimer;
    private final Timer clockTimer;
    private Timer solverProgressTimer;

    // ----- components
    private final BoardPanel board = new BoardPanel();
    private final JLabel statusLabel = new JLabel(" ");
    private final JLabel gameLabel = new JLabel();
    private final JLabel variantLabel = new JLabel();
    private final JLabel playerLabel = new JLabel();
    private final JLabel progressLabel = new JLabel();
    private final JLabel movesLabel = new JLabel();
    private final JLabel timeLabel = new JLabel();
    private final JTextArea hintArea = new JTextArea(6, 22);
    private final JComboBox<String> hintTypeBox = new JComboBox<String>();
    private final JButton hintButton = new JButton("Hint");
    private final JButton autoButton = new JButton("Auto");
    private final JButton playHintButton = new JButton("Play it");
    private final JButton undoButton = new JButton("Undo");
    private final JButton redoButton = new JButton("Redo");
    private final JButton solveButton = new JButton("Solve...");
    private final JButton cancelSolveButton = new JButton("Cancel");
    private final JButton replayButton = new JButton("Replay");
    private final JButton stopReplayButton = new JButton("Stop");
    private final JSlider speedSlider = new JSlider(100, 1200, 450);
    private final JProgressBar solverBar = new JProgressBar();
    private final JLabel solverLabel = new JLabel("Solver idle.");
    private final JTabbedPane tabs = new JTabbedPane();
    private HistoryPanel historyPanel;

    private JMenuItem newItem;
    private JMenuItem quickNewItem;
    private JMenuItem restartItem;
    private JMenuItem openItem;
    private JMenuItem saveItem;
    private JMenuItem saveAsItem;
    private JMenuItem exitItem;
    private JMenuItem undoItem;
    private JMenuItem redoItem;
    private JMenuItem hintItem;
    private JMenuItem playHintItem;
    private JMenuItem autoItem;
    private JMenuItem rulesItem;
    private JMenuItem aboutItem;

    private final ActionHandler actionHandler = new ActionHandler();

    public MainFrame() {
        super("Calculation Solitaire");
        loadSettingsAndHistory();

        for (HintStrategy s : hintStrategies) {
            hintTypeBox.addItem(s.getName());
        }
        hintTypeBox.setSelectedIndex(settings.isLookaheadHints() ? 1 : 0);

        setJMenuBar(createMenuBar());
        historyPanel = new HistoryPanel(this, history);
        tabs.addTab("Game", createGameTab());
        tabs.addTab("History & Statistics", historyPanel);
        tabs.addTab("Rules", new RulesPanel());

        setLayout(new BorderLayout());
        add(tabs, BorderLayout.CENTER);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        add(statusLabel, BorderLayout.SOUTH);

        board.setBoardListener(new BoardHandler());

        // javax.swing.Timer runs its listener on the event-dispatch thread
        clockTimer = new Timer(1000, actionHandler);
        clockTimer.setActionCommand("tick");
        replayTimer = new Timer(speedSlider.getValue(), actionHandler);
        replayTimer.setActionCommand("replayStep");

        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exitApplication();
            }
        });

        startGame(new SolitaireGame(randomSeed(), settings.getVariant(), settings.getPlayerName()), null);
        clockTimer.start();
        pack();
        setMinimumSize(new Dimension(820, 600));
        setLocationRelativeTo(null);
    }

    // ================================================================ building the UI

    private JMenuBar createMenuBar() {
        JMenuBar bar = new JMenuBar();
        int ctrl = java.awt.Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();

        JMenu gameMenu = new JMenu("Game");
        gameMenu.setMnemonic(KeyEvent.VK_G);
        newItem = menuItem(gameMenu, "New Game...", "new", KeyStroke.getKeyStroke(KeyEvent.VK_N, ctrl));
        quickNewItem = menuItem(gameMenu, "New Random Deal", "quickNew", KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0));
        restartItem = menuItem(gameMenu, "Restart This Deal", "restart", KeyStroke.getKeyStroke(KeyEvent.VK_R, ctrl));
        gameMenu.addSeparator();
        openItem = menuItem(gameMenu, "Open Saved Game...", "open", KeyStroke.getKeyStroke(KeyEvent.VK_O, ctrl));
        saveItem = menuItem(gameMenu, "Save", "save", KeyStroke.getKeyStroke(KeyEvent.VK_S, ctrl));
        saveAsItem = menuItem(gameMenu, "Save As...", "saveAs",
                KeyStroke.getKeyStroke(KeyEvent.VK_S, ctrl | InputEvent.SHIFT_DOWN_MASK));
        gameMenu.addSeparator();
        exitItem = menuItem(gameMenu, "Exit", "exit", null);

        JMenu editMenu = new JMenu("Edit");
        editMenu.setMnemonic(KeyEvent.VK_E);
        undoItem = menuItem(editMenu, "Undo", "undo", KeyStroke.getKeyStroke(KeyEvent.VK_Z, ctrl));
        redoItem = menuItem(editMenu, "Redo", "redo", KeyStroke.getKeyStroke(KeyEvent.VK_Y, ctrl));
        editMenu.addSeparator();
        hintItem = menuItem(editMenu, "Hint", "hint", KeyStroke.getKeyStroke(KeyEvent.VK_H, ctrl));
        playHintItem = menuItem(editMenu, "Play Hinted Move", "playHint", KeyStroke.getKeyStroke(KeyEvent.VK_J, ctrl));
        autoItem = menuItem(editMenu, "Auto-play to Foundations", "auto", KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, ctrl));

        JMenu helpMenu = new JMenu("Help");
        helpMenu.setMnemonic(KeyEvent.VK_H);
        rulesItem = menuItem(helpMenu, "Rules", "rules", KeyStroke.getKeyStroke(KeyEvent.VK_F1, 0));
        aboutItem = menuItem(helpMenu, "About", "about", null);

        bar.add(gameMenu);
        bar.add(editMenu);
        bar.add(helpMenu);
        return bar;
    }

    private JMenuItem menuItem(JMenu menu, String text, String command, KeyStroke key) {
        JMenuItem item = new JMenuItem(text);
        item.setActionCommand(command);
        item.addActionListener(actionHandler);
        if (key != null) {
            item.setAccelerator(key);
        }
        menu.add(item);
        return item;
    }

    private JPanel createGameTab() {
        JPanel panel = new JPanel(new BorderLayout());
        JScrollPane boardScroll = new JScrollPane(board);
        boardScroll.setBorder(null);
        panel.add(boardScroll, BorderLayout.CENTER);
        panel.add(createSidePanel(), BorderLayout.EAST);
        return panel;
    }

    /** Right-hand panel built with GridBagLayout. */
    private JPanel createSidePanel() {
        JPanel side = new JPanel(new GridBagLayout());
        side.setBorder(BorderFactory.createEmptyBorder(8, 4, 8, 8));
        side.setPreferredSize(new Dimension(270, 600));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.insets = new Insets(3, 3, 3, 3);

        // --- game information
        JPanel info = new JPanel(new GridBagLayout());
        info.setBorder(BorderFactory.createTitledBorder("Game"));
        GridBagConstraints ic = new GridBagConstraints();
        ic.gridx = 0;
        ic.anchor = GridBagConstraints.WEST;
        ic.weightx = 1;
        ic.insets = new Insets(1, 4, 1, 4);
        JLabel[] infoLabels = {gameLabel, variantLabel, playerLabel, progressLabel, movesLabel, timeLabel};
        for (JLabel l : infoLabels) {
            info.add(l, ic);
        }
        c.gridy = 0;
        side.add(info, c);

        // --- moves
        JPanel moves = new JPanel(new java.awt.GridLayout(1, 3, 4, 4));
        moves.add(undoButton);
        moves.add(redoButton);
        moves.add(autoButton);
        c.gridy = 1;
        side.add(moves, c);

        // --- hints
        JPanel hints = new JPanel(new BorderLayout(4, 4));
        hints.setBorder(BorderFactory.createTitledBorder("Hint"));
        JPanel hintTop = new JPanel(new BorderLayout(4, 4));
        hintTop.add(hintTypeBox, BorderLayout.CENTER);
        JPanel hintButtons = new JPanel(new java.awt.GridLayout(1, 2, 4, 4));
        hintButtons.add(hintButton);
        hintButtons.add(playHintButton);
        hintTop.add(hintButtons, BorderLayout.SOUTH);
        hints.add(hintTop, BorderLayout.NORTH);
        hintArea.setEditable(false);
        hintArea.setLineWrap(true);
        hintArea.setWrapStyleWord(true);
        hintArea.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        hints.add(new JScrollPane(hintArea), BorderLayout.CENTER);
        c.gridy = 2;
        c.weighty = 1;
        c.fill = GridBagConstraints.BOTH;
        side.add(hints, c);
        c.weighty = 0;
        c.fill = GridBagConstraints.HORIZONTAL;

        // --- solver
        JPanel solver = new JPanel(new GridBagLayout());
        solver.setBorder(BorderFactory.createTitledBorder("Solver (sees hidden cards)"));
        GridBagConstraints sc = new GridBagConstraints();
        sc.gridx = 0;
        sc.fill = GridBagConstraints.HORIZONTAL;
        sc.weightx = 1;
        sc.insets = new Insets(2, 2, 2, 2);
        JPanel solveRow = new JPanel(new java.awt.GridLayout(1, 2, 4, 4));
        solveRow.add(solveButton);
        solveRow.add(cancelSolveButton);
        solver.add(solveRow, sc);
        solver.add(solverBar, sc);
        solverLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
        solver.add(solverLabel, sc);
        JPanel replayRow = new JPanel(new java.awt.GridLayout(1, 2, 4, 4));
        replayRow.add(replayButton);
        replayRow.add(stopReplayButton);
        solver.add(replayRow, sc);
        JPanel speedRow = new JPanel(new BorderLayout(4, 0));
        speedRow.add(new JLabel("Slow"), BorderLayout.WEST);
        speedRow.add(speedSlider, BorderLayout.CENTER);
        speedRow.add(new JLabel("Fast"), BorderLayout.EAST);
        speedSlider.setInverted(true); // right = shorter delay = faster
        solver.add(speedRow, sc);
        c.gridy = 3;
        side.add(solver, c);

        JButton[] buttons = {hintButton, playHintButton, autoButton, undoButton, redoButton, solveButton,
            cancelSolveButton, replayButton, stopReplayButton};
        String[] commands = {"hint", "playHint", "auto", "undo", "redo", "solve", "cancelSolve", "replay",
            "stopReplay"};
        for (int i = 0; i < buttons.length; i++) {
            buttons[i].setActionCommand(commands[i]);
            buttons[i].addActionListener(actionHandler);
        }
        hintTypeBox.setActionCommand("hintType");
        hintTypeBox.addActionListener(actionHandler);
        undoButton.setToolTipText("Undo the last move (Ctrl+Z)");
        autoButton.setToolTipText("Play every card that fits a foundation (Ctrl+Space)");
        playHintButton.setToolTipText("Make the suggested move (Ctrl+J)");
        replayButton.setToolTipText("Play the solver's moves one by one");
        return side;
    }

    // ================================================================ settings and history

    private void loadSettingsAndHistory() {
        try {
            settings = AppSettings.load(AppPaths.settingsFile());
        } catch (StorageException e) {
            settings = new AppSettings();
            showError("Settings could not be read, defaults are used.\n" + e.getMessage());
        }
        try {
            history = historyStore.load(AppPaths.historyFile());
        } catch (StorageException e) {
            history = new GameHistory();
            historyWritable = false; // do not overwrite a file we could not read
            showError("The game history could not be loaded:\n" + e.getMessage()
                    + "\n\nThe file was not changed. New results will not be saved in this session.");
        }
    }

    private void saveHistory() {
        if (!historyWritable) {
            return;
        }
        try {
            historyStore.save(history, AppPaths.historyFile());
        } catch (StorageException e) {
            showError("The game history could not be saved:\n" + e.getMessage());
        }
    }

    private void saveSettings() {
        try {
            settings.setLookaheadHints(hintTypeBox.getSelectedIndex() == 1);
            settings.save(AppPaths.settingsFile());
        } catch (StorageException e) {
            showError("Settings could not be saved:\n" + e.getMessage());
        }
    }

    private void recordResult(GameResult result) {
        if (game.isResultRecorded() || !game.hasProgress()) {
            return;
        }
        history.recordGame(game, result, LocalDateTime.now());
        game.markResultRecorded();
        saveHistory();
        historyPanel.refresh();
    }

    /** Called by the history tab. */
    void deleteHistoryRecord(long id) {
        if (!historyWritable) {
            showError("The history file could not be read at start-up, so it cannot be changed now.");
            return;
        }
        if (history.removeById(id)) {
            saveHistory();
            historyPanel.refresh();
            setStatus("History record deleted.", false);
        } else {
            showError("That record no longer exists.");
        }
    }

    /** Called by the history tab: starts the same deal again. */
    void playDealAgain(long seed, GameVariant variant) {
        if (!prepareToLeaveGame("start this deal")) {
            return;
        }
        startGame(new SolitaireGame(seed, variant, settings.getPlayerName()), null);
        tabs.setSelectedIndex(0);
        setStatus("Deal " + seed + " started again.", false);
    }

    // ================================================================ game lifecycle

    private long randomSeed() {
        return random.nextInt((int) NewGameDialog.MAX_SEED + 1);
    }

    /** Replaces the current game with a new one (only after the user agreed). */
    private void startGame(SolitaireGame newGame, Path file) {
        stopReplay();
        game = newGame;
        currentFile = file;
        stuckNotified = false;
        solution = new ArrayList<CardMove>();
        pendingHint = null;
        board.setGameState(game.getState());
        board.setInteractive(true);
        hintArea.setText("Press Hint for a suggestion.");
        solverLabel.setText("Solver idle.");
        updateView();
    }

    /**
     * Asks what to do with the current game before it is replaced or the program exits.
     * @return false if the user cancelled
     */
    private boolean prepareToLeaveGame(String action) {
        if (solverWorker != null) {
            int a = JOptionPane.showConfirmDialog(this, "The solver is still running. Stop it and " + action + "?",
                    "Solver running", JOptionPane.YES_NO_OPTION);
            if (a != JOptionPane.YES_OPTION) {
                return false;
            }
            solverWorker.cancelSearch();
        }
        stopReplay();
        if (game.isWon()) {
            return true; // already recorded when it was won
        }
        if (game.isStuck()) {
            recordResult(GameResult.LOST);
            return true;
        }
        if (!game.hasProgress() || !game.isModified()) {
            return true; // nothing new to lose
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "Save the current game before you " + action + "?\n"
                        + "Yes = save, No = discard (counts as abandoned), Cancel = go back.",
                "Unsaved game", JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (answer == JOptionPane.YES_OPTION) {
            return saveGame(false);
        }
        if (answer == JOptionPane.NO_OPTION) {
            recordResult(GameResult.ABANDONED);
            return true;
        }
        return false; // Cancel or dialog closed
    }

    private void newGameWithDialog() {
        NewGameDialog dialog = new NewGameDialog(this, settings.getPlayerName(), settings.getVariant());
        dialog.setVisible(true); // modal: waits here until closed
        if (!dialog.isConfirmed()) {
            return;
        }
        if (!prepareToLeaveGame("start a new game")) {
            return;
        }
        settings.setPlayerName(dialog.getChosenName());
        settings.setVariant(dialog.getChosenVariant());
        saveSettings();
        long seed = dialog.getChosenSeed() == null ? randomSeed() : dialog.getChosenSeed().longValue();
        startGame(new SolitaireGame(seed, dialog.getChosenVariant(), dialog.getChosenName()), null);
        setStatus("New game " + seed + " (" + dialog.getChosenVariant() + ").", false);
    }

    private void quickNewGame() {
        if (!prepareToLeaveGame("start a new game")) {
            return;
        }
        long seed = randomSeed();
        startGame(new SolitaireGame(seed, settings.getVariant(), settings.getPlayerName()), null);
        setStatus("New game " + seed + ".", false);
    }

    private void restartGame() {
        if (!game.hasProgress()) {
            setStatus("This deal has not been played yet.", false);
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this, "Restart deal " + game.getSeed()
                + "? All moves of this game will be lost.", "Restart", JOptionPane.OK_CANCEL_OPTION);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        if (!game.isWon()) {
            recordResult(game.isStuck() ? GameResult.LOST : GameResult.ABANDONED);
        }
        startGame(new SolitaireGame(game.getSeed(), game.getVariant(), game.getPlayerName()), null);
        setStatus("Deal restarted.", false);
    }

    private void exitApplication() {
        if (!prepareToLeaveGame("exit")) {
            return;
        }
        saveSettings();
        clockTimer.stop();
        dispose();
        System.exit(0);
    }

    // ================================================================ files

    private JFileChooser createChooser() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Calculation Solitaire games (*."
                + GameFileStore.EXTENSION + ")", GameFileStore.EXTENSION));
        File dir = AppPaths.savesDirectory().toFile();
        if (!dir.exists() && !dir.mkdirs()) {
            dir = new File(System.getProperty("user.home"));
        }
        chooser.setCurrentDirectory(currentFile != null ? currentFile.getParent().toFile() : dir);
        return chooser;
    }

    /** Saves the game; returns true on success. */
    private boolean saveGame(boolean askForName) {
        Path target = currentFile;
        if (askForName || target == null) {
            JFileChooser chooser = createChooser();
            chooser.setSelectedFile(new File("game-" + game.getSeed() + "." + GameFileStore.EXTENSION));
            if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
                return false;
            }
            target = chooser.getSelectedFile().toPath();
            if (!target.getFileName().toString().toLowerCase().endsWith("." + GameFileStore.EXTENSION)) {
                target = target.resolveSibling(target.getFileName() + "." + GameFileStore.EXTENSION);
            }
            if (Files.exists(target)) {
                int a = JOptionPane.showConfirmDialog(this, target.getFileName() + " already exists. Replace it?",
                        "Replace file", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (a != JOptionPane.YES_OPTION) {
                    return false;
                }
            }
        }
        try {
            gameStore.save(game, target);
        } catch (StorageException e) {
            showError("The game was NOT saved.\n" + e.getMessage());
            return false;
        }
        game.markSaved();
        currentFile = target;
        updateView();
        setStatus("Game saved to " + target.getFileName() + ".", false);
        return true;
    }

    private void openGame() {
        JFileChooser chooser = createChooser();
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path file = chooser.getSelectedFile().toPath();
        SolitaireGame loaded;
        try {
            loaded = gameStore.load(file); // fully validated before anything changes
        } catch (StorageException e) {
            showError("The file could not be opened. Your current game is unchanged.\n\n" + e.getMessage());
            return;
        }
        if (!prepareToLeaveGame("open " + file.getFileName())) {
            return;
        }
        startGame(loaded, file);
        setStatus("Loaded " + file.getFileName() + " (" + loaded.getMoveCount() + " moves).", false);
    }

    // ================================================================ moves

    private void handleResult(MoveResult result) {
        setStatus(result.getMessage(), !result.isSuccess());
        if (result.isSuccess()) {
            board.clearMarks();
            pendingHint = null;
            solution = new ArrayList<CardMove>(); // a solution is only valid for the old position
            stuckNotified = stuckNotified && game.isStuck();
            updateView();
            checkGameEnd();
        }
    }

    private void doMove(String from, String to) {
        handleResult(game.tryMove(from, to));
    }

    /** Double-click: play the card to the first foundation that accepts it. */
    private void doQuickMove(String pileId) {
        for (CardMove m : MoveGenerator.foundationMoves(game.getState())) {
            if (m.getFromId().equals(pileId)) {
                handleResult(game.perform(m));
                return;
            }
        }
        setStatus("This card does not fit any foundation right now.", true);
    }

    private void showHint() {
        Hint hint = game.getHint(hintStrategies[hintTypeBox.getSelectedIndex()]);
        hintArea.setText(hint.getExplanation());
        hintArea.setCaretPosition(0);
        board.setHint(hint.getMove());
        pendingHint = hint.getMove();
        updateView();
    }

    private void playHint() {
        if (pendingHint == null) {
            setStatus("Ask for a hint first.", true);
            return;
        }
        CardMove move = new CardMove(pendingHint.getFromId(), pendingHint.getToId());
        handleResult(game.perform(move));
    }

    private void checkGameEnd() {
        if (game.isWon() && !game.isResultRecorded()) {
            recordResult(GameResult.WON);
            String extra = game.isSolverUsed() ? "\n(The solver was used, so this win is marked as assisted.)" : "";
            JOptionPane.showMessageDialog(this, "Congratulations, " + game.getPlayerName()
                    + "! All 52 cards are on the foundations.\nMoves: " + game.getMoveCount()
                    + "   Time: " + HistoryTableModel.formatTime(game.getElapsedSeconds()) + extra,
                    "You won!", JOptionPane.INFORMATION_MESSAGE);
        } else if (game.isStuck() && !stuckNotified) {
            stuckNotified = true;
            JOptionPane.showMessageDialog(this, "No more moves are possible.\nYou placed "
                    + game.getFoundationCardCount() + " of 52 cards on the foundations.\n\n"
                    + "You can Undo, or start a new game.", "Game over", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    // ================================================================ solver and replay

    private void startSolver() {
        if (game.isOver()) {
            setStatus("The game is over; there is nothing to solve.", true);
            return;
        }
        int answer = JOptionPane.showConfirmDialog(this,
                "The solver looks at the hidden order of the stock.\n"
                        + "If you use it, this game will be marked as 'solver used' in the history.\nContinue?",
                "Use the solver?", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        game.markSolverUsed();
        solution = new ArrayList<CardMove>();
        solverWorker = new SolverWorker(new Solver(SOLVER_NODE_LIMIT));
        board.setInteractive(false);
        solverBar.setIndeterminate(true);
        solverLabel.setText("Searching...");
        solverProgressTimer = new Timer(250, actionHandler);
        solverProgressTimer.setActionCommand("solverProgress");
        solverProgressTimer.start();
        updateView();
        solverWorker.execute();
    }

    /** Runs the solver on a background thread so the window stays responsive. */
    private class SolverWorker extends SwingWorker<Solver.Result, Void> {

        private final Solver solver;
        private final SolitaireGame solvedGame;
        private final calcsol.model.GameState snapshot;

        SolverWorker(Solver solver) {
            this.solver = solver;
            this.solvedGame = game;
            this.snapshot = game.getState().copy(); // the worker never touches the live state
        }

        void cancelSearch() {
            solver.cancel();
        }

        long nodes() {
            return solver.getNodesExplored();
        }

        int width() {
            return solver.getCurrentWidth();
        }

        @Override
        protected Solver.Result doInBackground() {
            return solver.solve(snapshot);
        }

        @Override
        protected void done() { // runs on the event-dispatch thread
            solverProgressTimer.stop();
            solverBar.setIndeterminate(false);
            solverWorker = null;
            board.setInteractive(true);
            if (solvedGame != game) {
                updateView(); // the player started another game meanwhile; ignore this result
                return;
            }
            try {
                Solver.Result result = get();
                switch (result.getStatus()) {
                    case SOLVED:
                        solution = result.getMoves();
                        solverLabel.setText("Solution: " + solution.size() + " moves (" + result.getNodes()
                                + " positions).");
                        setStatus("Solution found. Press 'Replay solution' to watch it.", false);
                        break;
                    case CANCELLED:
                        solverLabel.setText("Search cancelled.");
                        setStatus("Solver cancelled.", false);
                        break;
                    case LIMIT_REACHED:
                        solverLabel.setText("Limit reached, no solution found.");
                        setStatus("The solver stopped at its limit without finding a solution.", true);
                        break;
                    default:
                        solverLabel.setText("No solution found.");
                        setStatus("The solver found no solution (this deal may be impossible from here).", true);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                solverLabel.setText("Solver interrupted.");
            } catch (ExecutionException e) {
                solverLabel.setText("Solver error.");
                showError("The solver failed: " + e.getCause());
            }
            updateView();
        }
    }

    private void startReplay() {
        if (solution.isEmpty()) {
            setStatus("No solution to replay. Run the solver first.", true);
            return;
        }
        replayIndex = 0;
        board.setInteractive(false);
        replayTimer.setDelay(speedSlider.getValue());
        replayTimer.start();
        updateView();
    }

    private void replayStep() {
        if (replayIndex >= solution.size()) {
            stopReplay();
            return;
        }
        CardMove m = solution.get(replayIndex++);
        MoveResult r = game.perform(new CardMove(m.getFromId(), m.getToId()));
        if (!r.isSuccess()) {
            stopReplay();
            solution = new ArrayList<CardMove>();
            showError("The replay stopped because the board changed: " + r.getMessage());
            return;
        }
        replayTimer.setDelay(speedSlider.getValue());
        setStatus("Replay " + replayIndex + "/" + solution.size() + ": " + r.getMessage(), false);
        board.repaint();
        updateView();
        if (replayIndex >= solution.size()) {
            stopReplay();
            solution = new ArrayList<CardMove>();
            checkGameEnd();
        }
    }

    private void stopReplay() {
        if (replayTimer != null && replayTimer.isRunning()) {
            replayTimer.stop();
            board.setInteractive(true);
            updateView();
        }
    }

    // ================================================================ view updates

    private void updateView() {
        if (game == null) {
            return;
        }
        boolean busy = solverWorker != null || (replayTimer != null && replayTimer.isRunning());
        gameLabel.setText("Game no.: " + game.getSeed());
        variantLabel.setText("Rule set: " + game.getVariant().getDisplayName());
        playerLabel.setText("Player: " + game.getPlayerName());
        progressLabel.setText("Foundations: " + game.getFoundationCardCount() + " / 52");
        movesLabel.setText("Moves: " + game.getMoveCount() + "   Undos: " + game.getUndoCount()
                + "   Hints: " + game.getHintCount());
        timeLabel.setText("Time: " + HistoryTableModel.formatTime(game.getElapsedSeconds()));

        undoButton.setEnabled(!busy && game.canUndo());
        undoItem.setEnabled(undoButton.isEnabled());
        redoButton.setEnabled(!busy && game.canRedo());
        redoItem.setEnabled(redoButton.isEnabled());
        hintButton.setEnabled(!busy && !game.isOver());
        hintItem.setEnabled(hintButton.isEnabled());
        playHintButton.setEnabled(!busy && pendingHint != null && !game.isOver());
        playHintItem.setEnabled(playHintButton.isEnabled());
        autoButton.setEnabled(!busy && !game.isOver());
        autoItem.setEnabled(autoButton.isEnabled());
        solveButton.setEnabled(!busy && !game.isOver());
        cancelSolveButton.setEnabled(solverWorker != null);
        replayButton.setEnabled(!busy && !solution.isEmpty());
        stopReplayButton.setEnabled(replayTimer != null && replayTimer.isRunning());
        boolean fileActions = !busy;
        newItem.setEnabled(fileActions);
        quickNewItem.setEnabled(fileActions);
        restartItem.setEnabled(fileActions);
        openItem.setEnabled(fileActions);
        saveItem.setEnabled(fileActions);
        saveAsItem.setEnabled(fileActions);

        String fileName = currentFile == null ? "unsaved" : currentFile.getFileName().toString();
        setTitle("Calculation Solitaire - " + fileName + (game.isModified() ? " *" : ""));
        board.repaint();
    }

    private void setStatus(String message, boolean error) {
        statusLabel.setForeground(error ? ERROR_COLOR : OK_COLOR);
        statusLabel.setText(message == null || message.isEmpty() ? " " : message);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(isVisible() ? this : null, message, "Problem", JOptionPane.ERROR_MESSAGE);
    }

    // ================================================================ event handlers

    /**
     * Private inner class that handles menu items, buttons and timers.
     * Each source has an action command; the handler only calls methods above.
     */
    private class ActionHandler implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            String cmd = event.getActionCommand();
            if ("tick".equals(cmd)) {
                if (isActive() && solverWorker == null) {
                    game.tick();
                    timeLabel.setText("Time: " + HistoryTableModel.formatTime(game.getElapsedSeconds()));
                }
            } else if ("solverProgress".equals(cmd)) {
                if (solverWorker != null) {
                    solverLabel.setText(String.format("Searching... %,d positions (beam %d)",
                            solverWorker.nodes(), solverWorker.width()));
                }
            } else if ("replayStep".equals(cmd)) {
                replayStep();
            } else if ("new".equals(cmd)) {
                newGameWithDialog();
            } else if ("quickNew".equals(cmd)) {
                quickNewGame();
            } else if ("restart".equals(cmd)) {
                restartGame();
            } else if ("open".equals(cmd)) {
                openGame();
            } else if ("save".equals(cmd)) {
                saveGame(false);
            } else if ("saveAs".equals(cmd)) {
                saveGame(true);
            } else if ("exit".equals(cmd)) {
                exitApplication();
            } else if ("undo".equals(cmd)) {
                handleResult(game.undo());
            } else if ("redo".equals(cmd)) {
                handleResult(game.redo());
            } else if ("auto".equals(cmd)) {
                handleResult(game.autoPlay());
            } else if ("hint".equals(cmd)) {
                showHint();
            } else if ("playHint".equals(cmd)) {
                playHint();
            } else if ("hintType".equals(cmd)) {
                hintArea.setText("Hint type: " + hintStrategies[hintTypeBox.getSelectedIndex()].getName());
            } else if ("solve".equals(cmd)) {
                startSolver();
            } else if ("cancelSolve".equals(cmd)) {
                if (solverWorker != null) {
                    solverWorker.cancelSearch();
                    solverLabel.setText("Cancelling...");
                }
            } else if ("replay".equals(cmd)) {
                startReplay();
            } else if ("stopReplay".equals(cmd)) {
                stopReplay();
                setStatus("Replay stopped. You can continue playing or press Replay again.", false);
                solution = new ArrayList<CardMove>(solution.subList(replayIndex, solution.size()));
                updateView();
            } else if ("rules".equals(cmd)) {
                tabs.setSelectedIndex(2);
            } else if ("about".equals(cmd)) {
                JOptionPane.showMessageDialog(MainFrame.this,
                        "Calculation Solitaire\nCS2001 term project (Project 94)\n"
                                + "Sueda Zeynep Y\u0131lmaz (250201049) & Melis Akduman (250201047)\n\nData folder:\n"
                                + AppPaths.dataDirectory().toAbsolutePath(),
                        "About", JOptionPane.INFORMATION_MESSAGE);
            }
        }
    }

    /** Receives requests from the board and forwards them to the game logic. */
    private class BoardHandler implements BoardListener {
        @Override
        public void moveRequested(String fromId, String toId) {
            doMove(fromId, toId);
        }

        @Override
        public void quickMoveRequested(String pileId) {
            doQuickMove(pileId);
        }

        @Override
        public void boardMessage(String message) {
            setStatus(message, false);
        }
    }
}
