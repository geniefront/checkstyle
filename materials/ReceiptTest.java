import java.util.concurrent.TimeUnit;

class ReceiptTest {
    @org.junit.jupiter.api.Test
    void waitsForReceipt(long timeout) throws Exception {
        Thread.sleep(25L);
        java.lang.Thread.sleep(200L);
        TimeUnit.MILLISECONDS.sleep(20);
        TimeUnit.MICROSECONDS.sleep(25001);
        TimeUnit.SECONDS.sleep(1);
        Thread.sleep(timeout);
    }

    void productionBootstrap() throws Exception {
        Thread.sleep(300L);
    }
}
