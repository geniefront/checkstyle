package workshop.checks;

import java.util.Set;
import java.util.concurrent.TimeUnit;

import com.puppycrawl.tools.checkstyle.api.AbstractCheck;
import com.puppycrawl.tools.checkstyle.api.TokenTypes;
import com.puppycrawl.tools.checkstyle.StatelessCheck;
import com.puppycrawl.tools.checkstyle.api.DetailAST;
import com.puppycrawl.tools.checkstyle.api.FullIdent;

@StatelessCheck
public final class SleepInTestCheck extends AbstractCheck {

    private static final String MESSAGE = "sleep.in.test";
    private static final Set<String> TEST_ANNOTATIONS = Set.of(
            "Test",
            "org.junit.Test",
            "org.junit.jupiter.api.Test",
            "RepeatedTest",
            "org.junit.jupiter.api.RepeatedTest",
            "ParameterizedTest",
            "org.junit.jupiter.api.ParameterizedTest");
    private int allowUpToMillis;

    /**
     * Sets an opt-in exception for constant durations up to the given milliseconds.
     */
    public void setAllowUpToMillis(int value) {
        if (value < 0) {
            throw new IllegalArgumentException("value must be non-negative");
        }
        allowUpToMillis = value;
    }

    @Override
    public int[] getDefaultTokens() {
        return getRequiredTokens();
    }

    @Override
    public int[] getAcceptableTokens() {
        return getRequiredTokens();
    }

    @Override
    public int[] getRequiredTokens() {
        return new int[] { TokenTypes.METHOD_CALL };
    }

    @Override
    public void visitToken(DetailAST call) {
        final DetailAST expression = call.getFirstChild();
        if (expression.getType() != TokenTypes.DOT
                || expression.getLastChild().getType() != TokenTypes.IDENT
                || !expression.getLastChild().getText().equals("sleep")) {
            return;
        }
        final DetailAST reciever = expression.getFirstChild();
        if (!isIdentifierChain(reciever)) {
            return;
        }
        final String qualifier = FullIdent.createFullIdent(reciever).getText();
        final TimeUnit unit = sleepUnit(qualifier);
        if (unit != null && isInsideTest(call) && !allowed(call, unit)) {
            log(expression.getLastChild(), MESSAGE);
        }
    }

    private static TimeUnit sleepUnit(String qualifier) {
        if (qualifier.equals("Thread") || qualifier.equals("java.lang.Thread")) {
            return TimeUnit.MILLISECONDS;
        }
        final String prefix = qualifier.startsWith("java.util.concurrent.TimeUnit.")
                ? "java.util.concurrent.TimeUnit."
                : "TimeUnit.";
        if (qualifier.startsWith(prefix)) {
            final String name = qualifier.substring(prefix.length());
            for (TimeUnit unit : TimeUnit.values()) {
                if (unit.name().equals(name)) {
                    return unit;
                }
            }
        }
        return null;
    }

    private boolean allowed(DetailAST call, TimeUnit unit) {
        if (allowUpToMillis == 0) {
            return false;
        }
        final DetailAST args = call.findFirstToken(TokenTypes.ELIST);
        if (args.getChildCount() != 1) {
            return false;
        }
        final DetailAST arg = args.getFirstChild().getFirstChild();
        if (arg == null || (arg.getType() != TokenTypes.NUM_INT && arg.getType() != TokenTypes.NUM_LONG)) {
            return false;
        }
        final String decimal = arg.getText().replaceFirst("[lL]$", "");
        if (!decimal.matches("0|[1-9][0-9]*")) {
            return false;
        }
        try {
            final long value = Long.parseLong(decimal);
            return unit.toNanos(value) <= TimeUnit.MILLISECONDS.toNanos(allowUpToMillis);
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static boolean isIdentifierChain(DetailAST node) {
        return switch (node.getType()) {
            case TokenTypes.IDENT -> true;
            case TokenTypes.DOT -> isIdentifierChain(node.getLastChild())
                    && node.getLastChild().getType() == TokenTypes.IDENT;
            default -> false;
        };
    }

    private static boolean isInsideTest(DetailAST call) {
        for (DetailAST node = call.getParent(); node != null; node = node.getParent()) {
            if (node.getType() == TokenTypes.METHOD_DEF) {
                return isTestMethod(node);
            }
            if (node.getType() == TokenTypes.OBJBLOCK) {
                return false;
            }
        }
        return false;
    }

    private static boolean isTestMethod(DetailAST method) {
        final DetailAST modifiers = method.findFirstToken(TokenTypes.MODIFIERS);
        for (DetailAST annotation = modifiers.getFirstChild(); annotation != null; annotation = annotation
                .getNextSibling()) {
            if (annotation.getType() == TokenTypes.ANNOTATION) {
                final DetailAST name = annotation.getFirstChild().getNextSibling();
                if (TEST_ANNOTATIONS.contains(FullIdent.createFullIdent(name).getText())) {
                    return true;
                }
            }
        }
        return false;
    }
}