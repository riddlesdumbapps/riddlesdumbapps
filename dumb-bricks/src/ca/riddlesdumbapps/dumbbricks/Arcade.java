package ca.riddlesdumbapps.dumbbricks;
import java.util.ArrayList;
import java.util.Random;

/** Shared arcade shell: menu, hint bar, about, pause, initials and top 10. No Android code. */
abstract class Arcade {
    // Buttons. DIGIT + n is keypad digit n.
    static final int UP = 0, RIGHT = 1, DOWN = 2, LEFT = 3, OK = 4, BACK = 7, DIGIT = 10;
    static final int ABOUT = 0, TITLE = 1, PLAY = 2, PAUSE = 3, DEAD = 4, ENTRY = 5, TABLE = 6;

    static final int BLACK = 0xFF000000, WHITE = 0xFFFFFFFF, GREEN = 0xFF39FF5A,
        RED = 0xFFFF3B3B, YELLOW = 0xFFFFE02E, CYAN = 0xFF2EE6FF, GREY = 0xFFA8A8B8, BAR = 0xFF20203A,
        FIELD = 0xFF0A0E1C, WALL = 0xFF4A5CFF, MAGENTA = 0xFFFF5CF0;
    static final int[] RANK = { WHITE, YELLOW, 0xFFFFA62E, 0xFFFF7A5C, MAGENTA, 0xFFC78CFF, 0xFF8CA6FF, CYAN, 0xFF4DFFC3, GREEN };
    static final String[] ORD = { "1ST","2ND","3RD","4TH","5TH","6TH","7TH","8TH","9TH","10TH" };
    static final String LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789.-! ";
    static final String[] PAD = { " 0", ".-!1", "ABC2", "DEF3", "GHI4", "JKL5", "MNO6", "PQRS7", "TUV8", "WXYZ9" };
    static final int HEAD = 26, FOOT = 22;

    final Host host;
    final Scores scores;
    final Random rnd;
    final String title;
    final int logoSize;
    int W = 240, H = 427;
    int state, score;
    long now, stateAt;
    boolean soundOn;
    int menu, pauseMenu;
    char[] name = { 'A', 'A', 'A' };
    int slot, typedDigit = -1, typedIdx;
    long typedAt;
    int newRow = -1;

    // What each game supplies
    abstract void layout();
    abstract void newGame();
    abstract void play(long dt);
    abstract void playPress(int k, boolean repeat);
    abstract void drawBoard();
    abstract void drawLogo(int y);
    abstract String[] about();
    void release(int k) { }
    void drag(float x) { }

    Arcade(Host h, Random r, long t, String title, int logoSize) {
        host = h; rnd = r; now = t; this.title = title; this.logoSize = logoSize;
        scores = new Scores(h);
        soundOn = !"0".equals(h.load("sound", "1"));
        String n = h.load("name", "AAA");
        if (n.length() == 3) name = n.toCharArray();
        int pending = 0;
        try { pending = Integer.parseInt(h.load("pending", "0")); } catch (NumberFormatException e) { }
        if (pending > 0 && scores.qualifies(pending)) { score = pending; go(ENTRY); }
        else go(TITLE);
    }
    void size(int w, int h) { W = w; H = h; if (state != PLAY && state != PAUSE && state != DEAD) layout(); }
    void go(int s) { state = s; stateAt = now; if (s == ENTRY) { slot = 0; typedDigit = -1; } if (s == PAUSE) pauseMenu = 0; }
    void snd(int id) { if (soundOn) host.sound(id); }
    void start() { layout(); score = 0; go(PLAY); newGame(); }

    void tick(long t) {
        long dt = Math.max(0, Math.min(100, t - now));
        now = t;
        if (state == PLAY) play(dt);
        else if (state == DEAD && now - stateAt > 1800) afterGame();
    }
    void afterGame() {
        if (scores.qualifies(score)) { host.save("pending", "" + score); snd(Host.FANFARE); go(ENTRY); }
        else { newRow = -1; go(TABLE); }
    }
    void suspend() { if (state == PLAY) go(PAUSE); }

