package ca.riddlesdumbapps.dumbbricks;
import java.util.ArrayList;
import java.util.Random;

/** Dumb Bricks. Distances are in game units (2 screen pixels on the X320), speeds in units per second. */
final class Game extends Arcade {
    static final int COLS = 9, ROWS = 12, BW = 26, BH = 12, FW = COLS * BW, BTOP = 28, BALL = 6, PH = 7;
    static final int[] ROWCOL = { RED, 0xFFFF7A2E, 0xFFFFB52E, YELLOW, GREEN, CYAN, 0xFF6E8CFF, MAGENTA, 0xFFC78CFF, RED, 0xFFFF7A2E, 0xFFFFB52E };
    static final int SILVER = 0xFFD8D8E4, GOLD = 0xFFC9971A;
    // # = one hit, 2 = silver (two hits), 3 = gold (three). Few bricks, set low, make the early levels quick.
    static final String[][] LEVELS = {
        { "", "", "", "", "", ".#######.", "", ".#.#.#.#." },
        { "", "", "", "", "#.#.#.#.#", ".#.#.#.#.", "#.#.#.#.#" },
        { "", "", "", "", "....#....", "...###...", "..#####..", ".#######." },
        { "", "", "", "", "###...###", "###...###", "...###...", "...###..." },
        { "", "", "", "#########", "", "..#####..", "", "#########" },
        { "", "", "....2....", "...###...", "..##.##..", ".##...##.", "..##.##..", "...###...", "....2...." },
        { "", "", ".##...##.", "####.####", ".#######.", "..#####..", "...###...", "....#...." },
        { "", "", "##.###.##", "##.###.##", "...222...", "##.###.##", "##.###.##" },
        { "", "3.......3", ".2.....2.", "..#####..", "..#2#2#..", "..#####..", "..#.#.#..", ".2.....2.", "3.......3" },
        { "", "#2#2#2#2#", "", "#########", "", "2#2#2#2#2" },
        { "", "..#...#..", "...#.#...", "..#####..", ".##2#2##.", "#########", "#.#####.#", "#.#...#.#", "...#.#..." },
        { "", "2.#.2.#.2", "#.2.#.2.#", "2.#.2.#.2", "#.2.#.2.#", "2.#.2.#.2", "#.2.#.2.#" },
        { "", "#.......#", "##.....##", "###...###", "####2####", "###...###", "##.....##", "#...2...#" },
        { "222222222", "#.......#", "#.#####.#", "#.#...#.#", "#.#.3.#.#", "#.#...#.#", "#.##.##.#" },
        { "###222###", "#.......#", "#.22222.#", "#.2###2.#", "#.22222.#", "#.......#", "###...###" },
        { "#...#...#", "##..#..##", "2##.#.##2", "2#######2", "2##.#.##2", "##..#..##", "#...#...#" },
        { "2.2.2.2.2", "#########", "2.2.2.2.2", "#########", "2.2.2.2.2", "#########", "2.2.2.2.2" },
        { "222222222", "2.......2", "2.#####.2", "2.#333#.2", "2.#####.2", "2.......2", "222.2.222" },
        { "33.....33", "3#2...2#3", ".2#2.2#2.", "..2#3#2..", ".2#2.2#2.", "3#2...2#3", "33.....33" },
        { "3#2#3#2#3", ".2.2.2.2.", "#3#2#2#3#", ".2.2.2.2.", "3#2#3#2#3", ".2.2.2.2." },
    };
    static final class Ball { float x, y, vx, vy; boolean stuck; }
    static final class Drop { float x, y; char kind; }

    int fh = 373, level, lives, left, hits, broken;
    long launchedAt;
    String target;
    int[] brick = new int[COLS * ROWS];
    final ArrayList<Ball> balls = new ArrayList<Ball>();
    final ArrayList<Drop> drops = new ArrayList<Drop>();
    float px, moveMs;                    // paddle centre; how long the arrow has been held
    boolean holdL, holdR, lastR;
    long wideMs, slowMs, readyMs, flashMs;
    char got;

    Game(Host h, Random r, long t) { super(h, r, t, "DUMB\nBRICKS", 4); }

    @Override void layout() { fh = Math.min(373, H - HEAD - FOOT - 6); }
    int paddleW() { int w = Math.max(42, 80 - 4 * (level - 1)); return wideMs > 0 ? Math.max(68, w + 22) : w; }
    int paddleY() { return fh - 18; }
    /** Faster each level and with each paddle hit; the S capsule slows it for a while. */
    float speed() {
        float v = Math.min(370, 255 + 6 * (level - 1) + Math.min(50, hits * 2));
        return slowMs > 0 ? v * .7f : v;
    }

