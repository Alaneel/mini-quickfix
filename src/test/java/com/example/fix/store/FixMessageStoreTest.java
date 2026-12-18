package com.example.fix.store;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.fix.message.FixMessage;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FixMessageStoreTest {
  @TempDir Path dir;

  @Test
  void persistsSequencesAndReplaysOutgoingButNotIncoming() throws Exception {
    FixMessage outgoing = new FixMessage();
    outgoing.setField(35, "0");
    FixMessage incoming = new FixMessage();
    incoming.setField(35, "A");
    FixMessageStore store = new FixMessageStore(dir.toString(), "SESSION");
    assertThat(store.loadSequenceNumbers().getOutgoing()).isEqualTo(1);
    store.storeOutgoingMessage(2, outgoing);
    store.storeIncomingMessage(3, incoming);
    store.saveSequenceNumbers(4, 5);
    store.close();
    FixMessageStore restored = new FixMessageStore(dir.toString(), "SESSION");
    restored.loadHistoricalMessages();
    assertThat(restored.getMessages(1, 4)).containsExactly(outgoing.toFixString());
    assertThat(restored.getMessage(3)).isNull();
    assertThat(restored.loadSequenceNumbers().getOutgoing()).isEqualTo(4);
    assertThat(restored.loadSequenceNumbers().getIncoming()).isEqualTo(5);
    restored.reset();
    assertThat(restored.getMessages(1, 4)).isEmpty();
    assertThat(restored.loadSequenceNumbers().getOutgoing()).isEqualTo(1);
    restored.close();
  }
}
