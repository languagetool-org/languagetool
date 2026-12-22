package org.languagetool.rules.spelling;

import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import org.jetbrains.annotations.Nullable;
import org.languagetool.Language;
import org.languagetool.rules.patterns.PatternToken;
import org.languagetool.tagging.disambiguation.rules.DisambiguationPatternRule;
import org.languagetool.tokenizers.Tokenizer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Words and phrases that a {@link SpellingCheckRule} should ignore.
 * These objects shouldn't be mutated after instantiation.
 */
public class SpellerSuppressions {
  private final Set<String> wordsToBeIgnored = new ObjectOpenHashSet<>();
  final List<DisambiguationPatternRule> antiPatterns = new ArrayList<>();

  protected SpellerSuppressions(SpellerSuppressions sup1, SpellerSuppressions sup2) {
    wordsToBeIgnored.addAll(sup1.wordsToBeIgnored);
    wordsToBeIgnored.addAll(sup2.wordsToBeIgnored);
    antiPatterns.addAll(sup1.antiPatterns);
    antiPatterns.addAll(sup2.antiPatterns);
  }

  protected SpellerSuppressions(List<String> ignoredWords, List<DisambiguationPatternRule> antiPatterns) {
    wordsToBeIgnored.addAll(ignoredWords);
    this.antiPatterns.addAll(antiPatterns);
  }

  protected SpellerSuppressions(List<String> lines, @Nullable Tokenizer wordTokenizer, Language language) {
    if (wordTokenizer == null) {
      wordsToBeIgnored.addAll(lines);
      return;
    }

    for (String line : lines) {
      // if line consists of several words (separated by " "), a DisambiguationPatternRule
      // will be created where each words serves as a case-sensitive and non-inflected PatternToken
      // so that the entire multi-word entry is ignored by the spell checker
      List<String> tokens = wordTokenizer.tokenize(line);
      if (tokens.size() > 1) {
        List<PatternToken> patternTokens = new ArrayList<>(tokens.size());
        for (String token : tokens) {
          if (token.trim().isEmpty()) {
            continue;
          }
          patternTokens.add(new PatternToken(token, true, false, false));
        }
        antiPatterns.add(new DisambiguationPatternRule("INTERNAL_ANTIPATTERN", "(no description)", language,
          patternTokens, null, null, DisambiguationPatternRule.DisambiguatorAction.IGNORE_SPELLING));
      } else {
        wordsToBeIgnored.add(line);
      }
    }
  }

  protected SpellerSuppressions join(SpellerSuppressions another) {
    if (getClass() == SpellerSuppressions.class && another.getClass() != getClass()) return another.join(this);
    return new SpellerSuppressions(this, another);
  }

  protected boolean isEmpty() {
    return wordsToBeIgnored.isEmpty() && antiPatterns.isEmpty();
  }

  public boolean hasIgnoredWord(String word) {
    return wordsToBeIgnored.contains(word);
  }

  String[] sortedIgnoredWords(Comparator<String> comparator) {
    return wordsToBeIgnored.stream().sorted(comparator).toArray(String[]::new);
  }
}
