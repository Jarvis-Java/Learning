package com.amit.aiassistant.evaluation;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
class RagEvaluationServiceTest {
    private final RagEvaluationService service = new RagEvaluationService();
    @Test void computesPerfectOverlap() {
        var result = service.evaluate("Spring AI uses vector search", "Spring AI uses vector search");
        assertThat(result.f1()).isEqualTo(1.0);
    }
    @Test void computesPartialOverlap() {
        var result = service.evaluate("Spring AI vector search", "Spring AI keyword search");
        assertThat(result.f1()).isBetween(0.0, 1.0);
        assertThat(result.tokenPrecision()).isPositive();
        assertThat(result.tokenRecall()).isPositive();
    }
    @Test void handlesEmptyValues() {
        assertThat(service.evaluate("", "").f1()).isEqualTo(1.0);
    }
}
