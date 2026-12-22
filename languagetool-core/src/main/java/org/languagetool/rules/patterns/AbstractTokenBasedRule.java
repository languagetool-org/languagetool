/* LanguageTool, a natural language style checker
 * Copyright (C) 2020 Daniel Naber (http://www.danielnaber.de)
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
package org.languagetool.rules.patterns;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import org.languagetool.AnalyzedSentence;
import org.languagetool.Language;
import org.languagetool.tools.StringInterner;

import java.util.*;

/**
 * A base class for {@link PatternToken}-based rules.
 * It's public for implementation reasons and should not be used outside LanguageTool.
 */
@ApiStatus.Internal
public abstract class AbstractTokenBasedRule extends AbstractPatternRule {
  // Tokens used for fast checking whether a rule can ever match.
  @Nullable
  final TokenHint[] tokenHints;

  // Token/lemma hints together with offset of a matching token from any match start
  @Nullable
  final TokenHint anchorHint;

  // POS tags that each pattern token requires (used as a fast discard check)
  @Nullable
  private final String[][] posHints;

  // Maximum number of tokens a match can span, or -1 if unbounded. Used to limit matching to a window.
  private final int maxSpanTokens;

  private final byte minTokenCount;

  protected AbstractTokenBasedRule(String id, String description, Language language, List<PatternToken> patternTokens, boolean getUnified) {
    super(id, description, language, patternTokens, getUnified);

    ArrayList<TokenHint> tokenHints = new ArrayList<>();
    TokenHint anchorHint = null;
    List<Set<String>> collectedPosHints = new ArrayList<>();

    boolean fixedOffset = true;
    int minTokenCount = patternTokens.isEmpty() || canMatchSentenceStart(patternTokens.get(0)) ? 0 : 1;
    int maxSpanTokens = 0;
    boolean maxSpanBounded = true;
    for (int i = 0; i < patternTokens.size(); i++) {
      PatternToken token = patternTokens.get(i);
      if (token.getMinOccurrence() > 0) {
        minTokenCount++;
      }

      Set<String> posHints = token.calcPosHints();
      if (posHints != null) {
        collectedPosHints.add(posHints);
      }

      if (maxSpanBounded) {
        int maxOccurrence = token.getMaxOccurrence();
        if (token.getSkipNext() != 0 || maxOccurrence < 0) {
          maxSpanBounded = false;
        } else {
          maxSpanTokens += Math.max(1, maxOccurrence);
        }
      }

      boolean inflected = false;
      Set<String> hints = token.calcFormHints();
      if (hints == null) {
        inflected = true;
        hints = token.calcLemmaHints();
      }
      if (hints != null) {
        TokenHint hint = new TokenHint(inflected, hints, i);
        tokenHints.add(hint);
        if (fixedOffset && anchorHint == null) {
          anchorHint = hint;
        }
      }

      if (fixedOffset && (token.getMinOccurrence() != 1 || token.getSkipNext() != 0 || token.getMaxOccurrence() != 1)) {
        fixedOffset = false;
      }
    }

    this.tokenHints = tokenHints.isEmpty() ? null : tokenHints.stream().sorted(TokenHint.comparator).toArray(TokenHint[]::new);
    this.anchorHint = anchorHint;
    this.posHints = collectedPosHints.isEmpty() ? null : collectedPosHints.stream().map(s -> s.toArray(String[]::new)).toArray(String[][]::new);
    this.maxSpanTokens = maxSpanBounded ? maxSpanTokens : -1;
    this.minTokenCount = (byte) Math.min(minTokenCount, Byte.MAX_VALUE);
  }

  private static boolean canMatchSentenceStart(PatternToken token) {
    return token.isSentenceStart() || token.getNegation() || !token.hasStringThatMustMatch();
  }

  /**
   * A fast check whether this rule can be ignored for the given sentence
   * because it can never match. Used for performance optimization.
   */
  @ApiStatus.Internal
  public boolean canBeIgnoredFor(AnalyzedSentence sentence) {
    if (sentence.getNonWhitespaceTokenCount() < minTokenCount) return true;
    if (tokenHints != null) {
      for (TokenHint th : tokenHints) {
        if (th.canBeIgnoredFor(sentence)) {
          return true;
        }
      }
    }
    if (posHints != null && !isInterpretPosTagsPreDisambiguation()) {
      Set<String> sentencePosTags = sentence.getPosTagSet();
      for (String[] posHint : posHints) {
        boolean found = false;
        for (String posTag : posHint) {
          if (sentencePosTags.contains(posTag)) {
            found = true;
            break;
          }
        }
        if (!found) {
          return true;
        }
      }
    }
    return false;
  }

