package com.grahambartley.totalstorage.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class CountedNounTest {
  private static final String PREFIX = "count.total-storage.";

  private static TranslatableTextContent contentOf(Text text) {
    return (TranslatableTextContent) text.getContent();
  }

  @ParameterizedTest
  @EnumSource(CountedNoun.class)
  void oneOfAnythingIsNamedUnderItsOwnKeyAndCarriesNoNumber(CountedNoun noun) {
    TranslatableTextContent one = contentOf(noun.of(1L));

    assertEquals(PREFIX + noun.id() + ".one", one.getKey());
    assertEquals(0, one.getArgs().length);
  }

  @ParameterizedTest
  @EnumSource(CountedNoun.class)
  void aCountOfNoneReadsAsThePluralRatherThanTheSingular(CountedNoun noun) {
    assertEquals(PREFIX + noun.id(), contentOf(noun.of(0L)).getKey());
  }

  @ParameterizedTest
  @ValueSource(longs = {0L, 2L, 9L, 108L, 1_000_000L})
  void anyCountButOneCarriesItsNumberIntoThePluralKey(long count) {
    TranslatableTextContent many = contentOf(CountedNoun.ITEMS.of(count));

    assertEquals(PREFIX + "items", many.getKey());
    assertEquals(count, many.getArgs()[0]);
  }

  @Test
  void aFormattedAmountIsShownInsteadOfTheRawNumberWhenOneIsGiven() {
    TranslatableTextContent many = contentOf(CountedNoun.ITEMS.ofFormatted("12.3k", 12_300L));

    assertEquals(PREFIX + "items", many.getKey());
    assertEquals("12.3k", many.getArgs()[0]);
  }

  @Test
  void aFormattedAmountOfOneStillReadsAsTheSingular() {
    assertEquals(PREFIX + "items.one", contentOf(CountedNoun.ITEMS.ofFormatted("1", 1L)).getKey());
  }

  @Test
  void anAmountHasToBeGivenWhenOneIsAskedFor() {
    assertThrows(NullPointerException.class, () -> CountedNoun.ITEMS.ofFormatted(null, 4L));
  }
}
