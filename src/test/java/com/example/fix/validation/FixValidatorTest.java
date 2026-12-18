package com.example.fix.validation;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.fix.message.FixMessage;
import org.junit.jupiter.api.Test;

class FixValidatorTest {
  private FixMessage message(String type) {
    FixMessage m = new FixMessage();
    m.setField(8, "FIX.4.4");
    m.setField(35, type);
    m.setField(49, "A");
    m.setField(56, "B");
    m.setField(34, "1");
    m.setField(52, "20261218-00:00:00");
    return m;
  }

  @Test
  void validatesOrderAndRejectsInvalidTradeInputs() {
    FixMessage m = message("D");
    m.setField(11, "ORDER1");
    m.setField(55, "IBM");
    m.setField(54, "1");
    m.setField(38, "5");
    m.setField(40, "2");
    m.setField(44, "1.2");
    assertThat(FixValidator.validate(m).isValid()).isTrue();
    m.setField(54, "3");
    m.setField(38, "-1");
    m.removeField(44);
    assertThat(FixValidator.validate(m).getErrors())
        .anyMatch(x -> x.contains("Side"))
        .anyMatch(x -> x.contains("OrderQty"))
        .anyMatch(x -> x.contains("Price"));
  }

  @Test
  void validatesLogonHeartbeatAndExecutionReport() {
    FixMessage login = message("A");
    login.setField(108, "30");
    assertThat(FixValidator.validate(login).isValid()).isTrue();
    login.setField(108, "-1");
    assertThat(FixValidator.validate(login).isValid()).isFalse();
    FixMessage report = message("8");
    assertThat(FixValidator.validate(report).getErrors()).anyMatch(x -> x.contains("OrderID"));
    for (int tag : new int[] {37, 17, 150, 39, 55, 54}) report.setField(tag, "1");
    assertThat(FixValidator.validate(report).isValid()).isTrue();
  }
}