    @Override void newGame() { lives = 3; level = 0;
        ArrayList<Scores.Row> l = scores.top();
        target = l.isEmpty() ? "SET A RECORD!" : "BEAT " + l.get(0).name + " " + l.get(0).score;
        px = FW / 2f; holdL = holdR = false; nextLevel(); }
    void nextLevel() {
        level++;
        String[] m = LEVELS[(level - 1) % LEVELS.length];
        left = 0; broken = 0;
        for (int i = 0; i < brick.length; i++) {
            char c = i / COLS < m.length && m[i / COLS].length() > 0 ? m[i / COLS].charAt(i % COLS) : '.';
            brick[i] = c == '#' ? 1 : c == '2' ? 2 : c == '3' ? 3 : 0;
            if (brick[i] > 0) left++;
        }
        serve();
    }
    void serve() {
        balls.clear(); drops.clear();
        wideMs = slowMs = flashMs = 0; hits = 0; readyMs = 500;
        Ball b = new Ball(); b.stuck = true; balls.add(b);
        carry(b);
    }
    private void carry(Ball b) { b.x = px + 4 - BALL / 2f; b.y = paddleY() - BALL; }

    // ---------------------------------------------------------------- input
    @Override void playPress(int k, boolean repeat) {
        if (k == LEFT || k == RIGHT) {
            if (k == LEFT ? !holdL : !holdR) moveMs = 0;
            if (k == LEFT) holdL = true; else holdR = true;
            if (!repeat) lastR = k == RIGHT;
        }
        if (repeat) return;
        boolean stuck = false;
        for (Ball b : balls) stuck |= b.stuck;
        if (k == BACK) suspend();
        else if (stuck && (k == OK || k == UP)) launch();
        else if (k == OK && now - launchedAt > 500) suspend();      // a double press on launch must not pause
    }
    @Override void release(int k) {
        int d = asArrow(k);
        if (d == LEFT) { holdL = false; moveMs = 0; }
        if (d == RIGHT) { holdR = false; moveMs = 0; }
    }
    @Override void suspend() { holdL = holdR = false; super.suspend(); readyMs = Math.max(readyMs, 900); }
    @Override void drag(float x) { if (state == PLAY) { px = x - (W - FW) / 2f; clamp(); } }
    private void clamp() { float h = paddleW() / 2f; px = Math.max(h, Math.min(FW - h, px)); }
    private void launch() {
        if (readyMs > 0) return;
        launchedAt = now;
        for (Ball b : balls) if (b.stuck) { b.stuck = false; aim(b); snd(Host.PADDLE); }
    }
    /** Where the ball meets the paddle sets its angle: straight up in the middle, up to 60 degrees at the ends. */
    private void aim(Ball b) {
        float o = (b.x + BALL / 2f - px) / (paddleW() / 2f + BALL / 2f);
        o = Math.max(-1, Math.min(1, o));
        if (Math.abs(o) < .06f) o = o < 0 ? -.06f : .06f;
        double a = o * Math.PI / 3;
        // Hunting the last few bricks is the slow part, so bend a near miss toward one: a lot early on, less later.
        if (left <= (level <= 5 ? 7 : 4)) {
            double help = level <= 5 ? .8 : level <= 10 ? .4 : .2, bend = help;
            for (int i = 0; i < brick.length; i++) {
                if (brick[i] == 0) continue;
                double t = Math.atan2(i % COLS * BW + BW / 2f - b.x - BALL / 2f, b.y - (BTOP + i / COLS * BH + BH / 2f));
                if (Math.abs(t) <= Math.PI / 3 && Math.abs(t - o * Math.PI / 3) < bend) { bend = Math.abs(t - o * Math.PI / 3); a = t; }
            }
        }
        b.vx = (float) Math.sin(a); b.vy = -(float) Math.cos(a);
    }

