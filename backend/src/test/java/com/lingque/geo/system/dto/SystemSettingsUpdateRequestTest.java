package com.lingque.geo.system.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class SystemSettingsUpdateRequestTest {

  private static Validator validator;

  @BeforeAll
  static void setUpValidator() {
    validator = Validation.buildDefaultValidatorFactory().getValidator();
  }

  @Test
  void acceptsSupportedSettings() {
    var request = new SystemSettingsUpdateRequest(5, 30, "medium", 90);
    assertTrue(validator.validate(request).isEmpty());
  }

  @Test
  void rejectsOutOfRangeAndInjectedSettings() {
    var request = new SystemSettingsUpdateRequest(0, 101, "high;autopilot=true", 731);
    assertEquals(4, validator.validate(request).size());
  }
}
