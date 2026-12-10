package calcsol.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Locale;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.table.TableRowSorter;

import calcsol.logic.GameHistory;
import calcsol.logic.GameRecord;
import calcsol.logic.GameResult;
import calcsol.logic.VariantStats;
import calcsol.model.GameVariant;

/**
 * "History & Statistics" tab: a sortable, filterable JTable of finished games,
 * statistics per rule set, and actions on the selected row.
 * Selected rows are converted from view to model index, so actions work on the
 * right record even when the table is sorted or filtered.
 */
public class HistoryPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final String[] FILTERS = {
        "All games", "Won only", "Not won", "Classic only", "Suited only"
    };

    private final MainFrame owner;
    private final HistoryTableModel model;
    private final JTable table;
    private final TableRowSorter<HistoryTableModel> sorter;
    private final JComboBox<String> filterBox = new JComboBox<String>(FILTERS);
    private final JButton replayButton = new JButton("Play this deal again");
    private final JButton deleteButton = new JButton("Delete record...");
    private final JTextArea statsArea = new JTextArea(5, 40);
    private GameHistory history;

    public HistoryPanel(MainFrame owner, GameHistory history) {
        super(new BorderLayout(8, 8));
        this.owner = owner;
        this.history = history;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        model = new HistoryTableModel(history);
        table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        sorter = new TableRowSorter<HistoryTableModel>(model);
        table.setRowSorter(sorter);
        table.setFillsViewportHeight(true);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Show:"));
        top.add(filterBox);
        top.add(replayButton);
        top.add(deleteButton);

        statsArea.setEditable(false);
        statsArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane statsScroll = new JScrollPane(statsArea);
        statsScroll.setBorder(BorderFactory.createTitledBorder("Statistics"));

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(statsScroll, BorderLayout.SOUTH);

        HistoryHandler handler = new HistoryHandler();
        filterBox.addActionListener(handler);
        replayButton.addActionListener(handler);
        deleteButton.addActionListener(handler);
        refresh();
    }

    public void setHistory(GameHistory history) {
        this.history = history;
        model.setHistory(history);
        refresh();
    }

    /** Reloads table rows and statistics after the history changed. */
    public void refresh() {
        model.fireTableDataChanged();
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-18s %6s %5s %6s %8s %9s %8s %9s%n",
                "Rule set", "Played", "Won", "Win %", "Lost", "Abandoned", "Best", "Avg cards"));
        Map<GameVariant, VariantStats> stats = history.computeStats();
        for (Map.Entry<GameVariant, VariantStats> e : stats.entrySet()) {
            VariantStats s = e.getValue();
            String best = s.getBestSeconds() < 0 ? "-"
                    : HistoryTableModel.formatTime(s.getBestSeconds());
            sb.append(String.format(Locale.US, "%-18s %6d %5d %5.1f%% %8d %9d %8s %9.1f%n",
                    e.getKey().getDisplayName(), s.getPlayed(), s.getWon(), s.getWinRate(),
                    s.getLost(), s.getAbandoned(), best, s.getAverageFoundationCards()));
        }
        sb.append("Best time counts only wins without the solver.");
        statsArea.setText(sb.toString());
    }

    /** Returns the record of the selected row, or null if nothing is selected. */
    private GameRecord selectedRecord() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(viewRow); // important when sorted/filtered
        return model.getRecordAt(modelRow);
    }

    private void applyFilter() {
        final int choice = filterBox.getSelectedIndex();
        if (choice == 0) {
            sorter.setRowFilter(null);
            return;
        }
        // anonymous inner class, as in the course examples
        sorter.setRowFilter(new RowFilter<HistoryTableModel, Integer>() {
            @Override
            public boolean include(Entry<? extends HistoryTableModel, ? extends Integer> entry) {
                GameRecord r = entry.getModel().getRecordAt(entry.getIdentifier().intValue());
                switch (choice) {
                    case 1: return r.getResult() == GameResult.WON;
                    case 2: return r.getResult() != GameResult.WON;
                    case 3: return r.getVariant() == GameVariant.CLASSIC;
                    case 4: return r.getVariant() == GameVariant.SUITED;
                    default: return true;
                }
            }
        });
    }

    /** Private inner class handling the controls of this tab. */
    private class HistoryHandler implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            if (event.getSource() == filterBox) {
                applyFilter();
                return;
            }
            GameRecord record = selectedRecord();
            if (record == null) {
                JOptionPane.showMessageDialog(HistoryPanel.this, "Please select a game in the table first.",
                        "No selection", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            if (event.getSource() == replayButton) {
                owner.playDealAgain(record.getSeed(), record.getVariant());
            } else if (event.getSource() == deleteButton) {
                int answer = JOptionPane.showConfirmDialog(HistoryPanel.this,
                        "Delete the record of game " + record.getSeed() + " (" + record.getResult()
                                + ", " + record.getFinishedAt().toLocalDate() + ")?\nThis cannot be undone.",
                        "Delete record", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (answer == JOptionPane.YES_OPTION) {
                    owner.deleteHistoryRecord(record.getId());
                }
            }
        }
    }
}
