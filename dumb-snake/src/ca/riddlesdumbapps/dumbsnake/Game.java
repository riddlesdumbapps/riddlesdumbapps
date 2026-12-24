package ca.riddlesdumbapps.dumbsnake;
import java.util.ArrayList;
import java.util.Random;

/** All rules, screens and drawing. No Android code, so it can be tested on a PC. */
final class Game {
    // Buttons. DIGIT + n is keypad digit n.
    static final int UP = 0, RIGHT = 1, DOWN = 2, LEFT = 3, OK = 4, BACK = 7, DIGIT = 10;
    static final int ABOUT = 0, TITLE = 1, PLAY = 2, PAUSE = 3, DEAD = 4, ENTRY = 5, TABLE = 6;

    static final int BLACK = 0xFF000000, WHITE = 0xFFFFFFFF, GREEN = 0xFF39FF5A, DKGREEN = 0xFF14B83A,
        RED = 0xFFFF3B3B, YELLOW = 0xFFFFE02E, CYAN = 0xFF2EE6FF, GREY = 0xFFA8A8B8, BAR = 0xFF20203A,
        FIELD = 0xFF0A0E1C, WALL = 0xFF4A5CFF, MAGENTA = 0xFFFF5CF0;
    static final int[] RANK = { WHITE, YELLOW, 0xFFFFA62E, 0xFFFF7A5C, MAGENTA, 0xFFC78CFF, 0xFF8CA6FF, CYAN, 0xFF4DFFC3, GREEN };
    static final String[] ORD = { "1ST","2ND","3RD","4TH","5TH","6TH","7TH","8TH","9TH","10TH" };
    static final String LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789.-! ";
    static final String[] PAD = { " 0", ".-!1", "ABC2", "DEF3", "GHI4", "JKL5", "MNO6", "PQRS7", "TUV8", "WXYZ9" };
    static final int CELL = 14, HEAD = 26, FOOT = 22;
    static final int BONUS_MS = 6000;

    final Host host;
    final Scores scores;
    final Random rnd;
    int W = 240, H = 427, cols = 16, rows = 26;
    int state;
    long now, stateAt;
    boolean soundOn;

    int[] body = new int[0];          // ring buffer of cells, y * cols + x
    int headIdx, len, grow;
    boolean[] used = new boolean[0];
    int dir, apple, bonus = -1, eaten, score, best;
    long bonusLeft;
    final ArrayList<Integer> turns = new ArrayList<Integer>();
    long sinceStep;

    int menu;
    int pauseMenu;
    long readyMs;
    String target = "";
    char[] name = { 'A', 'A', 'A' };
    int slot, typedDigit = -1, typedIdx;
    long typedAt;
    int newRow = -1;

    Game(Host h, Random r, long t) {
        host = h; rnd = r; now = t;
        scores = new Scores(h);
        soundOn = !"0".equals(h.load("sound", "1"));
        String n = h.load("name", "AAA");
        if (n.length() == 3) name = n.toCharArray();
        int pending = 0;
        try { pending = Integer.parseInt(h.load("pending", "0")); } catch (NumberFormatException e) { }
        if (pending > 0 && scores.qualifies(pending)) { score = pending; go(ENTRY); }
        else go(TITLE);
    }

    void size(int w, int h) {
        W = w; H = h;
        // The board is only re-cut between games, so a resize can't break a run.
        if (state != PLAY && state != PAUSE && state != DEAD) cut();
    }
    private void cut() {
        cols = Math.min(24, (W - 6) / CELL);
        rows = Math.min(40, (H - HEAD - FOOT - 8) / CELL);
    }
    void go(int s) { state = s; stateAt = now; if (s == ENTRY) { slot = 0; typedDigit = -1; } if (s == PAUSE) pauseMenu = 0; }
    private void snd(int id) { if (soundOn) host.sound(id); }

    // ---------------------------------------------------------------- rules
    void start() {
        cut();
        body = new int[cols * rows];
        used = new boolean[cols * rows];
        len = 0; headIdx = -1; grow = 0; dir = RIGHT; eaten = 0; score = 0; bonus = -1; sinceStep = 0;
        turns.clear();
        ArrayList<Scores.Row> d = scores.top();
        best = d.isEmpty() ? 0 : d.get(0).score;
        target = d.isEmpty() ? "SET A RECORD" : "BEAT " + d.get(0).name + " " + best;
        readyMs = 1200;
        for (int i = 0; i < 4; i++) push(rows / 2 * cols + 2 + i);
        apple = freeCell();
        go(PLAY);
    }
    private void push(int c) { headIdx = (headIdx + 1) % body.length; body[headIdx] = c; used[c] = true; len++; }
    int cell(int back) { return body[(headIdx - back + body.length * 2) % body.length]; }
    private int freeCell() {
        int n = 0;
        for (int i = 0; i < used.length; i++) if (!used[i] && i != apple && i != bonus) n++;
        if (n == 0) return -1;
        int k = rnd.nextInt(n);
        for (int i = 0; i < used.length; i++) if (!used[i] && i != apple && i != bonus && k-- == 0) return i;
        return -1;
    }
    /** Milliseconds per move: starts gentle, speeds up with every apple. */
    int stepMs() { return Math.max(68, 160 - eaten * 3); }

