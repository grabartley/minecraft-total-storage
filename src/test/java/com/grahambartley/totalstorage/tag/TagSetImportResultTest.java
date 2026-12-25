package com.grahambartley.totalstorage.tag;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TagSetImportResultTest {
  @Test
  void negativeCountsAreNeverReportedBack() {
    final TagSetImportResult result =
        new TagSetImportResult(
            NetworkTagSet.defaults(), -1, TagSkips.of(TagSkipReason.MALFORMED, -2));

    assertEquals(0, result.imported());
    assertEquals(0, result.skipped());
  }

  @Test
  void anImportWithNoSkipTallyStillAnswersForOne() {
    assertEquals(0, new TagSetImportResult(NetworkTagSet.defaults(), 1, null).skipped());
  }

  @Test
  void theSkippedCountIsTheSumOfEveryReason() {
    final TagSetImportResult result =
        new TagSetImportResult(
            NetworkTagSet.defaults(),
            1,
            TagSkips.of(TagSkipReason.MALFORMED, 2).and(TagSkipReason.TOO_LONG));

    assertEquals(3, result.skipped());
  }
}
