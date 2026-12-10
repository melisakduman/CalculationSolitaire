package calcsol.gui;

import java.time.format.DateTimeFormatter;

import javax.swing.table.AbstractTableModel;

import calcsol.logic.GameHistory;
import calcsol.logic.GameRecord;

/**
 * Table model that shows the game history in a JTable.
 * Numeric columns report Integer/Long classes so the table sorts them as numbers.
 */
public class HistoryTableModel extends AbstractTableModel {

    private static final long serialVersionUID = 1L;

    private static final String[] COLUMNS = {
        "Date", "Player", "Rule set", "Result", "Foundation cards", "Moves", "Time", "Game no.", "Solver used"
    };
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private GameHistory history;

    public HistoryTableModel(GameHistory history) {
        this.history = history;
    }

    public void setHistory(GameHistory history) {
        this.history = history;
        fireTableDataChanged();
    }

    /** Record shown in the given MODEL row (convert view rows before calling). */
    public GameRecord getRecordAt(int modelRow) {
        return history.getRecords().get(modelRow);
    }

    @Override
    public int getRowCount() {
        return history.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Class<?> getColumnClass(int column) {
        switch (column) {
            case 4:
            case 5:
                return Integer.class;
            case 7:
                return Long.class;
            case 8:
                return Boolean.class;
            default:
                return String.class;
        }
    }

    @Override
    public Object getValueAt(int row, int column) {
        GameRecord r = getRecordAt(row);
        switch (column) {
            case 0: return r.getFinishedAt().format(DATE_FORMAT);
            case 1: return r.getPlayerName();
            case 2: return r.getVariant().getDisplayName();
            case 3: return r.getResult().name();
            case 4: return Integer.valueOf(r.getFoundationCards());
            case 5: return Integer.valueOf(r.getMoves());
            case 6: return formatTime(r.getSeconds());
            case 7: return Long.valueOf(r.getSeed());
            case 8: return Boolean.valueOf(r.isAssisted());
            default: return "";
        }
    }

    /** Formats seconds as m:ss (or h:mm:ss). */
    public static String formatTime(long seconds) {
        long h = seconds / 3600;
        long m = (seconds % 3600) / 60;
        long s = seconds % 60;
        if (h > 0) {
            return String.format("%d:%02d:%02d", h, m, s);
        }
        return String.format("%d:%02d", m, s);
    }
}
