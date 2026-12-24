package jaffa.client;

import java.util.*;

/** Our own dot letters, five wide: a row for every two figures, five bits each, two rows below the line where a letter needs them. Each is as wide as it looks, figures are all alike so that columns stand still. */
final class Font {
    private static final String SHAPES = """
        A 0E11111F111111 B 1E11111E11111E C 0E11101010110E D 1E11111111111E E 1F10101E10101F F 1F10101E101010 G 0E11101711110E H 1111111F111111 I 0E04040404040E
        J 0702020202120C K 11121418141211 L 1010101010101F M 111B1515111111 N 11191513111111 O 0E11111111110E P 1E11111E101010 Q 0E11111115120D R 1E11111E141211
        S 0F10100E01011E T 1F040404040404 U 1111111111110E V 11111111110A04 W 11111115151B11 X 11110A040A1111 Y 11110A04040404 Z 1F01020408101F
        0 0E11131519110E 1 040C040404040E 2 0E11010608101F 3 0E11010601110E 4 02060A121F0202 5 1F101E0101110E 6 0608101E11110E 7 1F010204080808 8 0E11110E11110E 9 0E11110F01020C
        . 0000000000040C , 00000000040408 : 000C0C000C0C00 - 0000001F000000 + 0004041F040400 / 01010204081010 ? 0E110102040004 ! 04040404040004 % 18190204081303
        ( 02040808080402 ) 08040202020408 < 02040810080402 > 08040201020408 ' 04040800000000 _ 0000000000001F # 0A0A1F0A1F0A0A = 00001F001F0000 * 0004150E150400
        a 00000E010F110F b 10101E1111111E c 00000E1110110E d 01010F1111110F e 00000E111F100E f 06081C08080808 g 00000F1111110F010E h 10101E11111111 i 10001010101010
        j 040004040404040418 k 10101214181412 l 10101010101008 m 00001A15151515 n 00001E11111111 o 00000E1111110E p 00001E1111111E1010 q 00000F1111110F0101 r 00001618101010
        s 00000F100E011E t 08081C08080806 u 0000111111110F v 00001111110A04 w 0000111515150A x 0000110A040A11 y 0000111111110F010E z 00001F0204081F
        " 0A0A0000000000 [ 0E08080808080E ] 0E02020202020E & 0C120C150E120D ; 00000400040408
        """;
    /** Signs that no keyboard has: better, worse, leads to, have it, lack it, without end, and the pentagon of this game. */
    static final char UP = '\u25B2', DOWN = '\u25BC', TO = '\u2192', YES = '\u2713', NO = '\u2717', ENDLESS = '\u221E', PENTAGON = '\u2B1F';
    private static final String SIGNS = UP + " 0004040E0E1F1F " + DOWN + " 1F1F0E0E040400 " + TO + " 0004021F020400 " + YES + " 01010212140800 " + NO + " 00110A040A1100 " + ENDLESS + " 00000A15150A00 " + PENTAGON + " 040E1F1F1F0E00";
    /** Three by five dots, for counts on things. */
    private static final int[] SMALL = {0b111101101101111, 0b010110010010111, 0b111001111100111, 0b111001111001111, 0b101101111001001, 0b111100111001111, 0b111100111101111, 0b111001010010010, 0b111101111101111, 0b111101111001111, 0b101101110101101};
    private static final Map<Character, int[]> ROWS = new HashMap<>();
    static {
        String[] t = (SHAPES.trim() + " " + SIGNS).split("\\s+");
        for (int i = 0; i < t.length; i += 2) { int[] r = new int[9]; for (int k = 0; k * 2 < t[i + 1].length(); k++) r[k] = Integer.parseInt(t[i + 1].substring(k * 2, k * 2 + 2), 16); ROWS.put(t[i].charAt(0), r); }
    }
    private Font() {}
    /** Every sign there is, for whoever makes pictures of them. */
    static Set<Character> signs() { return ROWS.keySet(); }
    /** Whether this dot of a sign is set; unknown signs look like a question mark. Column 0 is the first that has a dot. */
    static boolean dot(char c, int x, int y) { return c != ' ' && x + left(c) < 5 && (rows(c)[y] >> 4 - x - left(c) & 1) != 0; }
    private static int[] rows(char c) { return ROWS.getOrDefault(c, ROWS.get('?')); }
    private static boolean fixed(char c) { return c >= '0' && c <= '9'; }
    private static int all(char c) { int m = 0; for (int r : rows(c)) m |= r; return m; }
    private static int left(char c) { return fixed(c) ? 0 : Integer.numberOfLeadingZeros(all(c)) - 27; }
    static int width(char c) { return c == ' ' ? 3 : fixed(c) ? 5 : 5 - left(c) - Integer.numberOfTrailingZeros(all(c)); }
    /** Without the gap after the last sign. */
    static int width(String s) { int w = 0; for (int i = 0; i < s.length(); i++) w += width(s.charAt(i)) + 1; return Math.max(0, w - 1); }
    /** As much of it as fits. */
    static String cut(String s, float w) { while (!s.isEmpty() && width(s) > w) s = s.substring(0, s.length() - 1); return s; }

    /** Counts as they stand on a slot: whole up to 9999, then in thousands. */
    static String count(int n) { return n > 9_999_999 ? "9999K" : n > 9999 ? n / 1000 + "K" : "" + n; }
    static boolean smallDot(char c, int x, int y) { return x < 3 && y < 5 && (SMALL[c == 'K' ? 10 : c - '0'] >> 14 - y * 3 - x & 1) != 0; }
}
