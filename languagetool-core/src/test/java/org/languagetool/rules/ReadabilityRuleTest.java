/* LanguageTool, a natural language style checker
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
package org.languagetool.rules;

import org.junit.Test;
import org.languagetool.JLanguageTool;
import org.languagetool.Language;
import org.languagetool.TestTools;

import java.io.IOException;

import static org.junit.Assert.assertEquals;

public class ReadabilityRuleTest {

  private static final String URL = "https://example.org/documentation/implementation/issues/11944";
  private final Language lang = TestTools.getDemoLanguage();
  private final JLanguageTool lt = new JLanguageTool(lang);
  private final ReadabilityRule rule = new ReadabilityRule(TestTools.getEnglishMessages(), lang, null, false);

  @Test
  public void testUrlDoesNotAffectReadability() throws IOException {
    String text = "Assertion functions are unsound. Use proper type refinement instead.";
    assertEquals(0, rule.match(lt.analyzeText(text)).length);
    int syllables = rule.getAllSyllables();

    assertEquals(0, rule.match(lt.analyzeText(text + " " + URL)).length);
    assertEquals(9, rule.getAllWords());
    assertEquals(syllables, rule.getAllSyllables());
    assertEquals(2, rule.getAllSentences());
  }

  @Test
  public void testInlineUrlKeepsTheSurroundingSentence() throws IOException {
    rule.match(lt.analyzeText("Visit the site for details."));
    int syllables = rule.getAllSyllables();
    rule.match(lt.analyzeText("Visit the site " + URL + " for details."));
    assertEquals(1, rule.getAllSentences());
    assertEquals(5, rule.getAllWords());
    assertEquals(syllables, rule.getAllSyllables());
  }

  @Test
  public void testUrlAlone() throws IOException {
    assertEquals(0, rule.match(lt.analyzeText(URL)).length);
    assertEquals(0, rule.getAllSentences());
    assertEquals(0, rule.getAllWords());
    assertEquals(0, rule.getAllSyllables());
  }

  @Test
  public void testDifficultTextAfterUrl() throws IOException {
    String text = "Disproportionately complicated explanations unnecessarily complicate communication " +
      "between interdisciplinary research institutions.";
    String prefix = URL + "\n\n";
    RuleMatch[] matches = rule.match(lt.analyzeText(prefix + text));
    assertEquals(1, matches.length);
    assertEquals(prefix.length(), matches[0].getFromPos());
    assertEquals(10, rule.getAllWords());
    assertEquals(1, rule.getAllSentences());
  }

  @Test
  public void testShortSentencesAfterUrls() throws IOException {
    String links = "https://example.org/a https://example.org/b https://example.org/c. ";
    String sentence = "Disproportionately.";
    String text = links + (sentence + " ").repeat(10).trim();
    RuleMatch[] matches = rule.match(lt.analyzeText(text));
    assertEquals(1, matches.length);
    assertEquals(links.length(), matches[0].getFromPos());
    assertEquals(links.length() + sentence.length(), matches[0].getToPos());
  }
}
