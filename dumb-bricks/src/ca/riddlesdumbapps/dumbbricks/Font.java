package ca.riddlesdumbapps.dumbbricks;
/** 5x7 pixel font, column bytes, bit 0 = top. Covers ' ' to 'Z'. */
final class Font {
    static final String D =
    "0000000000"+"00005F0000"+"0007000700"+"147F147F14"+"242A7F2A12"+"2313086462"+"3649562050"+"0008070300"+
    "001C224100"+"0041221C00"+"2A1C7F1C2A"+"08083E0808"+"0080703000"+"0808080808"+"0000606000"+"2010080402"+
    "3E5149453E"+"00427F4000"+"7249494946"+"2141494D33"+"1814127F10"+"2745454539"+"3C4A494931"+"4121110907"+
    "3649494936"+"464949291E"+"0000140000"+"0040340000"+"0008142241"+"1414141414"+"0041221408"+"0201590906"+
    "3E415D594E"+"7C1211127C"+"7F49494936"+"3E41414122"+"7F4141413E"+"7F49494941"+"7F09090901"+"3E41415173"+
    "7F0808087F"+"00417F4100"+"2040413F01"+"7F08142241"+"7F40404040"+"7F021C027F"+"7F0408107F"+"3E4141413E"+
    "7F09090906"+"3E4151215E"+"7F09192946"+"2649494932"+"03017F0103"+"3F4040403F"+"1F2040201F"+"3F4038403F"+
    "6314081463"+"0304780403"+"6159494D43";
    static final int[] C = new int[D.length() / 2];
    static { for (int i = 0; i < C.length; i++) C[i] = Integer.parseInt(D.substring(i * 2, i * 2 + 2), 16); }

    private static final String LOWER = "abdeilmprsu";
    private static final int[] L = { 0x20,0x54,0x54,0x78,0x40, 0x7F,0x28,0x44,0x44,0x38, 0x38,0x44,0x44,0x28,0x7F, 0x38,0x54,0x54,0x54,0x18,
        0x00,0x44,0x7D,0x40,0x00, 0x00,0x41,0x7F,0x40,0x00, 0x7C,0x04,0x78,0x04,0x78, 0xFC,0x18,0x24,0x24,0x18,
        0x7C,0x08,0x04,0x04,0x08, 0x48,0x54,0x54,0x54,0x24, 0x3C,0x40,0x40,0x20,0x7C };

    static int width(String s, int k) { return s.length() * 6 * k - k; }

    static void draw(Host h, String s, int x, int y, int k, int color) {
        for (int i = 0; i < s.length(); i++, x += 6 * k) {
            int low = LOWER.indexOf(s.charAt(i));
            int[] C = low >= 0 ? L : Font.C;
            int g = low >= 0 ? low * 5 : (s.charAt(i) - ' ') * 5;
            if (g < 0 || g + 5 > C.length) continue;
            for (int c = 0; c < 5; c++) for (int r = 0; r < 8; r++) {
                if ((C[g + c] >> r & 1) == 0) continue;
                int n = 1;
                while (r + n < 8 && (C[g + c] >> (r + n) & 1) != 0) n++;
                h.rect(x + c * k, y + r * k, k, n * k, color);
                r += n;
            }
        }
    }
}
