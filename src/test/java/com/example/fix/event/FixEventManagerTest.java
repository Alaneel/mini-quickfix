package com.example.fix.event;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.fix.message.FixMessage;
import com.example.fix.session.FixSession;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class FixEventManagerTest {
  @Test
  void deliversEventsAndRemovalStopsDelivery() {
    FixEventManager manager = new FixEventManager();
    List<String> calls = new ArrayList<>();
    FixEventListener listener =
        new FixEventListener() {
          public void onSessionCreated(FixSession s) {
            calls.add("created");
          }

          public void onLogon(FixSession s, FixMessage m) {
            calls.add("logon");
          }

          public void onLogout(FixSession s, FixMessage m) {
            calls.add("logout");
          }

          public void onBeforeSend(FixSession s, FixMessage m) {
            calls.add("before");
          }

          public void onAfterSend(FixSession s, FixMessage m) {
            calls.add("after");
          }

          public void onMessageReceived(FixSession s, FixMessage m) {
            calls.add("received");
          }

          public void onError(FixSession s, Exception e) {
            calls.add("error");
          }
        };
    FixSession s = new FixSession("A", "B", 30);
    FixMessage m = new FixMessage();
    manager.addListener(listener);
    manager.fireSessionCreated(s);
    manager.fireLogon(s, m);
    manager.fireLogout(s, m);
    manager.fireBeforeSend(s, m);
    manager.fireAfterSend(s, m);
    manager.fireMessageReceived(s, m);
    manager.fireError(s, new IllegalStateException());
    assertThat(calls)
        .containsExactly("created", "logon", "logout", "before", "after", "received", "error");
    manager.removeListener(listener);
    manager.fireLogon(s, m);
    assertThat(calls).hasSize(7);
  }

  @Test
  void statisticsTrackMessagesAndReset() throws Exception {
    java.io.PrintStream original = System.out;
    java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream();
    try {
      System.setOut(new java.io.PrintStream(output));
      FixSession session = new FixSession("A", "B", 30);
      FixMessage message = new FixMessage();
      message.setField(35, "0");
      StatisticsListener stats = new StatisticsListener();
      stats.onSessionCreated(session);
      stats.onAfterSend(session, message);
      stats.onMessageReceived(session, message);
      stats.onError(session, new Exception());
      stats.printStatistics();
      assertThat(output.toString())
          .contains("Messages sent: 1", "Messages received: 1", "Errors: 1");
      output.reset();
      stats.reset();
      stats.printStatistics();
      assertThat(output.toString())
          .contains("Messages sent: 0", "Messages received: 0", "Errors: 0");
      LoggingListener logger = new LoggingListener();
      logger.onSessionCreated(session);
      logger.onLogon(session, message);
      logger.onLogout(session, message);
      logger.onBeforeSend(session, message);
      logger.onMessageReceived(session, message);
      logger.onHeartbeatTimeout(session);
      logger.onSequenceNumberMismatch(session, 2, 3);
      logger.onError(session, new Exception("bad"));
      logger.onConnected("localhost", 123);
      logger.onDisconnected("localhost", 123);
      assertThat(output.toString())
          .contains(
              "Session created",
              "Heartbeat timeout",
              "Sequence number mismatch",
              "Connected to localhost:123");
    } finally {
      System.setOut(original);
    }
  }

  @Test
  void businessListenerReportsOrdersAndExecutions() {
    java.io.PrintStream original = System.out;
    java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream();
    try {
      System.setOut(new java.io.PrintStream(output));
      BusinessLogicListener listener = new BusinessLogicListener();
      FixSession session = new FixSession("A", "B", 30);
      FixMessage order = new FixMessage();
      order.setField(35, "D");
      order.setField(11, "order1");
      order.setField(55, "IBM");
      order.setField(54, "1");
      order.setField(38, "2");
      listener.onMessageReceived(session, order);
      FixMessage execution = new FixMessage();
      execution.setField(35, "8");
      execution.setField(37, "order1");
      execution.setField(150, "0");
      execution.setField(39, "0");
      listener.onMessageReceived(session, execution);
      FixMessage cancel = new FixMessage();
      cancel.setField(35, "F");
      cancel.setField(11, "order1");
      listener.onMessageReceived(session, cancel);
      assertThat(output.toString())
          .contains(
              "New Order: order1",
              "BUY 2 IBM",
              "Execution Report: Order order1",
              "Cancel Request for order: order1");
    } finally {
      System.setOut(original);
    }
  }
}
