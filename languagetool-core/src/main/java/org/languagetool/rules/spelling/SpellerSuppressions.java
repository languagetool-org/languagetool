package org.languagetool.rules.spelling;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import org.apache.commons.lang3.ArrayUtils;
import org.jetbrains.annotations.Nullable;
import org.languagetool.AnalyzedSentence;
import org.languagetool.AnalyzedTokenReadings;
import org.languagetool.tokenizers.Tokenizer;

import java.util.*;

/**
 * Words and phrases that a {@link SpellingCheckRule} should ignore.
 * These objects shouldn't be mutated after instantiation.
 */
public class SpellerSuppressions {
  private final Set<String> wordsToBeIgnored = new ObjectOpenHashSet<>();
  private final String[][] multitokenExclusions;
  private final Map<String, Object> multitokenExclusionIndex = new Object2ObjectOpenHashMap<>();

  protected SpellerSuppressions(SpellerSuppressions sup1, SpellerSuppressions sup2) {
    wordsToBeIgnored.addAll(sup1.wordsToBeIgnored);
    wordsToBeIgnored.addAll(sup2.wordsToBeIgnored);
    multitokenExclusions = ArrayUtils.addAll(sup1.multitokenExclusions, sup2.multitokenExclusions);
    indexMultitokenExclusions();
  }

  protected SpellerSuppressions(List<String> ignoredWords, String[][] multitokenExclusions) {
    wordsToBeIgnored.addAll(ignoredWords);
    this.multitokenExclusions = multitokenExclusions;
    indexMultitokenExclusions();
  }

  protected SpellerSuppressions(List<String> lines, @Nullable Tokenizer wordTokenizer) {
    if (wordTokenizer == null) {
      wordsToBeIgnored.addAll(lines);
      multitokenExclusions = new String[0][];
      return;
    }

    List<String[]> exclusions = new ArrayList<>();
    for (String line : lines) {
      String[] tokens = wordTokenizer.tokenize(line).stream()
        .filter(token -> !token.trim().isEmpty())
        .toArray(String[]::new);
      if (tokens.length > 1) {
        exclusions.add(tokens);
      } else {
        wordsToBeIgnored.add(line);
      }
    }
    multitokenExclusions = exclusions.toArray(String[][]::new);
    indexMultitokenExclusions();
  }

  private void indexMultitokenExclusions() {
    Map<String, String> interner = new HashMap<>();

    for (int i = 0; i < multitokenExclusions.length; i++) {
      String[] exclusion = multitokenExclusions[i];
      String longestToken = exclusion[0];

      for (int j = 0; j < exclusion.length; j++) {
        exclusion[j] = interner.computeIfAbsent(exclusion[j], k -> k);
        if (exclusion[j].length() > longestToken.length()) {
          longestToken = exclusion[j];
        }
      }
      Object indices = multitokenExclusionIndex.get(longestToken);
      if (indices == null) {
        multitokenExclusionIndex.put(longestToken, i);
      } else if (indices instanceof Integer index) {
        List<Integer> indexList = new ArrayList<>(2);
        indexList.add(index);
        indexList.add(i);
        multitokenExclusionIndex.put(longestToken, indexList);
      } else {
        @SuppressWarnings("unchecked")
        List<Integer> indexList = (List<Integer>) indices;
        indexList.add(i);
      }
    }
  }

  AnalyzedSentence getSentenceWithImmunization(AnalyzedSentence sentence) {
    if (multitokenExclusionIndex.isEmpty()) return sentence;

    List<MultitokenMatch> matches = getMultitokenMatches(sentence.getTokensWithoutWhitespace());
    return matches.isEmpty() ? sentence : immunize(sentence, matches);
  }

  private static AnalyzedSentence immunize(AnalyzedSentence sentence, List<MultitokenMatch> matches) {
    AnalyzedSentence copy = sentence.copy(sentence);
    // copy() reuses the source sentence's non-whitespace tokens, so rebuild that view from the copied full-token array.
    AnalyzedSentence suppressedSentence = new AnalyzedSentence(copy.getTokens(), copy.getTokens(), sentence, true);
    AnalyzedTokenReadings[] tokens = suppressedSentence.getTokensWithoutWhitespace();
    for (MultitokenMatch match : matches) {
      for (int i = Math.max(match.start(), 1); i < match.start() + match.length(); i++) {
        tokens[i].immunize(-1);
        tokens[i].ignoreSpelling();
      }
    }
    return suppressedSentence;
  }

  private List<MultitokenMatch> getMultitokenMatches(AnalyzedTokenReadings[] tokens) {
    List<MultitokenMatch> matches = null;
    for (int tokenIndex = 0; tokenIndex < tokens.length; tokenIndex++) {
      Object ruleIndices = multitokenExclusionIndex.get(tokens[tokenIndex].getToken());
      if (ruleIndices instanceof Integer ruleIndex) {
        MultitokenMatch match = getMultitokenMatch(tokens, tokenIndex, ruleIndex);
        if (match != null) {
          if (matches == null) matches = new ArrayList<>();
          matches.add(match);
        }
      } else if (ruleIndices instanceof List<?>) {
        @SuppressWarnings("unchecked")
        List<Integer> indices = (List<Integer>) ruleIndices;
        for (int ruleIndex : indices) {
          MultitokenMatch match = getMultitokenMatch(tokens, tokenIndex, ruleIndex);
          if (match != null) {
            if (matches == null) matches = new ArrayList<>();
            matches.add(match);
          }
        }
      }
    }
    return matches == null ? List.of() : matches;
  }

  @Nullable
  private MultitokenMatch getMultitokenMatch(AnalyzedTokenReadings[] tokens, int tokenIndex, int ruleIndex) {
    String[] rule = multitokenExclusions[ruleIndex];
    int ruleTokenIndex = ArrayUtils.indexOf(rule, tokens[tokenIndex].getToken());
    assert ruleTokenIndex >= 0;
    int ruleStart = tokenIndex - ruleTokenIndex;
    if (ruleStart < 0 || ruleStart + rule.length > tokens.length) {
      return null;
    }
    for (int i = 0; i < rule.length; i++) {
      if (!rule[i].equals(tokens[ruleStart + i].getToken())) {
        return null;
      }
    }
    return new MultitokenMatch(ruleStart, rule.length);
  }

  private record MultitokenMatch(int start, int length) {}

  protected SpellerSuppressions join(SpellerSuppressions another) {
    if (getClass() == SpellerSuppressions.class && another.getClass() != getClass()) return another.join(this);
    return new SpellerSuppressions(this, another);
  }

  protected boolean isEmpty() {
    return wordsToBeIgnored.isEmpty() && multitokenExclusions.length == 0;
  }

  public boolean hasIgnoredWord(String word) {
    return wordsToBeIgnored.contains(word);
  }

  String[] sortedIgnoredWords(Comparator<String> comparator) {
    return wordsToBeIgnored.stream().sorted(comparator).toArray(String[]::new);
  }
}
