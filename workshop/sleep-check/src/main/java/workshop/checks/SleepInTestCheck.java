package workshop.checks;

import java.util.Set;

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
        if (!isIdentifier(reciever)) {
            return;
        }
        final String qualifier = FullIdent.createFullIdent(reciever).getText();
        if ((qualifier.equals("Thread") || qualifier.equals("java.lang.Thread"))
                && isInsideTest(call)) {
            log(expression.getLastChild(), MESSAGE);
        }
    }

    private static boolean isIdentifier(DetailAST node) {
        return switch (node.getType()) {
            case TokenTypes.IDENT -> true;
            case TokenTypes.DOT -> isIdentifier(node.getLastChild())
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