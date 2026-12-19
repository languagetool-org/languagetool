package org.languagetool.rules.de;

import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import org.languagetool.Language;
import org.languagetool.rules.spelling.SpellerSuppressions;

import java.util.List;
import java.util.Set;

class GermanSpellerSuppressions extends SpellerSuppressions {
  final Set<String> wordsToBeIgnoredInCompounds = new ObjectOpenHashSet<>();

  GermanSpellerSuppressions(List<String> lines, Language language, Set<String> wordsToBeIgnoredInCompounds) {
    super(lines, language.getWordTokenizer(), language);
    this.wordsToBeIgnoredInCompounds.addAll(wordsToBeIgnoredInCompounds);
  }

  protected GermanSpellerSuppressions(SpellerSuppressions sup1, SpellerSuppressions sup2) {
    super(sup1, sup2);
    if (sup1 instanceof GermanSpellerSuppressions g) {
      this.wordsToBeIgnoredInCompounds.addAll(g.wordsToBeIgnoredInCompounds);
    }
    if (sup2 instanceof GermanSpellerSuppressions g) {
      this.wordsToBeIgnoredInCompounds.addAll(g.wordsToBeIgnoredInCompounds);
    }
  }

  protected boolean isEmpty() {
    return super.isEmpty() && wordsToBeIgnoredInCompounds.isEmpty();
  }

  @Override
  protected SpellerSuppressions join(SpellerSuppressions another) {
    return new GermanSpellerSuppressions(this, another);
  }
}
