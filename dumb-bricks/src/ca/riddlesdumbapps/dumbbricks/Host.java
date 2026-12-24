package ca.riddlesdumbapps.dumbbricks;
/** Everything the game needs from the outside world. */
interface Host {
    int BRICK = 0, BONUS = 1, DIE = 2, BLIP = 3, FANFARE = 4, PADDLE = 5, LEVEL = 6;
    void rect(int x, int y, int w, int h, int color);
    void sound(int id);
    String load(String key, String def);
    void save(String key, String value);
    void exit();
}