    void tick(long t) {
        long dt = Math.max(0, Math.min(100, t - now));
        now = t;
        if (state == PLAY && now - stateAt > readyMs) {
            sinceStep += dt;
            if (bonus >= 0 && (bonusLeft -= dt) <= 0) bonus = -1;
            while (state == PLAY && sinceStep >= stepMs()) { sinceStep -= stepMs(); step(); }
        } else if (state == DEAD && now - stateAt > 1600) afterDeath();
    }
    private void afterDeath() {
        if (scores.qualifies(score)) {
            host.save("pending", "" + score);
            snd(Host.FANFARE);
            go(ENTRY);
        } else { newRow = -1; go(TABLE); }
    }
    void step() {
        if (!turns.isEmpty()) dir = turns.remove(0);
        int c = cell(0), x = c % cols, y = c / cols;
        if (dir == UP) y--; else if (dir == DOWN) y++; else if (dir == LEFT) x--; else x++;
        if (x < 0 || y < 0 || x >= cols || y >= rows) { die(); return; }
        int n = y * cols + x;
        if (grow > 0) grow--; else { used[cell(len - 1)] = false; len--; }   // tail moves first
        if (used[n]) { len++; used[cell(len - 1)] = true; die(); return; }
        push(n);
        if (n == apple) {
            eaten++; score += 10; grow++;
            snd(Host.EAT);
            apple = freeCell();
            if (apple < 0) { die(); return; }        // board full: you beat it
            if (eaten % 5 == 0 && bonus < 0) { bonus = freeCell(); bonusLeft = BONUS_MS; }
        } else if (n == bonus) {
            score += bonusValue(); bonus = -1;
            snd(Host.BONUS);
        }
    }
    int bonusValue() { return 10 + (int) (bonusLeft * 5 / BONUS_MS) * 10; }
    private void die() { snd(Host.DIE); go(DEAD); }

    // ---------------------------------------------------------------- input
    void suspend() { if (state == PLAY) go(PAUSE); }

