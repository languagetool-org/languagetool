package org.languagetool.tools;

import com.google.common.collect.Interner;
import com.google.common.collect.Interners;

/**
 * A global weak string interner.
 * @deprecated Even though the interned strinxgs are weakly referenced, the interner infrastructure itself is not.
 * So use transient interner maps during loading instead.
 * Let them be GCed after loading to avoid keeping the interner infrastructure in the memory forever.
 * <p/>
 * Example: {@code Map<String, String> interned = new HashMap<>(); ... interned.computeIfAbsent(s, Function.identity()) }
 */
@Deprecated
public final class StringInterner {
  private static final Interner<String> interner = Interners.newWeakInterner();

  private StringInterner() {
  }

  public static String intern(String string) {
    return interner.intern(string);
  }
}
