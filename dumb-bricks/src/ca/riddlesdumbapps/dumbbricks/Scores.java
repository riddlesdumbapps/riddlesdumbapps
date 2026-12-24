package ca.riddlesdumbapps.dumbbricks;
import java.util.ArrayList;

/** The permanent top 10, stored on the phone. */
final class Scores {
    static final int MAX = 10;
    static final class Row {
        final String name; final int score;
        Row(String n, int s) { name = n; score = s; }
    }
    private final Host host;
    Scores(Host h) { host = h; }

    ArrayList<Row> top() { return parse(host.load("all", "")); }

    boolean qualifies(int score) {
        ArrayList<Row> l = top();
        return score > 0 && (l.size() < MAX || score > l.get(MAX - 1).score);
    }
    /** Returns the row's position in the table, or -1. */
    int add(String name, int score) {
        ArrayList<Row> l = top();
        int pos = insert(l, name, score);
        host.save("all", format(l));
        return pos;
    }
    private static int insert(ArrayList<Row> l, String n, int s) {
        int i = 0;
        while (i < l.size() && l.get(i).score >= s) i++;
        if (i >= MAX) return -1;
        l.add(i, new Row(n, s));
        if (l.size() > MAX) l.remove(MAX);
        return i;
    }
    private static ArrayList<Row> parse(String s) {
        ArrayList<Row> l = new ArrayList<Row>();
        for (String e : s.split("\n")) {
            if (e.length() < 5 || e.charAt(3) != '\t') continue;
            try { l.add(new Row(e.substring(0, 3), Integer.parseInt(e.substring(4)))); }
            catch (NumberFormatException x) { /* skip a damaged row */ }
        }
        return l;
    }
    private static String format(ArrayList<Row> l) {
        StringBuilder b = new StringBuilder();
        for (Row r : l) b.append(r.name).append('\t').append(r.score).append('\n');
        return b.toString();
    }
}
