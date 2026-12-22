/* LanguageTool, a natural language style checker
 * Copyright (C) 2007 Daniel Naber (http://www.danielnaber.de)
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this library; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA  02110-1301
 * USA
 */

package org.languagetool.tagging.disambiguation;

import com.carrotsearch.hppc.BitMixer;
import com.carrotsearch.hppc.ObjectIntHashMap;
import com.carrotsearch.hppc.ObjectObjectHashMap;

import java.util.Locale;

/** Allocation-free case-normalized HPPC maps. Callers must tolerate or resolve normalized-hash collisions. */
class NormalizedStringMaps {

  static final class ToInt extends ObjectIntHashMap<String> {

    @Override
    protected int hashKey(String key) {
      return BitMixer.mix(normalizedHashCode(key), keyMixer);
    }

    @Override
    protected boolean equals(Object first, Object second) {
      return hasSameNormalizedHash(first, second);
    }
  }

  static final class ToObject<V> extends ObjectObjectHashMap<String, V> {

    @Override
    protected int hashKey(String key) {
      return BitMixer.mix(normalizedHashCode(key), keyMixer);
    }

    @Override
    protected boolean equals(Object first, Object second) {
      return hasSameNormalizedHash(first, second);
    }

    String keyAt(int index) {
      return (String) keys[index];
    }
  }

  static int caseFold(int codePoint) {
    return Character.toLowerCase(Character.toUpperCase(codePoint));
  }

  static boolean isSharpS(int codePoint) {
    return codePoint == 'ß' || codePoint == 'ẞ';
  }

  static boolean supportsNormalization(String value) {
    String withoutSharpS = value.replace('ß', 's');
    return withoutSharpS.toUpperCase(Locale.ROOT).length() == withoutSharpS.length();
  }

  private static int normalizedHashCode(String value) {
    int hash = 0;
    for (int offset = 0; offset < value.length(); ) {
      int codePoint = value.codePointAt(offset);
      offset += Character.charCount(codePoint);
      if (isSharpS(codePoint)) {
        // we need the same hash for Straße and STRASSE
        hash = 31 * hash + 's';
        hash = 31 * hash + 's';
      } else {
        hash = 31 * hash + caseFold(codePoint);
      }
    }
    return hash;
  }

  private static boolean hasSameNormalizedHash(Object first, Object second) {
    return first == second || normalizedHashCode((String) first) == normalizedHashCode((String) second);
  }
}
