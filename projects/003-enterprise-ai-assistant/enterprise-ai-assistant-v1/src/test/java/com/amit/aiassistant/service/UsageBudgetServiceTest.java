package com.amit.aiassistant.service;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class UsageBudgetServiceTest {
    @Test
    void estimatesTokensFromCharacterCount() {
        UsageBudgetService service = new UsageBudgetService(mock(JdbcTemplate.class), 1000);
        assertThat(service.estimateTokens("12345678")).isEqualTo(2);
        assertThat(service.estimateTokens("")).isZero();
    }

    @Test
    void rejectsInvalidBudgetConfiguration() {
        assertThat(org.assertj.core.api.Assertions.catchThrowable(
                () -> new UsageBudgetService(mock(JdbcTemplate.class), 0)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