  /**
   * @return the maximum number of tokens a match of this rule can span, or {@code -1} if unbounded.
   * Used internally for performance optimization.
   */
  @ApiStatus.Internal
  public int getMaxSpanTokens() {
    return maxSpanTokens;
  }

  private boolean isInterpretPosTagsPreDisambiguation() {
    return this instanceof PatternRule && ((PatternRule) this).isInterpretPosTagsPreDisambiguation();
  }

  /**
   * Represents possible values of a {@link PatternToken}'s lemma or text.
   */
  static class TokenHint {
    private static final Comparator<TokenHint> comparator = Comparator
      .comparing(TokenHint::size)
      .thenComparing(th -> -th.minValueLength);

    final boolean inflected;
    final int tokenIndex;
    final byte minValueLength;
    final String[] values;

    private TokenHint(boolean inflected, Set<String> possibleValues, int tokenIndex) {
      this.inflected = inflected;
      this.tokenIndex = tokenIndex;

      byte minValueLength = Byte.MAX_VALUE;
      String[] values = new String[possibleValues.size()];
      int valueCount = 0;
      for (String possibleValue : possibleValues) {
        String low = possibleValue.toLowerCase();
        //noinspection StringEquality: lowercase values are already interned
        if (low != possibleValue) {
          low = StringInterner.intern(low);
        }
        values[valueCount++] = low;
        if (low.length() < minValueLength) {
          minValueLength = (byte) low.length();
        }
      }

      this.minValueLength = minValueLength;
      this.values = sortedDistinct(values);
    }

    private static String[] sortedDistinct(String[] values) {
      Arrays.sort(values);
      int uniqueCount = 0;
      for (String value : values) {
        if (uniqueCount == 0 || !value.equals(values[uniqueCount - 1])) {
          values[uniqueCount++] = value;
        }
      }
      return uniqueCount == values.length ? values : Arrays.copyOf(values, uniqueCount);
    }

    private int size() {
      return values.length;
    }

    private boolean contains(String value) {
      return Arrays.binarySearch(values, value) >= 0;
    }

    /**
     * @return all indices inside sentence's non-blank tokens where this token could possibly match
     */
    List<Integer> getPossibleIndices(AnalyzedSentence sentence) {
      Set<String> sentenceValues = inflected ? sentence.getLemmaSet() : sentence.getTokenSet();
      boolean needMerge = false;
      List<Integer> result = null;
      // iterate over the smaller of the two sets: for tokens with thousands of possible values this
      // avoids scanning all of them for every sentence
      if (size() <= sentenceValues.size()) {
        for (String hint : values) {
          List<Integer> hintIndices = getHintIndices(sentence, hint);
          if (hintIndices != null) {
            if (result == null) {
              result = hintIndices;
            } else {
              if (!needMerge) {
                result = new ArrayList<>(result);
                needMerge = true;
              }
              result.addAll(hintIndices);
            }
          }
        }
      } else {
        for (String value : sentenceValues) {
          if (contains(value)) {
            List<Integer> hintIndices = getHintIndices(sentence, value);
            if (hintIndices != null) {
              if (result == null) {
                result = hintIndices;
              } else {
                if (!needMerge) {
                  result = new ArrayList<>(result);
                  needMerge = true;
                }
                result.addAll(hintIndices);
              }
            }
          }
        }
      }
      if (result == null) return Collections.emptyList();
      return needMerge ? new ArrayList<>(new TreeSet<>(result)) : result;
    }

    private boolean canBeIgnoredFor(AnalyzedSentence sentence) {
      Set<String> sentenceValues = inflected ? sentence.getLemmaSet() : sentence.getTokenSet();
      if (size() <= sentenceValues.size()) {
        for (String hint : values) {
          if (getHintIndices(sentence, hint) != null) {
            return false;
          }
        }
      } else {
        for (String value : sentenceValues) {
          if (contains(value)) {
            return false;
          }
        }
      }
      return true;
    }

    @Nullable
    private List<Integer> getHintIndices(AnalyzedSentence sentence, String hint) {
      return inflected ? sentence.getLemmaOffsets(hint) : sentence.getTokenOffsets(hint);
    }
  }

}
