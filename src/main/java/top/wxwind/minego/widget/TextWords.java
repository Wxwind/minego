package top.wxwind.minego.widget;

/** Word stops shared by label measurement and editor navigation. */
final class TextWords {
    private TextWords() {}

    static boolean word(int cp) {
        return cp=='_' || Character.isLetterOrDigit(cp);
    }

    static boolean standalone(int cp) {
        if (cp<0x2e80) return false;
        if (cp==0x30fc || cp==0xff70) return true;
        return word(cp) && switch (Character.UnicodeScript.of(cp)) {
            case HAN, HIRAGANA, KATAKANA -> true;
            default -> false;
        };
    }

    static boolean boundary(int a,int b) {
        return word(a)!=word(b) || standalone(a) || standalone(b);
    }
}
