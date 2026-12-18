package com.example.fix.message;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.Test;

class FixRepeatingGroupTest {
  @Test
  void serializesAndReadsSingleEntry() {
    FixRepeatingGroup group =
        CommonRepeatingGroups.createMarketDataEntries().setField(269, "0").setField(270, "2.5");
    assertThat(group.getCount()).isEqualTo(1);
    assertThat(group.getFieldValue(0, 270)).isEqualTo("2.5");
    FixMessage m = new FixMessage();
    group.addToMessage(m);
    assertThat(m.getFieldValue(268)).isEqualTo("1");
    FixRepeatingGroup parsed = FixRepeatingGroup.parseFromMessage(m, 268, 269);
    assertThat(parsed.getCount()).isEqualTo(1);
    assertThat(parsed.getFieldValue(0, 270)).isEqualTo("2.5");
    assertThat(group.toString()).contains("270=2.5");
    assertThat(group.getEntries()).hasSize(1);
  }
}
