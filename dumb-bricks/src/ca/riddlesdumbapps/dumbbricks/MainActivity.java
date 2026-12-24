package ca.riddlesdumbapps.dumbbricks;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import java.util.Random;

public class MainActivity extends Activity {
    private GameView view;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        view = new GameView(this);
        setContentView(view);
    }
    @Override protected void onPause() { super.onPause(); view.game.suspend(); view.running = false; }
    @Override protected void onResume() { super.onResume(); view.running = true; view.invalidate(); }
    @Override protected void onDestroy() { super.onDestroy(); view.release(); }
    @Override public void onWindowFocusChanged(boolean f) {
        super.onWindowFocusChanged(f);
        if (f) view.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        else view.game.suspend();
    }

    private int button(KeyEvent e) {
        int k = e.getKeyCode();
        if (k >= KeyEvent.KEYCODE_0 && k <= KeyEvent.KEYCODE_9) return Game.DIGIT + k - KeyEvent.KEYCODE_0;
        switch (k) {
            case KeyEvent.KEYCODE_DPAD_UP: return Game.UP;
            case KeyEvent.KEYCODE_DPAD_DOWN: return Game.DOWN;
            case KeyEvent.KEYCODE_DPAD_LEFT: return Game.LEFT;
            case KeyEvent.KEYCODE_DPAD_RIGHT: return Game.RIGHT;
            case KeyEvent.KEYCODE_DPAD_CENTER: case KeyEvent.KEYCODE_ENTER: return Game.OK;
            case KeyEvent.KEYCODE_BACK: case KeyEvent.KEYCODE_DEL: case KeyEvent.KEYCODE_CLEAR: return Game.BACK;
        }
        return -1;
    }
    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
        int b = button(e);
        if (b < 0) return super.dispatchKeyEvent(e);               // volume, call, etc. work as usual
        if (down) view.game.press(b, e.getRepeatCount() > 0); else view.game.release(b);
        return true;
    }

    static final class GameView extends View implements Host {
        final Game game;
        boolean running = true;
        private final Activity act;
        private final SharedPreferences prefs;
        private final Paint paint = new Paint();
        private final SoundPool pool;
        private final int[] ids = new int[7];
        private Canvas canvas;
        private int unit = 1, offX, offY;
        private float downX, downY;

        GameView(Activity a) {
            super(a);
            act = a;
            prefs = a.getSharedPreferences("dumbbricks", Context.MODE_PRIVATE);
            pool = new SoundPool.Builder().setMaxStreams(3).setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
            int[] res = { R.raw.brick, R.raw.bonus, R.raw.die, R.raw.blip, R.raw.fanfare, R.raw.paddle, R.raw.level };
            for (int i = 0; i < ids.length; i++) ids[i] = pool.load(a, res[i], 1);
            game = new Game(this, new Random(), SystemClock.uptimeMillis());
            setFocusable(true);
            setFocusableInTouchMode(true);
        }
        void release() { pool.release(); }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            unit = Math.max(1, Math.min(w / 240, h / 320));
            int vw = Math.min(w / unit, 280), vh = h / unit;
            offX = (w - vw * unit) / 2; offY = (h - vh * unit) / 2;
            game.size(vw, vh);
        }
        @Override protected void onDraw(Canvas c) {
            game.tick(SystemClock.uptimeMillis());
            canvas = c;
            c.drawColor(Game.BLACK);
            game.draw();
            boolean playing = game.state == Game.PLAY;
            if (getKeepScreenOn() != playing) setKeepScreenOn(playing);
            if (running) { if (playing) postInvalidateOnAnimation(); else postInvalidateDelayed(40); }
        }
        /** Touch is only for tablets: drag = paddle, swipe = arrows in menus, tap = OK. */
        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction() == MotionEvent.ACTION_DOWN) { downX = e.getX(); downY = e.getY(); }
            else if (e.getAction() == MotionEvent.ACTION_MOVE) game.drag((e.getX() - offX) / unit);
            else if (e.getAction() == MotionEvent.ACTION_UP) {
                float dx = e.getX() - downX, dy = e.getY() - downY, min = 16 * unit;
                boolean swipe = Math.max(Math.abs(dx), Math.abs(dy)) > min;
                if (swipe && game.state == Game.PLAY) return true;
                if (swipe)
                    game.press(Math.abs(dx) > Math.abs(dy) ? (dx > 0 ? Game.RIGHT : Game.LEFT) : (dy > 0 ? Game.DOWN : Game.UP), false);
                else game.press(Game.OK, false);
            }
            return true;
        }

        @Override public void rect(int x, int y, int w, int h, int color) {
            paint.setColor(color);
            canvas.drawRect(offX + x * unit, offY + y * unit, offX + (x + w) * unit, offY + (y + h) * unit, paint);
        }
        @Override public void sound(int id) { pool.play(ids[id], 1f, 1f, 1, 0, 1f); }
        @Override public String load(String k, String d) { return prefs.getString(k, d); }
        @Override public void save(String k, String v) { prefs.edit().putString(k, v).apply(); }
        @Override public void exit() { act.finish(); }
    }
}
