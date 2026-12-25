package com.amit.aiassistant.controller;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HealthControllerTest {
    @Test void healthReportsUp(){var response=new HealthController().health(); assertEquals("UP",response.get("status"));}
}