    static int asArrow(int k) {
        return k == DIGIT + 2 ? UP : k == DIGIT + 8 ? DOWN : k == DIGIT + 4 ? LEFT : k == DIGIT + 6 ? RIGHT : k == DIGIT + 5 ? OK : k == DIGIT ? BACK : k;
    }
    void press(int k, boolean repeat) {
        int d = state == ENTRY ? k : asArrow(k);
        if (state == PLAY) { playPress(d, repeat); return; }
        if (repeat && (state != ENTRY || k > LEFT)) return;
        switch (state) {
            case ABOUT: if (d == OK || d == BACK) go(TITLE); break;
            case TITLE: if (k == BACK) host.exit(); else title(d); break;
            case PAUSE:
                if (d == UP) { pauseMenu = (pauseMenu + 2) % 3; snd(Host.BLIP); }
                else if (d == DOWN) { pauseMenu = (pauseMenu + 1) % 3; snd(Host.BLIP); }
                else if (d == BACK || d == OK && pauseMenu == 0) { go(PLAY); }
                else if (d == OK && pauseMenu == 1) toggleSound();
                else if (d == OK) afterGame();
                break;
            case DEAD: if (now - stateAt > 500 && (d == OK || d == BACK)) afterGame(); break;
            case ENTRY: if (now - stateAt > 350) entry(d); break;
            case TABLE:
                if (d == OK) start();
                else if (d == BACK) go(TITLE);
                break;
        }
    }
    void toggleSound() { soundOn = !soundOn; host.save("sound", soundOn ? "1" : "0"); snd(Host.BLIP); }
    private void showTable() { newRow = -1; go(TABLE); }
    private void title(int d) {
        if (d == UP) { menu = (menu + 3) % 4; snd(Host.BLIP); }
        else if (d == DOWN) { menu = (menu + 1) % 4; snd(Host.BLIP); }
        else if (d == OK) {
            if (menu == 0) start();
            else if (menu == 1) showTable();
            else if (menu == 2) toggleSound();
            else go(ABOUT);
        }
    }
    private void entry(int d) {
        if (d >= DIGIT) {                             // phone-style multi-tap
            int n = d - DIGIT;
            if (n == typedDigit && now - typedAt < 1000) typedIdx = (typedIdx + 1) % PAD[n].length();
            else {
                if (typedDigit >= 0 && slot < 2) slot++;
                typedIdx = 0;
            }
            typedDigit = n; typedAt = now;
            name[slot] = PAD[n].charAt(typedIdx);
            snd(Host.BLIP);
            return;
        }
        typedDigit = -1;
        int i = Math.max(0, LETTERS.indexOf(name[slot])), n = LETTERS.length();
        if (d == UP) name[slot] = LETTERS.charAt((i + 1) % n);
        else if (d == DOWN) name[slot] = LETTERS.charAt((i + n - 1) % n);
        else if (d == LEFT || d == BACK) { if (slot > 0) slot--; }
        else if (d == RIGHT) { if (slot < 2) slot++; }
        else if (d == OK && slot < 2) slot++;
        else { commit(); return; }
        snd(Host.BLIP);
    }
    private void commit() {
        String s = new String(name);
        host.save("name", s);
        newRow = scores.add(s, score);
        host.save("pending", "0");
        snd(Host.BONUS);
        go(TABLE);
    }

    // ---------------------------------------------------------------- drawing
    void text(String s, int x, int y, int k, int c) { Font.draw(host, s, x, y, k, c); }
    void mid(String s, int y, int k, int c) { text(s, (W - Font.width(s, k)) / 2, y, k, c); }
    void right(String s, int x, int y, int k, int c) { text(s, x - Font.width(s, k), y, k, c); }
    boolean blink(int ms) { return (now - stateAt) / ms % 2 == 0; }
    void bar(String l, String c, String r) {
        host.rect(0, H - FOOT, W, FOOT, BAR);
        int y = H - FOOT + 4;
        text(l, 4, y, 2, CYAN); mid(c, y, 2, WHITE); right(r, W - 4, y, 2, CYAN);
    }

