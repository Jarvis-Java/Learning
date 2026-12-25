package com.neighbourlink.orders;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class CompensationWorkerTokenClientTest {
 @Test void missingSecretDisablesWorker(){assertFalse(new CompensationWorkerTokenClient("https://idp/token","worker","").configured());}
 @Test void completeCredentialsEnableWorker(){assertTrue(new CompensationWorkerTokenClient("https://idp/token","worker","secret").configured());}
}