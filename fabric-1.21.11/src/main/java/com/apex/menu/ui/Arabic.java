package com.apex.menu.ui;

/**
 * Arabic, ready for a font that does not shape it.
 *
 * <p>Minecraft's own font draws every Arabic letter in its isolated form, so a word comes
 * out as separate letters with gaps - which an Arabic reader sees as a broken screen, not
 * as Arabic. This turns logical Arabic into the presentation forms in U+FE70..U+FEFF
 * (joining each letter to its neighbours), then reorders the line for a right-to-left
 * read and mirrors the brackets, because the font will not do either.
 *
 * <p>The table is written out rather than pulled from a library: it is a few dozen rows,
 * it never changes, and a launcher should not carry a text-shaping engine for one screen.
 */
public final class Arabic {
   private Arabic() {
   }

   /** isolated, final, initial, medial - the four forms every joining letter has. */
   private static final char[][] FORMS = new char[][] {
      { '\u0621', '\u0621', '\u0621', '\u0621' }, // hamza, joins nothing
      { '\u0622', '\uFE81', '\uFE81', '\uFE82' }, // alef madda
      { '\u0623', '\uFE83', '\uFE83', '\uFE84' }, // alef hamza above
      { '\u0624', '\uFE85', '\uFE85', '\uFE86' }, // waw hamza
      { '\u0625', '\uFE87', '\uFE87', '\uFE88' }, // alef hamza below
      { '\u0626', '\uFE89', '\uFE8B', '\uFE8C' }, // yeh hamza
      { '\u0627', '\uFE8D', '\uFE8D', '\uFE8E' }, // alef
      { '\u0628', '\uFE8F', '\uFE91', '\uFE92' }, // beh
      { '\u0629', '\uFE93', '\uFE93', '\uFE94' }, // teh marbuta
      { '\u062A', '\uFE95', '\uFE97', '\uFE98' }, // teh
      { '\u062B', '\uFE99', '\uFE9B', '\uFE9C' }, // theh
      { '\u062C', '\uFE9D', '\uFE9F', '\uFEA0' }, // jeem
      { '\u062D', '\uFEA1', '\uFEA3', '\uFEA4' }, // hah
      { '\u062E', '\uFEA5', '\uFEA7', '\uFEA8' }, // khah
      { '\u062F', '\uFEA9', '\uFEA9', '\uFEAA' }, // dal
      { '\u0630', '\uFEAB', '\uFEAB', '\uFEAC' }, // thal
      { '\u0631', '\uFEAD', '\uFEAD', '\uFEAE' }, // reh
      { '\u0632', '\uFEAF', '\uFEAF', '\uFEB0' }, // zain
      { '\u0633', '\uFEB1', '\uFEB3', '\uFEB4' }, // seen
      { '\u0634', '\uFEB5', '\uFEB7', '\uFEB8' }, // sheen
      { '\u0635', '\uFEB9', '\uFEBB', '\uFEBC' }, // sad
      { '\u0636', '\uFEBD', '\uFEBF', '\uFEC0' }, // dad
      { '\u0637', '\uFEC1', '\uFEC3', '\uFEC4' }, // tah
      { '\u0638', '\uFEC5', '\uFEC7', '\uFEC8' }, // zah
      { '\u0639', '\uFEC9', '\uFECB', '\uFECC' }, // ain
      { '\u063A', '\uFECD', '\uFECF', '\uFED0' }, // ghain
      { '\u0641', '\uFED1', '\uFED3', '\uFED4' }, // feh
      { '\u0642', '\uFED5', '\uFED7', '\uFED8' }, // qaf
      { '\u0643', '\uFED9', '\uFEDB', '\uFEDC' }, // kaf
      { '\u0644', '\uFEDD', '\uFEDF', '\uFEE0' }, // lam
      { '\u0645', '\uFEE1', '\uFEE3', '\uFEE4' }, // meem
      { '\u0646', '\uFEE5', '\uFEE7', '\uFEE8' }, // noon
      { '\u0647', '\uFEE9', '\uFEEB', '\uFEEC' }, // heh
      { '\u0648', '\uFEED', '\uFEED', '\uFEEE' }, // waw
      { '\u0649', '\uFEEF', '\uFEEF', '\uFEF0' }, // alef maksura
      { '\u064A', '\uFEF1', '\uFEF3', '\uFEF4' }, // yeh
      { '\u0640', '\u0640', '\u0640', '\u0640' }  // tatweel
   };

   private static int index(char c) {
      for (int i = 0; i < FORMS.length; i++) {
         if (FORMS[i][0] == c) {
            return i;
         }
      }
      return -1;
   }

   /** a letter that connects to the letter after it (dual joining), or only to the one before */
   private static boolean dualJoining(char c) {
      int i = index(c);
      if (i < 0) {
         return false;
      }
      // these connect only on the right: alef family, dal, thal, reh, zain, waw
      switch (c) {
         case '\u0622': case '\u0623': case '\u0625': case '\u0627':
         case '\u062F': case '\u0630': case '\u0631': case '\u0632':
         case '\u0648': case '\u0624':
            return false;
         default:
            return true;
      }
   }

   private static boolean arabicLetter(char c) {
      return index(c) >= 0;
   }

   private static boolean arabicChar(char c) {
      return (c >= '\u0600' && c <= '\u06FF') || (c >= '\uFE70' && c <= '\uFEFF');
   }

   /** Shapes one word: every letter takes the form its neighbours allow. */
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
         char prev = i > 0 ? in[i - 1] : 0;
         char next = i + 1 < in.length ? in[i + 1] : 0;
         boolean joinsPrev = arabicLetter(prev) && dualJoining(prev);
         boolean joinsNext = arabicLetter(next) && dualJoining(c);
         // lam + alef is one glyph in Arabic, and it is the commonest pair in these strings
         if (c == '\u0644' && next == '\u0627') {
            out.append(joinsPrev ? '\uFEFC' : '\uFEFB'); // lam-alef: final form joins right
            i++;
            continue;
         }
         if (c == '\u0644' && next == '\u0623') {
            out.append(joinsPrev ? '\uFEF8' : '\uFEF7');
            i++;
            continue;
         }
         if (c == '\u0644' && next == '\u0625') {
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
         out.append(FORMS[idx][form]);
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
      // split into runs of Arabic / not-Arabic, shaping each Arabic run
      StringBuilder shaped = new StringBuilder(logical.length() + 8);
      int i = 0;
      while (i < logical.length()) {
         boolean arab = arabicChar(logical.charAt(i));
         int j = i;
         while (j < logical.length() && arabicChar(logical.charAt(j)) == arab) {
            j++;
         }
         String run = logical.substring(i, j);
         if (arab) {
            shaped.append(shapeWord(run));
         } else {
            shaped.append(run);
         }
         i = j;
      }
      // visual order: reverse the whole line, then un-reverse each non-Arabic run so
      // numbers and Latin words stay readable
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
         boolean latin = !arabicChar(c) && c != ' ' && isLatinOrDigit(c);
         if (!latin) {
            out.append(c);
            k++;
            continue;
         }
         int m = k;
         while (m < flipped.length() && !arabicChar(flipped.charAt(m)) && flipped.charAt(m) != ' ' && isLatinOrDigit(flipped.charAt(m))) {
            m++;
         }
         out.append(new StringBuilder(flipped.substring(k, m)).reverse());
         k = m;
      }
      return out.toString();
   }

   private static boolean isLatinOrDigit(char c) {
      return (c >= '0' && c <= '9') || (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z')
         || c == '.' || c == ',' || c == ':' || c == '%' || c == '-' || c == '/';
   }
}
