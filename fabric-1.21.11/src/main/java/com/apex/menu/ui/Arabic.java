package com.apex.menu.ui;

/**
 * Arabic, ready for a font that does not shape it.
 *
 * <p>Minecraft's font draws every Arabic letter in its isolated form, so a word comes out
 * as separate letters with gaps - which an Arabic reader sees as a broken screen, not as
 * Arabic. This turns logical Arabic into the presentation forms in U+FE70..U+FEFF
 * (joining each letter to its neighbours), then reorders the line for a right-to-left
 * read and mirrors the brackets, because neither the font nor the game does either.
 *
 * <p>The table is written out rather than pulled from a library: it is a few dozen rows,
 * it never changes, and a launcher should not carry a text-shaping engine for one screen.
 */
public final class Arabic {
   private Arabic() {
   }

   /** base letter, then isolated, final, initial, medial - the four forms of a joining letter. */
   private static final char[][] FORMS = new char[][] {
      { '\u0621', '\u0621', '\u0621', '\u0621', '\u0621' }, // hamza
      { '\u0622', '\uFE81', '\uFE82', '\uFE81', '\uFE82' }, // alef madda
      { '\u0623', '\uFE83', '\uFE84', '\uFE83', '\uFE84' }, // alef hamza above
      { '\u0624', '\uFE85', '\uFE86', '\uFE85', '\uFE86' }, // waw hamza
      { '\u0625', '\uFE87', '\uFE88', '\uFE87', '\uFE88' }, // alef hamza below
      { '\u0626', '\uFE89', '\uFE8A', '\uFE8B', '\uFE8C' }, // yeh hamza
      { '\u0627', '\uFE8D', '\uFE8E', '\uFE8D', '\uFE8E' }, // alef
      { '\u0628', '\uFE8F', '\uFE90', '\uFE91', '\uFE92' }, // beh
      { '\u0629', '\uFE93', '\uFE94', '\uFE93', '\uFE94' }, // teh marbuta
      { '\u062A', '\uFE95', '\uFE96', '\uFE97', '\uFE98' }, // teh
      { '\u062B', '\uFE99', '\uFE9A', '\uFE9B', '\uFE9C' }, // theh
      { '\u062C', '\uFE9D', '\uFE9E', '\uFE9F', '\uFEA0' }, // jeem
      { '\u062D', '\uFEA1', '\uFEA2', '\uFEA3', '\uFEA4' }, // hah
      { '\u062E', '\uFEA5', '\uFEA6', '\uFEA7', '\uFEA8' }, // khah
      { '\u062F', '\uFEA9', '\uFEAA', '\uFEA9', '\uFEAA' }, // dal
      { '\u0630', '\uFEAB', '\uFEAC', '\uFEAB', '\uFEAC' }, // thal
      { '\u0631', '\uFEAD', '\uFEAE', '\uFEAD', '\uFEAE' }, // reh
      { '\u0632', '\uFEAF', '\uFEB0', '\uFEAF', '\uFEB0' }, // zain
      { '\u0633', '\uFEB1', '\uFEB2', '\uFEB3', '\uFEB4' }, // seen
      { '\u0634', '\uFEB5', '\uFEB6', '\uFEB7', '\uFEB8' }, // sheen
      { '\u0635', '\uFEB9', '\uFEBA', '\uFEBB', '\uFEBC' }, // sad
      { '\u0636', '\uFEBD', '\uFEBE', '\uFEBF', '\uFEC0' }, // dad
      { '\u0637', '\uFEC1', '\uFEC2', '\uFEC3', '\uFEC4' }, // tah
      { '\u0638', '\uFEC5', '\uFEC6', '\uFEC7', '\uFEC8' }, // zah
      { '\u0639', '\uFEC9', '\uFECA', '\uFECB', '\uFECC' }, // ain
      { '\u063A', '\uFECD', '\uFECE', '\uFECF', '\uFED0' }, // ghain
      { '\u0641', '\uFED1', '\uFED2', '\uFED3', '\uFED4' }, // feh
      { '\u0642', '\uFED5', '\uFED6', '\uFED7', '\uFED8' }, // qaf
      { '\u0643', '\uFED9', '\uFEDA', '\uFEDB', '\uFEDC' }, // kaf
      { '\u0644', '\uFEDD', '\uFEDE', '\uFEDF', '\uFEE0' }, // lam
      { '\u0645', '\uFEE1', '\uFEE2', '\uFEE3', '\uFEE4' }, // meem
      { '\u0646', '\uFEE5', '\uFEE6', '\uFEE7', '\uFEE8' }, // noon
      { '\u0647', '\uFEE9', '\uFEEA', '\uFEEB', '\uFEEC' }, // heh
      { '\u0648', '\uFEED', '\uFEEE', '\uFEED', '\uFEEE' }, // waw
      { '\u0649', '\uFEEF', '\uFEF0', '\uFEEF', '\uFEF0' }, // alef maksura
      { '\u064A', '\uFEF1', '\uFEF2', '\uFEF3', '\uFEF4' }, // yeh
      { '\u0640', '\u0640', '\u0640', '\u0640', '\u0640' }, // tatweel
   };

   private static int index(char c) {
      for (int i = 0; i < FORMS.length; i++) {
         if (FORMS[i][0] == c) {
            return i;
         }
      }
      return -1;
   }