    // ---------------------------------------------------------------- rules
    @Override void play(long dt) {
        // A tap nudges; holding ramps up to full speed in a fifth of a second.
        if (holdL || holdR) {
            moveMs += dt;
            float v = 150 + 280 * Math.min(1, moveMs / 200f);
            px += (holdL && holdR ? lastR : holdR) ? v * dt / 1000 : -v * dt / 1000;
        }
        clamp();
        for (Ball b : balls) if (b.stuck) carry(b);
        if (readyMs > 0) { readyMs -= dt; return; }
        flashMs -= dt; wideMs -= dt; slowMs -= dt;

        for (int i = drops.size() - 1; i >= 0; i--) {
            Drop d = drops.get(i);
            d.y += 75 * dt / 1000f;
            if (d.y + 16 >= paddleY() && d.y <= paddleY() + PH && Math.abs(d.x - px) < paddleW() / 2f + 11) { drops.remove(i); collect(d.kind); }
            else if (d.y > fh) drops.remove(i);
        }
        float dist = speed() * dt / 1000;
        int steps = Math.max(1, (int) Math.ceil(dist / 2));
        for (int s = 0; s < steps; s++)
            for (int i = balls.size() - 1; i >= 0; i--) {
                Ball b = balls.get(i);
                if (b.stuck) continue;
                if (moveBall(b, dist / steps)) return;          // level cleared
                if (b.y > fh) balls.remove(i);
            }
        if (balls.isEmpty()) {
            snd(Host.DIE);
            if (--lives <= 0) go(DEAD); else serve();
        }
    }
    private boolean moveBall(Ball b, float d) {
        b.x += b.vx * d;
        if (b.x < 0) { b.x = 0; b.vx = Math.abs(b.vx); }
        if (b.x > FW - BALL) { b.x = FW - BALL; b.vx = -Math.abs(b.vx); }
        if (smash(b)) { b.x -= b.vx * d; b.vx = -b.vx; }
        if (left > 0) {
            b.y += b.vy * d;
            if (b.y < 0) { b.y = 0; b.vy = Math.abs(b.vy); }
            if (smash(b)) { b.y -= b.vy * d; b.vy = -b.vy; }
        }
        if (left == 0) { score += 100 * level; snd(Host.LEVEL); nextLevel(); return true; }
        float half = paddleW() / 2f;
        if (b.vy > 0 && b.y + BALL >= paddleY() && b.y < paddleY() + PH && b.x + BALL > px - half && b.x < px + half) {
            b.y = paddleY() - BALL; hits++; aim(b); snd(Host.PADDLE);
        }
        return false;
    }
    /** Damages at most one brick (the one the ball overlaps most) and says whether it bounced. */
    private boolean smash(Ball b) {
        int best = -1; float area = 0;
        int c0 = (int) (b.x / BW), c1 = Math.min(COLS - 1, (int) ((b.x + BALL - .01f) / BW));
        int r0 = (int) Math.floor((b.y - BTOP) / BH), r1 = (int) Math.floor((b.y + BALL - .01f - BTOP) / BH);
        for (int r = Math.max(0, r0); r <= Math.min(ROWS - 1, r1); r++) for (int c = c0; c <= c1; c++) {
            if (brick[r * COLS + c] == 0) continue;
            float w = Math.min(b.x + BALL, (c + 1) * BW) - Math.max(b.x, c * BW);
            float h = Math.min(b.y + BALL, BTOP + (r + 1) * BH) - Math.max(b.y, BTOP + r * BH);
            if (w * h > area) { area = w * h; best = r * COLS + c; }
        }
        if (best < 0) return false;
        snd(Host.BRICK);
        if (--brick[best] > 0) { score += 5; return true; }
        left--; broken++;
        score += 10 * (1 + (ROWS - 1 - best / COLS) / 2);       // higher rows pay more
        boolean gift = broken == (level <= 5 ? 2 : 12);         // every level hands out one sure multi-ball
        if (gift || drops.size() < 2 && rnd.nextInt(100) < 16) {
            Drop d = new Drop();
            d.x = best % COLS * BW + BW / 2f; d.y = BTOP + best / COLS * BH;
            int k = rnd.nextInt(20);
            d.kind = gift ? 'M' : k < 7 ? 'W' : k < 13 ? 'M' : k < 18 ? 'S' : '+';
            drops.add(d);
        }
        return true;
    }
    void collect(char k) {
        score += 50; got = k; flashMs = 1000;
        snd(Host.BONUS);
        if (k == 'W') { wideMs = 15000; clamp(); }
        else if (k == 'S') slowMs = 10000;
        else if (k == '+') lives = Math.min(5, lives + 1);
        else for (int i = balls.size() - 1; i >= 0 && balls.size() < 6; i--) {
            Ball a = balls.get(i);
            if (a.stuck) continue;
            for (int s = -1; s <= 1 && balls.size() < 6; s += 2) {
                Ball b = new Ball();
                b.x = a.x; b.y = a.y;
                double t = s * Math.PI / 9;
                b.vx = (float) (a.vx * Math.cos(t) - a.vy * Math.sin(t));
                b.vy = (float) (a.vx * Math.sin(t) + a.vy * Math.cos(t));
                if (Math.abs(b.vy) < .3f) {              // never let a ball skim sideways forever
                    b.vy = b.vy < 0 ? -.3f : .3f;
                    b.vx = b.vx < 0 ? -.954f : .954f;
                }
                balls.add(b);
            }
        }
    }

