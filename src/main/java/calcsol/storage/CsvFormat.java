package calcsol.storage;

import java.util.ArrayList;
import java.util.List;

/**
 * Minimal CSV handling (RFC 4180 style, one record per line):
 * fields are separated by commas; a field that contains a comma, a quote or
 * leading/trailing spaces is written inside double quotes, and a quote inside
 * a quoted field is written twice (""). Text is stored as UTF-8, so names like
 * "Şeyma Öztürk" are kept exactly.
 */
public final class CsvFormat {

    private CsvFormat() {
        // utility class
    }

    public static String formatField(String value) {
        if (value == null) {
            value = "";
        }
        boolean needsQuotes = value.indexOf(',') >= 0 || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0
                || !value.equals(value.trim());
        if (!needsQuotes) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    public static String formatLine(List<String> fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(formatField(fields.get(i)));
        }
        return sb.toString();
    }

    /**
     * Splits one line into fields.
     * @throws IllegalArgumentException if quotes are not balanced
     */
    public static List<String> parseLine(String line) {
        List<String> fields = new ArrayList<String>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        boolean wasQuoted = false;
        int i = 0;
        while (i < line.length()) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"'); // escaped quote
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else if (c == '"') {
                if (current.length() > 0 || wasQuoted) {
                    throw new IllegalArgumentException("Unexpected quote at position " + (i + 1));
                }
                inQuotes = true;
                wasQuoted = true;
            } else if (c == ',') {
                fields.add(current.toString());
                current.setLength(0);
                wasQuoted = false;
            } else {
                if (wasQuoted) {
                    throw new IllegalArgumentException("Text after closing quote at position " + (i + 1));
                }
                current.append(c);
            }
            i++;
        }
        if (inQuotes) {
            throw new IllegalArgumentException("A quoted field is not closed");
        }
        fields.add(current.toString());
        return fields;
    }
}
