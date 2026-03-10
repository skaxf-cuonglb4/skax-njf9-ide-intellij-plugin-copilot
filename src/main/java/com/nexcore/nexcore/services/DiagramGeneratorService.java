package com.nexcore.nexcore.services;

import com.nexcore.nexcore.model.MethodDiagram;
import com.intellij.openapi.project.Project;
import com.intellij.psi.*;
import com.intellij.psi.search.searches.MethodReferencesSearch;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.util.Query;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Service for analyzing Java methods and generating deep call graph diagrams.
 * Uses IntelliJ's PSI API to traverse method calls recursively.
 */
public class DiagramGeneratorService {
    private final Project project;

    // Pattern to detect SQL queries
    private static final Pattern SQL_PATTERN = Pattern.compile(
        "(SELECT|INSERT|UPDATE|DELETE|CREATE|ALTER|DROP)\\s+",
        Pattern.CASE_INSENSITIVE
    );

    // Track visited methods to avoid infinite recursion
    private final Set<String> visitedMethods = new HashSet<>();
    private static final int MAX_DEPTH = 5; // Increased depth for better analysis

    public DiagramGeneratorService(Project project) {
        this.project = project;
    }

    /**
     * Generates diagrams for all methods in a Java file.
     */
    public List<MethodDiagram> generateDiagramsForFile(PsiJavaFile javaFile) {
        List<MethodDiagram> diagrams = new ArrayList<>();

        for (PsiClass psiClass : javaFile.getClasses()) {
            diagrams.addAll(generateDiagramsForClass(psiClass));
        }

        return diagrams;
    }

    /**
     * Generates diagrams for all methods in a class.
     */
    private List<MethodDiagram> generateDiagramsForClass(PsiClass psiClass) {
        List<MethodDiagram> diagrams = new ArrayList<>();

        String className = psiClass.getName();
        if (className == null) {
            className = "Anonymous";
        }

        for (PsiMethod method : psiClass.getMethods()) {
            // Reset visited methods for each top-level method
            visitedMethods.clear();

            MethodDiagram diagram = generateDeepCallGraph(className, method, 0);
            if (diagram != null) {
                diagrams.add(diagram);
            }
        }

        // Process inner classes recursively
        for (PsiClass innerClass : psiClass.getInnerClasses()) {
            diagrams.addAll(generateDiagramsForClass(innerClass));
        }

        return diagrams;
    }

    /**
     * Generates a deep call graph for a method using recursive analysis.
     */
    private MethodDiagram generateDeepCallGraph(String className, PsiMethod method, int depth) {
        String methodName = method.getName();
        String fullSignature = buildMethodSignature(method);
        String methodKey = getMethodKey(method);

        // Check if we've already analyzed this method (prevent infinite recursion)
        if (visitedMethods.contains(methodKey)) {
            return null;
        }

        if (depth >= MAX_DEPTH) {
            return null;
        }

        visitedMethods.add(methodKey);

        MethodDiagram diagram = new MethodDiagram(className, methodName, fullSignature);

        // Analyze method body
        PsiCodeBlock body = method.getBody();
        if (body == null) {
            return diagram; // Abstract or interface method
        }

        // Add entry step
        diagram.addStep(new MethodDiagram.DiagramStep(
            MethodDiagram.StepType.INQUIRE,
            "Method Entry",
            methodName + "(" + getParameterList(method) + ")"
        ));

        // Deep analysis of method body
        analyzeMethodBodyDeep(body, diagram, depth);

        return diagram;
    }

    /**
     * Deep analysis of method body to find all method calls and SQL queries.
     */
    private void analyzeMethodBodyDeep(PsiCodeBlock body, MethodDiagram diagram, int depth) {
        // Find all method call expressions in the body
        Collection<PsiMethodCallExpression> methodCalls =
            PsiTreeUtil.collectElementsOfType(body, PsiMethodCallExpression.class);

        // Find all local variables (for SQL detection)
        Collection<PsiDeclarationStatement> declarations =
            PsiTreeUtil.collectElementsOfType(body, PsiDeclarationStatement.class);

        // Find all if statements (for null checks)
        Collection<PsiIfStatement> ifStatements =
            PsiTreeUtil.collectElementsOfType(body, PsiIfStatement.class);

        // Process declarations for SQL queries
        for (PsiDeclarationStatement declaration : declarations) {
            analyzeDeclaration(declaration, diagram);
        }

        // Process method calls
        for (PsiMethodCallExpression methodCall : methodCalls) {
            analyzeMethodCallDeep(methodCall, diagram, depth);
        }

        // Process if statements for validation
        for (PsiIfStatement ifStatement : ifStatements) {
            analyzeIfStatement(ifStatement, diagram);
        }

        // Find return statement
        Collection<PsiReturnStatement> returns =
            PsiTreeUtil.collectElementsOfType(body, PsiReturnStatement.class);
        if (!returns.isEmpty()) {
            PsiReturnStatement returnStmt = returns.iterator().next();
            diagram.addStep(new MethodDiagram.DiagramStep(
                MethodDiagram.StepType.RESPONSE,
                "Return Response",
                returnStmt.getText()
            ));
        }
    }