    // ---------------------------------------------------------------- drawing
    private void brickAt(int x, int y, int c) {
        host.rect(x + 1, y + 1, BW - 2, BH - 2, c);
        host.rect(x + 1, y + BH - 3, BW - 2, 2, c >> 1 & 0x7F7F7F | BLACK);
    }
    private void paddleAt(int x, int y, int w) {
        host.rect(x, y, w, PH, WHITE);
        host.rect(x, y, 8, PH, CYAN); host.rect(x + w - 8, y, 8, PH, CYAN);
    }
    @Override void drawLogo(int y) {
        y -= 20;
        int x = (W - 6 * BW) / 2;
        for (int i = 0; i < 12; i++) if (i != 8) brickAt(x + i % 6 * BW, y + i / 6 * BH, ROWCOL[i % 6]);
        host.rect(x + 2 * BW + 10, y + 27 + Math.abs((int) (now / 40 % 24) - 12), BALL, BALL, WHITE);
        paddleAt(x + 2 * BW - 10, y + 47, 46);
    }
    private static int dropColor(char k) { return k == 'W' ? CYAN : k == 'M' ? YELLOW : k == 'S' ? GREEN : MAGENTA; }

    @Override String[] about() {
        return new String[] { "BREAK EVERY BRICK.", "DON'T LET THE BALL", "GET PAST YOU.", "", "CATCH FALLING TILES", "FOR POWER-UPS!", "",
            "MAKE THE TOP 10,", "THEN PASS THE PHONE", "AND SEE IF ANYONE", "CAN BEAT YOU.", "" };
    }
    @Override void drawBoard() {
        text("" + score, 6, 6, 2, WHITE);
        if (flashMs > 0 && state == PLAY) mid(got == 'W' ? "WIDE" : got == 'M' ? "MULTI" : got == 'S' ? "SLOW" : "1 UP", 6, 2, dropColor(got));
        else mid("L" + level, 6, 2, YELLOW);
        for (int i = 0; i < lives; i++) { host.rect(W - 6 - (i + 1) * 15, 11, 12, 5, WHITE); }
        int ox = (W - FW) / 2, oy = HEAD + 3;
        host.rect(ox - 3, oy - 3, FW + 6, fh + 3, WALL);
        host.rect(ox, oy, FW, fh, FIELD);
        for (int i = 0; i < brick.length; i++) if (brick[i] > 0)
            brickAt(ox + i % COLS * BW, oy + BTOP + i / COLS * BH, brick[i] == 3 ? GOLD : brick[i] == 2 ? SILVER : ROWCOL[i / COLS]);
        for (Drop d : drops) {
            int x = ox + Math.round(d.x) - 11, y = oy + Math.round(d.y);
            if (y + 18 > oy + fh) continue;
            host.rect(x, y, 22, 18, dropColor(d.kind));
            text("" + d.kind, x + 6, y + 2, 2, BLACK);
        }
        int w = paddleW();
        if (wideMs <= 0 || wideMs > 2500 || wideMs / 150 % 2 == 0 || state != PLAY) paddleAt(ox + Math.round(px - w / 2f), oy + paddleY(), w);
        else host.rect(ox + Math.round(px - w / 2f), oy + paddleY(), w, PH, CYAN);   // about to shrink
        boolean stuck = false;
        for (Ball b : balls) {
            stuck |= b.stuck;
            int y = oy + Math.round(b.y);
            if (y + BALL <= oy + fh) host.rect(ox + Math.round(b.x), y, BALL, BALL, slowMs > 0 ? GREEN : WHITE);
        }
        if (state == PAUSE) drawPause();
        else if (state == DEAD) { box("GAME OVER", RED, "SCORE " + score); bar("", "OK", ""); }
        else {
            if (stuck) { mid("LEVEL " + level, oy + 180, 3, YELLOW); if (level == 1 && score == 0) mid(target, oy + 212, 2, WHITE); }
            else if (readyMs > 0) mid("READY!", oy + 180, 3, GREEN);
            bar("", stuck ? "OK = LAUNCH" : "OK = PAUSE", "");
        }
    }
}