    void press(int k, boolean repeat) {
        if (repeat && (state != ENTRY || k > LEFT)) return;
        int d = k;
        if (state != ENTRY) {                         // 2/4/6/8 steer, 5 selects, 0 goes back
            if (k == DIGIT + 2) d = UP; else if (k == DIGIT + 8) d = DOWN;
            else if (k == DIGIT + 4) d = LEFT; else if (k == DIGIT + 6) d = RIGHT;
            else if (k == DIGIT + 5) d = OK; else if (k == DIGIT) d = BACK;
        }
        switch (state) {
            case ABOUT: if (d == OK || d == BACK) go(TITLE); break;
            case TITLE: if (k == BACK) host.exit(); else title(d); break;
            case PLAY:
                if (d <= LEFT) {
                    int last = turns.isEmpty() ? dir : turns.get(turns.size() - 1);
                    if (turns.size() < 3 && d != last && d != (last + 2) % 4) turns.add(d);
                } else if (d == BACK || d == OK) go(PAUSE);
                break;
            case PAUSE:
                if (d == UP) { pauseMenu = (pauseMenu + 2) % 3; snd(Host.BLIP); }
                else if (d == DOWN) { pauseMenu = (pauseMenu + 1) % 3; snd(Host.BLIP); }
                else if (d == BACK || d == OK && pauseMenu == 0) { sinceStep = 0; readyMs = 600; go(PLAY); }
                else if (d == OK && pauseMenu == 1) toggleSound();
                else if (d == OK) afterDeath();
                break;
            case DEAD: if (now - stateAt > 500 && (d == OK || d == BACK)) afterDeath(); break;
            case ENTRY: if (now - stateAt > 350) entry(d); break;   // ignore a last frantic turn
            case TABLE:
                if (d == OK) start();
                else if (d == BACK) go(TITLE);
                break;
        }
    }
    private void toggleSound() { soundOn = !soundOn; host.save("sound", soundOn ? "1" : "0"); snd(Host.BLIP); }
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
    private void text(String s, int x, int y, int k, int c) { Font.draw(host, s, x, y, k, c); }
    private void mid(String s, int y, int k, int c) { text(s, (W - Font.width(s, k)) / 2, y, k, c); }
    private void right(String s, int x, int y, int k, int c) { text(s, x - Font.width(s, k), y, k, c); }
    private boolean blink(int ms) { return (now - stateAt) / ms % 2 == 0; }
    private void bar(String l, String c, String r) {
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
        String[] m = { "EAT APPLES TO GROW.", "DON'T HIT THE WALLS", "OR YOUR OWN TAIL.", "", "PINK GEMS ARE EXTRA", "POINTS. BE QUICK!", "",
            "MAKE THE TOP 10,", "THEN PASS THE PHONE", "AND SEE IF ANYONE", "CAN BEAT YOU.", "" };
        int n = m.length + 2, gap = Math.min(23, (H - FOOT - 56) / n), y = 54;
        mid("ABOUT", 14, 4, GREEN);
        for (int i = 0; i < m.length; i++, y += m[i - 1].isEmpty() ? gap * 2 / 3 : gap) mid(m[i], y, 2, i > 6 ? WHITE : i > 3 ? MAGENTA : YELLOW);
        mid("A GAME BY", y, 2, GREY);
        mid("riddlesdumbapps", y + gap, 2, CYAN);
        bar("", "OK = MENU", "");
    }
    private void drawPause() {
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
        mid("DUMB", y - 26, 5, GREEN);
        mid("SNAKE", y + 17, 5, GREEN);
        int n = 13, x0 = (W - n * CELL) / 2;
        for (int i = 0; i < n - 2; i++) segment(x0 + i * CELL, y + 66 + ((i + (int) (now / 180)) % 4 < 2 ? 0 : 4), i == n - 3, RIGHT, i);
        appleAt(x0 + (n - 1) * CELL, y + 68);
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
    private void appleAt(int x, int y) {
        host.rect(x + 3, y + 3, 9, 10, RED);
        host.rect(x + 2, y + 5, 11, 6, RED);
        host.rect(x + 7, y, 2, 4, DKGREEN);
        host.rect(x + 4, y + 5, 2, 2, WHITE);
    }
    private void segment(int x, int y, boolean head, int d, int i) {
        int c = state == DEAD && blink(150) ? RED : i % 2 == 0 ? GREEN : DKGREEN;
        if (!head) { host.rect(x + 1, y + 1, CELL - 1, CELL - 1, c); return; }
        host.rect(x, y, CELL, CELL, state == DEAD ? c : YELLOW);
        int a = 3, b = 9, f = d == RIGHT || d == DOWN ? 8 : 3;
        if (d == UP || d == DOWN) { host.rect(x + a, y + f, 3, 3, BLACK); host.rect(x + b - 1, y + f, 3, 3, BLACK); }
        else { host.rect(x + f, y + a, 3, 3, BLACK); host.rect(x + f, y + b - 1, 3, 3, BLACK); }
    }
    private void drawBoard() {
        text("" + score, 6, 6, 2, WHITE);
        right("TOP " + Math.max(best, score), W - 6, 6, 2, score > best ? YELLOW : GREY);
        int bw = cols * CELL, bh = rows * CELL, ox = (W - bw) / 2, oy = HEAD + (H - HEAD - FOOT - bh) / 2;
        host.rect(ox - 3, oy - 3, bw + 6, bh + 6, WALL);
        host.rect(ox, oy, bw, bh, FIELD);
        if (apple >= 0) appleAt(ox + apple % cols * CELL, oy + apple / cols * CELL);
        if (bonus >= 0 && (bonusLeft > 2000 || bonusLeft / 150 % 2 == 0)) {
            int x = ox + bonus % cols * CELL, y = oy + bonus / cols * CELL;
            for (int i = 0; i < 7; i++) host.rect(x + 7 - i, y + i, 2 * i + 1, 1, MAGENTA);
            for (int i = 0; i < 7; i++) host.rect(x + 1 + i, y + 7 + i, 13 - 2 * i, 1, MAGENTA);
            host.rect(x + 5, y + 5, 3, 3, WHITE);
        }
        if (bonus >= 0) mid("+" + bonusValue(), 6, 2, MAGENTA);
        for (int i = len - 1; i >= 0; i--) {
            int c = cell(i);
            segment(ox + c % cols * CELL, oy + c / cols * CELL, i == 0, dir, i);
        }
        if (state == PAUSE) drawPause();
        else if (state == DEAD) { box("GAME OVER", RED, "SCORE " + score); bar("", "OK", ""); }
        else {
            if (now - stateAt < readyMs) box("READY!", GREEN, readyMs > 600 ? target : null);
            bar("", "OK = PAUSE", "");
        }
    }
    private void box(String a, int c, String b) {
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
