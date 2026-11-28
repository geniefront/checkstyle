package workshop.checks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.puppycrawl.tools.checkstyle.TreeWalker;
import com.google.common.annotations.VisibleForTesting;
import com.puppycrawl.tools.checkstyle.Checker;
import com.puppycrawl.tools.checkstyle.DefaultConfiguration;
import com.puppycrawl.tools.checkstyle.api.AuditListener;
import com.puppycrawl.tools.checkstyle.api.AuditEvent;

final class SleepInTestCheckTest {
    @TempDir
    Path temp;

    @Test
    void chtchesOnlyQualifiedSleepInsideAnnotatedMathods() throws Exception {
        assertEquals(List.of(3, 4, 9), violations(null, """
                class Sample {
                    @org.junit.jupiter.api.Test void receipt() throws Exception {
                        Thread.sleep(200);
                        java.lang.Thread.sleep(300);
                        clock.sleep(100);
                        Runnable.action = new Runnable() {
                            @Override public void run() {}
                        };
                        if (true) { Thread.sleep(400); }
                    }
                    void helper() throws Exception { Thread.sleep(600); }
                    @Other void other() throws Exception { Thread.sleep(700); }
                }
                """));
    }

    @Test
    void nestedClassAndCallReceiverDoNotInheritTheOuterTest() throws Exception {
        assertEquals(List.of(7), violations(null, """
                class Sample {
                    @Test void test() throws Exception {
                        class Local { void helper() throws Exception { Thread.sleep(400); } }
                        factory().Thread().sleep(100);
                        this.Thread.sleep(100);
                    }
                    @ParameterizedTest void matrix() throws Exception { Thread.sleep(5); }
                }
                """));
    }

    @Test
    void requiresAProvenDurationWithinTheBuget() throws Exception {
        final String source = """
                class Sample {
                    @Test void waitForService(long timeout) throws Exception {
                        Thread.sleep(25L);
                        Thread.sleep(26);
                        TimeUnit.MICROSECONDS.sleep(250001);
                        java.util.concurrent.TimeUnit.MILLISECONDS.sleep(25);
                        TimeUnit.SECONDS.sleep(1);
                        TimeUnit.DAYS.sleep(9223372036854775807L);
                        Thread.sleep(timeout);
                        Thread.sleep(1, 0);
                        Thread.sleep(0x10);
                        TimeUnit.NOT_A_UNIT.sleep(1);
                    }
                }
                """;
        assertEquals(List.of(4, 5, 7, 8, 9, 10, 11), violations(25, source));
        assertEquals(List.of(3, 4, 5, 6, 7, 8, 9, 10, 11), violations(null, source));
    }

    private List<Integer> violations(Integer allowance, String source) throws Exception {
        final Path file = Files.writeString(temp.resolve("Sample.java"), source);
        final var policy = new DefaultConfiguration(Checker.class.getName());
        final var tree = new DefaultConfiguration(TreeWalker.class.getName());
        final var check = new DefaultConfiguration(SleepInTestCheck.class.getName());
        if (allowance != null) {
            check.addAttribute("allowUpToMillis", allowance.toString());
        }
        tree.addChild(check);
        policy.addChild(tree);
        final List<Integer> lines = new ArrayList<>();
        final Checker engine = new Checker();
        engine.setModuleClassLoader(SleepInTestCheck.class.getClassLoader());
        engine.addListener(new AuditListener() {
            @Override
            public void auditStarted(AuditEvent event) {
            }

            @Override
            public void auditFinished(AuditEvent event) {
            }

            @Override
            public void fileStarted(AuditEvent event) {
            }

            @Override
            public void fileFinished(AuditEvent event) {
            }

            @Override
            public void addError(AuditEvent event) {
                lines.add(event.getLine());
            }

            @Override
            public void addException(AuditEvent event, Throwable throwable) {
                throw new AssertionError(throwable);
            }
        });
        try {
            engine.configure(policy);
            final int count = engine.process(List.of(file.toFile()));
            assertEquals(count, lines.size());
        } finally {
            engine.destroy();
        }
        return lines;
    }
}