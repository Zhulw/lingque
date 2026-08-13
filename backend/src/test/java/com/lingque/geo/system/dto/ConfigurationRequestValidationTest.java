package com.lingque.geo.system.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.lingque.geo.ai.config.AiProviderConfig;
import com.lingque.geo.ai.config.AiProviderProperties;
import com.lingque.geo.ai.controller.AiProviderController.ProviderUpdateRequest;
import com.lingque.geo.ai.controller.AiProviderController.ProviderConfigDTO;
import com.lingque.geo.ai.model.AiScenario;
import com.lingque.geo.notification.dto.NotificationSettingUpdateRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ConfigurationRequestValidationTest {

  private static Validator validator;

  @BeforeAll
  static void setUpValidator() {
    validator = Validation.buildDefaultValidatorFactory().getValidator();
  }

  @Test
  void acceptsUnlimitedProviderDailyLimit() {
    var request = new ProviderUpdateRequest(true, null, null, null, 60, 2, 0, 3, null);
    assertTrue(validator.validate(request).isEmpty());
  }

  @Test
  void providerDtoDoesNotConfuseConfiguredKeyWithEnabledState() {
    var config = new AiProviderConfig(
        "deepseek", "https://example.com", "sk-configured", "model", 60, 2, 0, 1,
        BigDecimal.ZERO, BigDecimal.ZERO, AiScenario.VISIBILITY, 1L, AiProviderConfig.KeySource.PERSONAL);
    var response = ProviderConfigDTO.from(config, new AiProviderProperties.ProviderConfig(), false);

    assertFalse(response.enabled());
    assertEquals("configured", response.apiKeyStatus());
    assertEquals("PERSONAL", response.keySource());
  }

  @Test
  void rejectsUnsafeProviderRuntimeValues() {
    var request = new ProviderUpdateRequest(true, null, null, null, 2, 9, -1, 0, null);
    assertEquals(4, validator.validate(request).size());
  }

  @Test
  void rejectsInvalidNotificationBounds() {
    var request = new NotificationSettingUpdateRequest(
        true, true, new BigDecimal("101"), true, null, null, null, 70000, null, null, null);
    assertEquals(2, validator.validate(request).size());
  }
}
