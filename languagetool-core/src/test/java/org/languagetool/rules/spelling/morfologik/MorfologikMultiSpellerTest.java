/* LanguageTool, a natural language style checker
 * Copyright (C) 2015 Daniel Naber (http://www.danielnaber.de)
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
package org.languagetool.rules.spelling.morfologik;

import org.junit.Test;
import org.languagetool.UserConfig;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.Arrays;
import java.util.List;

import static java.util.Collections.*;
import static org.hamcrest.core.Is.is;
import static org.junit.Assert.*;

public class MorfologikMultiSpellerTest {

  @Test
  public void testIsMisspelled() throws IOException {
    MorfologikMultiSpeller speller = getSpeller();
    // from test.dict:
    assertFalse(speller.isMisspelled("wordone"));
    assertFalse(speller.isMisspelled("wordtwo"));
    // from test2.txt:
    assertFalse(speller.isMisspelled("Abc"));
    assertFalse(speller.isMisspelled("wordthree"));
    assertFalse(speller.isMisspelled("wordfour"));
    assertFalse(speller.isMisspelled("üblich"));
    assertFalse(speller.isMisspelled("schön"));
    assertFalse(speller.isMisspelled("Fön"));
    assertFalse(speller.isMisspelled("Fün"));
    assertFalse(speller.isMisspelled("Fän"));
    // from both test.dict and test2.txt:
    assertFalse(speller.isMisspelled("Häuser"));
    // not in any of the files:
    assertTrue(speller.isMisspelled("notthere"));
    assertTrue(speller.isMisspelled("Fun"));
    assertTrue(speller.isMisspelled("Füns"));
    assertTrue(speller.isMisspelled("AFün"));
  }

  @Test
  public void testGetSuggestions() throws IOException {
    MorfologikMultiSpeller speller = getSpeller();
    assertThat(speller.getSuggestions("wordone").toString(), is("[]"));  // a non-misspelled word
    assertThat(speller.getSuggestions("wordones").toString(), is("[wordone]"));
    assertThat(speller.getSuggestions("Abd").toString(), is("[Abc]"));
    assertThat(speller.getSuggestions("Fxn").toString(), is("[Fän, Fön, Fün]"));
    assertThat(speller.getSuggestions("Häusers").toString(), is("[Häuser]"));
  }

  @Test(expected = RuntimeException.class)
  public void testInvalidFileName() throws IOException {
    new MorfologikMultiSpeller("/xx/spelling/test.dict.README", singletonList("/xx/spelling/test2.txt"), null, 1);
  }

  @Test(expected = RuntimeException.class)
  public void testInvalidFile() throws IOException {
    new MorfologikMultiSpeller("/xx/spelling/no-such-file", singletonList("/xx/spelling/test2.txt"), null, 1);
  }

  @Test
  public void testFinalDictionaryCacheAvoidsReadingPlainTextAgain() throws IOException {
    List<String> sourcePaths = Arrays.asList("/virtual/first.txt", "/virtual/second.txt");
    MorfologikMultiSpeller firstSpeller = new MorfologikMultiSpeller(
      "/xx/spelling/test.dict",
      new BufferedReader(new StringReader("firstcustomword\nsecondcustomword\n")),
      sourcePaths, null, null, null, 1, null);
    assertFalse(firstSpeller.isMisspelled("firstcustomword"));
    assertFalse(firstSpeller.isMisspelled("secondcustomword"));

    BufferedReader unreadableReader = new BufferedReader(new StringReader("")) {
      @Override
      public String readLine() {
        throw new AssertionError("plain text should not be read when the final dictionary is cached");
      }
    };
    MorfologikMultiSpeller secondSpeller = new MorfologikMultiSpeller(
      "/xx/spelling/test.dict", unreadableReader, sourcePaths,
      null, null, null, 2, null);

    assertFalse(secondSpeller.isMisspelled("firstcustomword"));
    assertFalse(secondSpeller.isMisspelled("secondcustomword"));
  }

  @Test
  public void testUserDictionaryCacheRemainsIsolatedByUser() throws IOException {
    MorfologikMultiSpeller.clearUserDictCache();
    try {
      MorfologikMultiSpeller firstSpeller = getUserSpeller(1L, "firstpersonalword");
      MorfologikMultiSpeller secondSpeller = getUserSpeller(2L, "secondpersonalword");

      assertFalse(firstSpeller.isMisspelled("firstpersonalword"));
      assertTrue(firstSpeller.isMisspelled("secondpersonalword"));
      assertFalse(secondSpeller.isMisspelled("secondpersonalword"));
      assertTrue(secondSpeller.isMisspelled("firstpersonalword"));
    } finally {
      MorfologikMultiSpeller.clearUserDictCache();
    }
  }

  private MorfologikMultiSpeller getUserSpeller(long userId, String word) throws IOException {
    UserConfig userConfig = new UserConfig(singletonList(word), emptyMap(), 0,
      userId, "default", 100L, null);
    return new MorfologikMultiSpeller("/xx/spelling/test.dict", null, emptyList(),
      null, null, userConfig, 1, null);
  }

  private MorfologikMultiSpeller getSpeller() throws IOException {
    return new MorfologikMultiSpeller("/xx/spelling/test.dict", singletonList("/xx/spelling/test2.txt"), null, 1);
  }

}
