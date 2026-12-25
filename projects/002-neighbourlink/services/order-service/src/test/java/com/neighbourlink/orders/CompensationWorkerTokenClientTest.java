package com.neighbourlink.orders;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CompensationWorkerTokenClientTest {
    @Test
    void workerRemainsDisabledWhenCredentialsAreMissing() {
        var client = new CompensationWorkerTokenClient("", "", "");
        assertFalse(client.configured());
        assertThrows(IllegalStateException.class, client::accessToken);
    }
}
