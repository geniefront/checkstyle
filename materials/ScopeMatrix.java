import java.util.concurrent.TimeUnit;

class ScopeMatrix {
    @org.junit.jupiter.params.ParameterizedTest
    void annotated() throws Exception {
        Thread.sleep(20L);
        TimeUnit.MILLISECONDS.sleep(50);
        java.util.concurrent.TimeUnit.SECONDS.sleep(1);
    }

    void ordinary() throws Exception {
        Thread.sleep(9000L);
    }

    @org.junit.jupiter.api.RepeatedTest(3)
    void fromLambda() {
        Runnable wait = () -> {
            try {
                Thread.sleep(30);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        };
    }
}
