package jaffa.client;

import java.util.*;

/** Our own 5x7 dot letters: seven rows per sign, five bits each. Capitals only, as on a cartridge. */
final class Font {
    private static final String SHAPES = """
        A 0E11111F111111 B 1E11111E11111E C 0E11101010110E D 1E11111111111E E 1F10101E10101F F 1F10101E101010 G 0E11101711110E H 1111111F111111 I 0E04040404040E
        J 0702020202120C K 11121418141211 L 1010101010101F M 111B1515111111 N 11191513111111 O 0E11111111110E P 1E11111E101010 Q 0E11111115120D R 1E11111E141211
        S 0F10100E01011E T 1F040404040404 U 1111111111110E V 11111111110A04 W 11111115151B11 X 11110A040A1111 Y 11110A04040404 Z 1F01020408101F
        0 0E11131519110E 1 040C040404040E 2 0E11010608101F 3 0E11010601110E 4 02060A121F0202 5 1F101E0101110E 6 0608101E11110E 7 1F010204080808 8 0E11110E11110E 9 0E11110F01020C
        . 0000000000040C , 00000000040408 : 000C0C000C0C00 - 0000001F000000 + 0004041F040400 / 01010204081010 ? 0E110102040004 ! 04040404040004 % 18190204081303
        ( 02040808080402 ) 08040202020408 < 02040810080402 > 08040201020408 ' 04040800000000 _ 0000000000001F # 0A0A1F0A1F0A0A = 00001F001F0000 * 0004150E150400
        """;
    private static final Map<Character, int[]> ROWS = new HashMap<>();
    static {
        String[] t = SHAPES.trim().split("\\s+");
        for (int i = 0; i < t.length; i += 2) { int[] r = new int[7]; for (int k = 0; k < 7; k++) r[k] = Integer.parseInt(t[i + 1].substring(k * 2, k * 2 + 2), 16); ROWS.put(t[i].charAt(0), r); }
    }
    private Font() {}
    interface Dot { void run(int x, int y, int length); }

    /** Calls back for every horizontal run of dots. Unknown signs are drawn as a question mark. */
    static void draw(String s, Dot out) {
        for (int i = 0; i < s.length(); i++) {
            char c = Character.toUpperCase(s.charAt(i)); if (c == ' ') continue;
            int[] rows = ROWS.getOrDefault(c, ROWS.get('?'));
            for (int y = 0; y < 7; y++) for (int x = 0; x < 5; x++) {
                int n = 0; while (x + n < 5 && (rows[y] >> 4 - x - n & 1) != 0) n++;
                if (n > 0) { out.run(i * Ui.ADVANCE + x, y, n); x += n; }
            }
        }
    }
}