   /** the base letter for a form, so a shaped string can be shaped again safely */
   private static char base(char c) {
      int i = index(c);
      return i < 0 ? c : FORMS[i][0];
   }

   /** a letter that connects to the letter after it (dual joining), or only to the one before */
   private static boolean dualJoining(char c) {
      char b = base(c);
      switch (b) {
         case '\u0622': case '\u0623': case '\u0625': case '\u0627':
         case '\u062F': case '\u0630': case '\u0631': case '\u0632':
         case '\u0648': case '\u0624':
            return false;
         default:
            return index(b) >= 0;
      }
   }

   private static boolean arabicLetter(char c) {
      return index(c) >= 0;
   }

   private static boolean arabicChar(char c) {
      return (c >= '\u0600' && c <= '\u06FF') || (c >= '\uFE70' && c <= '\uFEFF');
   }

   private static boolean isLatinOrDigit(char c) {
      return (c >= '0' && c <= '9') || (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z')
            || c == '.' || c == ',' || c == '+' || c == '-' || c == '%' || c == '/';
   }

   /** Shapes one word, in logical order: every letter takes the form its neighbours allow. */
   public static String shapeWord(String logical) {
      char[] in = logical.toCharArray();
      StringBuilder out = new StringBuilder(in.length);
      for (int i = 0; i < in.length; i++) {
         char c = in[i];
         int idx = index(c);
         if (idx < 0) {
            out.append(c);
            continue;
         }
         char b = FORMS[idx][0];
         char prev = i > 0 ? in[i - 1] : 0;
         char next = i + 1 < in.length ? in[i + 1] : 0;
         boolean joinsPrev = arabicLetter(prev) && dualJoining(prev);
         boolean joinsNext = arabicLetter(next) && dualJoining(b);
         // lam + alef is one glyph in Arabic, and it is the commonest pair in these strings
         if (b == '\u0644' && next == '\u0627') {
            out.append(joinsPrev ? '\uFEFC' : '\uFEFB');
            i++;
            continue;
         }
         if (b == '\u0644' && next == '\u0623') {
            out.append(joinsPrev ? '\uFEF8' : '\uFEF7');
            i++;
            continue;
         }
         if (b == '\u0644' && next == '\u0625') {
            out.append(joinsPrev ? '\uFEFA' : '\uFEF9');
            i++;
            continue;
         }
         int form;
         if (joinsPrev && joinsNext) {
            form = 3;      // medial
         } else if (joinsPrev) {
            form = 1;      // final
         } else if (joinsNext) {
            form = 2;      // initial
         } else {
            form = 0;      // isolated
         }
         out.append(FORMS[idx][form + 1]);
      }
      return out.toString();
   }

   /**
    * Shapes and reorders one line for a right-to-left read: the runs are laid out from
    * right to left, each Arabic run reversed after shaping, and Latin and digits kept in
    * their own order inside their own run. Brackets are mirrored.
    */
   public static String line(String logical) {
      if (logical == null || logical.isEmpty()) {
         return logical;
      }
      boolean anyArabic = false;
      for (int i = 0; i < logical.length(); i++) {
         if (arabicChar(logical.charAt(i))) {
            anyArabic = true;
            break;
         }
      }
      if (!anyArabic) {
         return logical;
      }
      // shape each Arabic run in logical order first: the neighbours decide the forms
      StringBuilder shaped = new StringBuilder(logical.length() + 8);
      int i = 0;
      while (i < logical.length()) {
         boolean arab = arabicChar(logical.charAt(i));
         int j = i;
         while (j < logical.length() && arabicChar(logical.charAt(j)) == arab) {
            j++;
         }
         String run = logical.substring(i, j);
         shaped.append(arab ? shapeWord(run) : run);
         i = j;
      }
      // The game reorders a right-to-left line itself when the language is Arabic, so the
      // shaped text goes to it in logical order: reversing here as well cancels its pass
      // out and the sentence comes back to front. Shape only.
      if (true) {
         return shaped.toString();
      }
      // then lay the whole line out left to right in visual order: reverse it, and
      // un-reverse the Latin and digit runs so a word and a number still read forward
      String s = shaped.toString();
      StringBuilder rev = new StringBuilder(s.length());
      for (int k = s.length() - 1; k >= 0; k--) {
         char c = s.charAt(k);
         switch (c) {
            case '(': c = ')'; break;
            case ')': c = '('; break;
            case '[': c = ']'; break;
            case ']': c = '['; break;
            case '{': c = '}'; break;
            case '}': c = '{'; break;
            case '<': c = '>'; break;
            case '>': c = '<'; break;
            default: break;
         }
         rev.append(c);
      }
      String flipped = rev.toString();
      StringBuilder out = new StringBuilder(flipped.length());
      int k = 0;
      while (k < flipped.length()) {
         char c = flipped.charAt(k);
         if (!(!arabicChar(c) && isLatinOrDigit(c))) {
            out.append(c);
            k++;
            continue;
         }
         int m = k;
         while (m < flipped.length() && !arabicChar(flipped.charAt(m)) && isLatinOrDigit(flipped.charAt(m))) {
            m++;
         }
         out.append(new StringBuilder(flipped.substring(k, m)).reverse());
         k = m;
      }
      return out.toString();
   }
}
