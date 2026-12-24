package jaffa.core.history;

import jaffa.core.Biome;
import java.util.*;
import java.util.regex.Pattern;

/**
 * A way of building, one for each land, and how the names of its nations sound. Names are never a real place, people or language that we know of
 * (see research/design/WORLD_HISTORY.md). The ordinal is saved: only ever append.
 */
public enum Way {
    FIELD(     Biome.PLAINS,        "Bre Mo We Ta Lo Hu", "l r m n d", "den ley wick mer dow"),
    WOOD(      Biome.FOREST,        "El O Fa Ny Si Ve", "r l th n s", "wen ash orn ith ael"),
    FEN(       Biome.SWAMP,         "Mu Glo Ub Do Plu Sho", "g b m d l", "mok ulm og ush umb"),
    DUNE(      Biome.DESERT,        "Za Que Es Ke Tu Vo", "r z h m k", "eth ush esk une ark"),
    FROST(     Biome.SNOWY,         "Sk Hro Ga Ji Ul Sta", "v r k l d", "gar inn holt ekk ur"),
    GIANTWOOD( Biome.REDWOOD,       "Do Ha Bo Gru Te Ro", "r m rr nd l", "dun ock usk und ost"),
    VINE(      Biome.JUNGLE,        "Xo To Ca Yo Pa Ne", "l c t p n", "ubo eri oxa imu alu"),
    GLIMMER(   Biome.MAGIC_FOREST,  "Ae Lu I Se My Vi", "l v ss n r", "iel ume ai ora ys");

    /** One syllable twice (Ubub), a stammering start (Mum), a heap of consonants (ndd, rrd), three equal letters. */
    private static final Pattern CLUMSY = Pattern.compile("(..)\\1|^([^aeiouy])[aeiouy]\\2|[^aeiouy]dd|rrd|(.)\\3\\3");
    /** Parts that make a name silly or rude. */
    private static final List<String> SILLY = List.of("toxa sith fath shog bush bom ham nepal romun bum pub dum dog anal stalin tard lol mom mug welley senor gog".split(" "));
    /** Real places, peoples and first names, names known from books and films, and words that mean something. */
    private static final Set<String> STRUCK = Set.of((
        "Aeliel Aelora Aerai Aeriel Aerora Aerys Boldun Bolock Bolund Bordun Borund Bredley Brerley Bremden Bremley Brenden Brenley Caleri Calimu Calubo Caneri Capalu " +
        "Caperi Catalu Cateri Dolush Domost Dorund Elanorn Elanwen Elarwen Elathorn Elerith Elilorn Elinorn Elisael Elorwen Fanorn Fanwen Farash Gadur Galinn " +
        "Gargar Garinn Garur Gavgar Gavur Grumost Haldun Handost Hardun Harund Hrodgar Hrokur Hudley Huldow Hulley Humley Hummer Hunden Hunley Hunwick Hurden " +
        "Hurdow Hurley Ilai Ilora Ilys Inai Inora Inys Irai Iriel Irora Irys Issai Ivai Ivora Ivys Jilinn Kehark Kemark Kerark Keresk Kereth Kerune Kezune " +
        "Lodden Lomden Lomley Lommer Londen Londow Lonley Lonwick Lorden Lordow Lunai Lunora Lurai Lurora Lussai Lussora Luvai Luviel Modley Molden Molley " +
        "Monden Monley Morden Mordow Morley Mormer Mulog Mylai Mylys Mynai Myriel Myrys Netalu Neteri Olorn Olwen Orwen Paceri Paleri Palimu Panimu Panoxa " +
        "Panubo Pateri Plugulm Quemark Rolund Romdun Romost Selai Selora Selys Senai Serai Serora Sevai Sevys Sholog Silorn Sinorn Sirith Skadinn Skalholt " +
        "Skarholt Skarinn Skidekk Skodinn Skolinn Skovgar Stadekk Stadholt Stadur Stakur Stargar Starinn Stavinn Tadden Tadley Talden Talley Tamden Tamley " +
        "Tammer Tanden Tanley Tanmer Tarley Terost Terund Toloxa Tolubo Tonalu Toneri Topalu Toperi Topoxa Tuhark Tumark Turark Turune Tuzune Uludgar Velash " +
        "Verith Vilai Vilora Vinai Vinora Vinys Virai Viriel Virora Virume Virys Vokune Wedden Weddow Wedley Welden Welmer Wenden Werden Werley Wermer Xolubo " +
        "Yolubo Yopalu Zamark Zaresk").split(" "));

    public final Biome land;
    private final String[] first, middle, last;
    Way(Biome land, String first, String middle, String last) { this.land = land; this.first = first.split(" "); this.middle = middle.split(" "); this.last = last.split(" "); }

    /** Null where nobody settles: the ocean. */
    static Way of(Biome land) { for (Way w : values()) if (w.land == land) return w; return null; }
    static boolean allowed(String name) { String n = name.toLowerCase(Locale.ROOT); return !STRUCK.contains(name) && !CLUMSY.matcher(n).find() && SILLY.stream().noneMatch(n::contains); }
    private static String join(String a, char vowel, String b, String c) { return ("aeiouy".indexOf(Character.toLowerCase(a.charAt(a.length() - 1))) >= 0 ? a : a + vowel) + b + c; }
    /** Draws again until the name is allowed. */
    String name(Random r) {
        while (true) { String n = join(first[r.nextInt(first.length)], "aeiou".charAt(r.nextInt(5)), middle[r.nextInt(middle.length)], last[r.nextInt(last.length)]); if (allowed(n)) return n; }
    }
    /** Every name there can be. */
    Set<String> names() {
        Set<String> out = new TreeSet<>();
        for (String a : first) for (char v : "aeiou".toCharArray()) for (String b : middle) for (String c : last) { String n = join(a, v, b, c); if (allowed(n)) out.add(n); }
        return out;
    }
}