    void draw() {
        host.rect(0, 0, W, H, BLACK);
        switch (state) {
            case ABOUT: drawAbout(); break;
            case TITLE: drawTitle(); break;
            case ENTRY: drawEntry(); break;
            case TABLE: drawTable(); break;
            default: drawBoard();
        }
    }
    private void drawAbout() {
        String[] m = about();
        int n = m.length + 2, gap = Math.min(23, (H - FOOT - 56) / n), y = 54;
        mid("ABOUT", 14, 4, GREEN);
        for (int i = 0; i < m.length; i++, y += m[i - 1].isEmpty() ? gap * 2 / 3 : gap) mid(m[i], y, 2, i > 6 ? WHITE : i > 3 ? MAGENTA : YELLOW);
        mid("A GAME BY", y, 2, GREY);
        mid("riddlesdumbapps", y + gap, 2, CYAN);
        bar("", "OK = MENU", "");
    }
    void drawPause() {
        String[] m = { "RESUME", "SOUND: " + (soundOn ? "ON" : "OFF"), "END GAME" };
        int y = H / 3 - 20;
        host.rect(20, y, W - 40, 132, YELLOW);
        host.rect(23, y + 3, W - 46, 126, BLACK);
        mid("PAUSED", y + 12, 3, YELLOW);
        for (int i = 0; i < 3; i++) {
            if (i == pauseMenu) host.rect(28, y + 42 + i * 28, W - 56, 24, BAR);
            mid(m[i], y + 47 + i * 28, 2, i == pauseMenu ? YELLOW : WHITE);
        }
        bar("", "OK = SELECT", "");
    }
    private void drawTitle() {
        int y = H / 12 + 14;
        String[] t = title.split("\n");
        int th = 8 * logoSize + 2;
        for (int i = 0; i < t.length; i++) mid(t[i], y + 34 - (t.length - i) * th, logoSize, GREEN);
        drawLogo(y + 62);
        String[] m = { "PLAY", "HIGH SCORES", "SOUND: " + (soundOn ? "ON" : "OFF"), "ABOUT" };
        int gap = H < 380 ? 24 : 32, my = y + 108;
        for (int i = 0; i < 4; i++) {
            if (i == menu) host.rect(20, my + i * gap - 6, W - 40, 26, BAR);
            mid(m[i], my + i * gap, 2, i == menu ? YELLOW : WHITE);
            if (i == menu && blink(300)) text(">", 26, my + i * gap, 2, YELLOW);
        }
        ArrayList<Scores.Row> d = scores.top();
        int ty = my + 4 * gap + (H - FOOT - my - 4 * gap) / 2 - 18;
        mid("ALL TIME HIGH SCORE", ty, 2, GREY);
        mid(d.isEmpty() ? "---" : d.get(0).name + " " + d.get(0).score, ty + 20, 2, CYAN);
        bar("", "OK = SELECT", "");
    }
    void box(String a, int c, String b) {
        int h = b == null ? 44 : 70, y = H / 3;
        host.rect(20, y, W - 40, h, c);
        host.rect(23, y + 3, W - 46, h - 6, BLACK);
        mid(a, y + 12, 3, c);
        if (b != null) mid(b, y + 45, 2, WHITE);
    }
    private void drawEntry() {
        int y = H / 14;
        mid("NEW HIGH SCORE", y, 2, blink(250) ? YELLOW : RED);
        mid("" + score, y + 28, 5, WHITE);
        mid("ENTER INITIALS", y + 84, 2, CYAN);
        int k = 8, w = 6 * k + 12, x0 = (W - 3 * w + 12 + k) / 2, ly = y + 140;
        for (int i = 0; i < 3; i++) {
            int x = x0 + i * w, c = i == slot ? YELLOW : GREEN;
            text("" + name[i], x, ly, k, c);
            if (i != slot || blink(300)) host.rect(x, ly + 64, 5 * k, 4, c);
            if (i == slot) for (int j = 0; j < 8; j++) {
                host.rect(x + 18 - j * 2, ly - 22 + j * 2, 4 + j * 4, 2, WHITE);
                host.rect(x + 18 - j * 2, ly + 90 - j * 2, 4 + j * 4, 2, WHITE);
            }
        }
        if (H > 380) { mid("UP/DOWN = LETTER", ly + 112, 2, GREY); mid("OR USE NUMBER KEYS", ly + 134, 2, GREY); }
        bar(slot > 0 ? "< BACK" : "", "", slot < 2 ? "OK = NEXT" : "OK = DONE");
    }
    private void drawTable() {
        ArrayList<Scores.Row> l = scores.top();
        mid("HIGH SCORES", 10, 3, GREEN);
        mid("TOP 10", 38, 2, RED);
        int top = 62, gap = Math.min(31, (H - FOOT - top - 4) / 10);
        for (int i = 0; i < 10; i++) {
            int y = top + i * gap;
            boolean mine = i == newRow;
            int c = mine ? (blink(200) ? WHITE : RED) : RANK[i];
            right(ORD[i], 58, y, 2, c);
            boolean has = i < l.size();
            text(has ? l.get(i).name : "---", 78, y, 2, has ? c : 0xFF55556A);
            right(has ? "" + l.get(i).score : "0", W - 14, y, 2, has ? c : 0xFF55556A);
        }
        bar("OK = PLAY", "", "0 = MENU");
    }
}
