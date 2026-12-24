package com.poulx.scry;

/** Tombol overlay. Koordinat diambil dari foto referensi; kode = scan code Linux. */
final class Keys {
    static final float W = 593f, H = 279f, X0 = 143f, Y0 = 744f;
    static final int BTN_LEFT = 272, BTN_RIGHT = 273, BTN_MIDDLE = 274, WHEEL = 1000;

    static final class Key {
        final String label; final int code; final float l, t, r, b;
        Key(String label, int code, float l, float t, float r, float b) {
            this.label = label; this.code = code;
            this.l = l - X0; this.t = t - Y0; this.r = r - X0; this.b = b - Y0;
        }
    }

    private static Key k(String s, int c, int l, int r, int row) {
        int t = 744 + row * 57;
        return new Key(s, c, l, t, r, t + 51);
    }

    static final Key[] ALL = {
        k("ESC",1,144,194,0), k("1",2,201,251,0), k("2",3,258,308,0), k("3",4,315,365,0), k("4",5,372,422,0), k("5",6,429,479,0),
        k("TAB",15,144,220,1), k("Q",16,228,278,1), k("W",17,284,335,1), k("E",18,341,392,1), k("R",19,398,449,1), k("T",20,455,506,1),
        k("CAPS",58,144,235,2), k("A",30,241,292,2), k("S",31,298,349,2), k("D",32,355,406,2), k("F",33,412,463,2), k("G",34,469,520,2),
        k("SHIFT",42,143,263,3), k("Z",44,270,320,3), k("X",45,326,377,3), k("C",46,383,434,3), k("V",47,440,491,3), k("B",48,498,549,3),
        k("CTRL",29,143,206,4), k("ALT",56,212,282,4), k("SPACE",57,288,555,4)
    };

    /** Samakan tombol kanan (Shift/Ctrl/Alt) dengan tombol kiri. */
    static int normalize(int code) {
        if (code == 54) return 42;
        if (code == 97) return 29;
        if (code == 100) return 56;
        return code;
    }

    static boolean isKeyboard(int code) {
        for (Key k : ALL) if (k.code == code) return true;
        return false;
    }

    static boolean isShown(int code) {
        return code == BTN_LEFT || code == BTN_RIGHT || code == BTN_MIDDLE || isKeyboard(code);
    }
}