    /**
     * Analyzes a declaration statement for SQL queries.
     */
    private void analyzeDeclaration(PsiDeclarationStatement declaration, MethodDiagram diagram) {
        for (PsiElement element : declaration.getDeclaredElements()) {
            if (element instanceof PsiLocalVariable variable) {
                PsiExpression initializer = variable.getInitializer();
                if (initializer != null) {
                    String sql = extractSqlFromExpression(initializer);
                    if (sql != null) {
                        diagram.addStep(new MethodDiagram.DiagramStep(
                            MethodDiagram.StepType.SELECT,
                            "Database Query",
                            variable.getName() + " = query(...)",
                            sql,
                            false
                        ));
                    }
                }
            }
        }
    }

    /**
     * Deep analysis of a method call - recursively analyzes the called method.
     */
    private void analyzeMethodCallDeep(PsiMethodCallExpression methodCall, MethodDiagram diagram, int depth) {
        PsiMethod calledMethod = methodCall.resolveMethod();
        if (calledMethod == null) {
            return;
        }

        PsiClass calledClass = calledMethod.getContainingClass();
        if (calledClass == null) {
            return;
        }

        String calledClassName = calledClass.getName();
        String calledMethodName = calledMethod.getName();
        String qualifiedName = calledClass.getQualifiedName();

        // Skip Java built-in classes
        if (qualifiedName == null || qualifiedName.startsWith("java.") || qualifiedName.startsWith("javax.")) {
            return;
        }

        // Skip if already processed
        String methodKey = getMethodKey(calledMethod);
        if (visitedMethods.contains(methodKey)) {
            // Still show the call, but don't recurse
            diagram.addStep(new MethodDiagram.DiagramStep(
                MethodDiagram.StepType.PROCESS,
                "Call to " + calledClassName,
                calledClassName + "." + calledMethodName + "()",
                null,
                false,
                calledClassName,
                calledMethodName,
                buildMethodSignature(calledMethod)
            ));
            return;
        }

        // Add step for this method call
        diagram.addStep(new MethodDiagram.DiagramStep(
            MethodDiagram.StepType.PROCESS,
            "Call to " + calledClassName,
            calledClassName + "." + calledMethodName + "()",
            null,
            false,
            calledClassName,
            calledMethodName,
            buildMethodSignature(calledMethod)
        ));

        // Recursively analyze the called method
        if (depth < MAX_DEPTH - 1) {
            MethodDiagram nestedDiagram = generateDeepCallGraph(calledClassName, calledMethod, depth + 1);
            if (nestedDiagram != null) {
                // Add nested method's steps to current diagram with indentation marker
                for (MethodDiagram.DiagramStep step : nestedDiagram.getSteps()) {
                    if (step.getType() != MethodDiagram.StepType.INQUIRE) { // Skip entry of nested
                        diagram.addStep(step);
                    }
                }
            }
        }
    }

    /**
     * Analyzes if statement for null checks and validations.
     */
    private void analyzeIfStatement(PsiIfStatement ifStatement, MethodDiagram diagram) {
        PsiExpression condition = ifStatement.getCondition();
        if (condition != null) {
            String conditionText = condition.getText();
            if (conditionText.contains("null") || conditionText.contains("==") ||
                conditionText.contains("!=") || conditionText.contains("isEmpty")) {
                diagram.addStep(new MethodDiagram.DiagramStep(
                    MethodDiagram.StepType.NULL_CHECK,
                    "Validation Check",
                    conditionText,
                    null,
                    true
                ));
            }
        }
    }

    /**
     * Extracts SQL query from an expression tree.
     */
    private String extractSqlFromExpression(PsiExpression expression) {
        // Search entire expression tree for SQL strings
        Collection<PsiLiteralExpression> literals =
            PsiTreeUtil.collectElementsOfType(expression, PsiLiteralExpression.class);

        for (PsiLiteralExpression literal : literals) {
            Object value = literal.getValue();
            if (value instanceof String) {
                String text = (String) value;
                Matcher matcher = SQL_PATTERN.matcher(text);
                if (matcher.find()) {
                    return text;
                }
            }
        }

        return null;
    }

    /**
     * Creates a unique key for a method to track visited methods.
     */
    private String getMethodKey(PsiMethod method) {
        PsiClass containingClass = method.getContainingClass();
        String className = containingClass != null ? containingClass.getQualifiedName() : "Unknown";
        return className + "." + method.getName() + "(" + getParameterTypes(method) + ")";
    }

    /**
     * Gets parameter types as a string.
     */
    private String getParameterTypes(PsiMethod method) {
        StringBuilder sb = new StringBuilder();
        PsiParameter[] parameters = method.getParameterList().getParameters();
        for (int i = 0; i < parameters.length; i++) {
            if (i > 0) sb.append(",");
            sb.append(parameters[i].getType().getPresentableText());
        }
        return sb.toString();
    }

    /**
     * Gets parameter list as a string.
     */
    private String getParameterList(PsiMethod method) {
        StringBuilder sb = new StringBuilder();
        PsiParameter[] parameters = method.getParameterList().getParameters();
        for (int i = 0; i < parameters.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(parameters[i].getType().getPresentableText())
              .append(" ")
              .append(parameters[i].getName());
        }
        return sb.toString();
    }

    /**
     * Builds a readable method signature.
     */
    private String buildMethodSignature(PsiMethod method) {
        StringBuilder signature = new StringBuilder();
        signature.append(method.getName()).append("(");
        signature.append(getParameterList(method));
        signature.append(")");
        return signature.toString();
    }
}


