package com.nexcore.nexcore.services;

import com.nexcore.nexcore.model.ClassDiagramData;
import com.nexcore.nexcore.model.MethodComponent;
import com.intellij.openapi.project.Project;
import com.intellij.psi.*;

import java.util.*;
import java.util.regex.Pattern;

/**
 * Parses Java source code into MethodComponent trees for diagram rendering.
 *
 * <h2>Parsing Rules:</h2>
 * <ul>
 *   <li><b>IF / ELSE-IF / ELSE</b>: All at the same sibling level — no nesting of else inside if.</li>
 *   <li><b>TRY-CATCH-FINALLY</b>: Split into separate sibling components:
 *       TRY_BLOCK → body of try, CATCH_BLOCK → each catch clause, FINALLY_BLOCK → finally body.</li>
 *   <li><b>RETURN</b>: Emits a RETURN component with the return expression text.</li>
 *   <li><b>THROW</b>: Emits a THROW component with the exception class name.</li>
 *   <li><b>External method calls</b>: Detected via @Autowired fields or constructor injection.
 *       Only calls on tracked dependency variables are shown as METHOD_CALL components.</li>
 *   <li>All other statements (local assignments, declarations, etc.) are skipped.</li>
 * </ul>
 *
 * @author Nexcore Team
 * @version 3.0 (Refactored)
 */
public class JavaParserService {

    private final Project project;

    private final Set<String> internalMethods = new HashSet<>();

    private void extractInternalMethods(PsiClass psiClass) {
        internalMethods.clear();
        for (PsiMethod method : psiClass.getMethods()) {
            if (!isUtilityMethod(method)) {
                internalMethods.add(method.getName());
            }
        }
    }


    /** Detects SQL keywords in string arguments. */
    private static final Pattern SQL_PATTERN = Pattern.compile(
        "(SELECT|INSERT|UPDATE|DELETE|CREATE|ALTER|DROP)\\s+.*",
        Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    /**
     * Maps injected variable names → their declared type names.
     * Example: "issueService" → "IssueService", "periodsService" → "ProjectPeriodsService"
     * Populated from @Autowired fields and constructor parameters.
     */
    private final Map<String, String> externalDependencies = new HashMap<>();

    public JavaParserService(Project project) {
        this.project = project;
    }

    // =========================================================================
    // PUBLIC API
    // =========================================================================

    /**
     * Analyzes an entire Java class and builds diagram data.
     *
     * @param psiClass The class to analyze
     * @return ClassDiagramData with all method component trees
     */
    public ClassDiagramData analyzeClass(PsiClass psiClass) {
        String className = psiClass.getName() != null ? psiClass.getName() : "Unknown";
        ClassDiagramData diagramData = new ClassDiagramData(className, psiClass);

        externalDependencies.clear();
        extractExternalDependencies(psiClass);
        extractInternalMethods(psiClass);
        for (PsiMethod method : psiClass.getMethods()) {
            if (isUtilityMethod(method)) continue;
            MethodComponent mc = analyzeMethod(method);
            mc.setOwningClass(className);
            mc.setOwnershipType(MethodComponent.OwnershipType.MAIN);
            diagramData.addMethod(mc);
        }

        return diagramData;
    }

    /**
     * Analyzes an external method and builds its component tree for lazy expansion.
     * The externalDependencies map is populated from the method's containing class.
     *
     * @param method The resolved external method to analyze
     * @return MethodComponent tree for the external method body
     */
    public MethodComponent analyzeExternalMethod(PsiMethod method) {
        PsiClass containingClass = method.getContainingClass();
        if (containingClass != null) {
            externalDependencies.clear();
            extractExternalDependencies(containingClass);
            extractInternalMethods(containingClass);
        }
        String className = containingClass != null && containingClass.getName() != null
            ? containingClass.getName() : "Unknown";
        MethodComponent root = analyzeMethod(method);
        root.setOwningClass(className);
        root.setOwnershipType(MethodComponent.OwnershipType.EXTERNAL);
        return root;
    }

    /**
     * Analyzes a single method and builds its component tree.
     *
     * @param method The method to analyze
     * @return MethodComponent tree rooted at the method declaration
     */
    public MethodComponent analyzeMethod(PsiMethod method) {
        String methodName = buildMethodSignature(method);
        MethodComponent root = new MethodComponent(
            MethodComponent.ComponentType.METHOD, methodName, method);

        PsiCodeBlock body = method.getBody();
        if (body != null) {
            List<MethodComponent> components = analyzeStatements(body.getStatements());
            for (MethodComponent c : components) {
                root.addChild(c);
            }
        }

        return root;
    }

    // =========================================================================
    // DEPENDENCY EXTRACTION
    // =========================================================================

    /**
     * Scans @Autowired fields and constructor parameters to build the dependency map.
     * Also traces "this.field = param" assignments in constructors.
     */
    private void extractExternalDependencies(PsiClass psiClass) {
        // @Autowired fields
        for (PsiField field : psiClass.getFields()) {
            PsiModifierList mods = field.getModifierList();
            if (mods != null &&
                    (mods.findAnnotation("org.springframework.beans.factory.annotation.Autowired") != null ||
                            mods.findAnnotation("nexcore.framework.core.component.streotype.BizUnitBind") != null )) {
                externalDependencies.put(field.getName(), field.getType().getPresentableText());
            }
        }

        // Constructor injection
        for (PsiMethod constructor : psiClass.getConstructors()) {
            for (PsiParameter param : constructor.getParameterList().getParameters()) {
                String paramName = param.getName();
                String typeName  = param.getType().getPresentableText();
                externalDependencies.put(paramName, typeName);

                // Trace this.field = param assignments
                PsiCodeBlock body = constructor.getBody();
                if (body == null) continue;
                for (PsiStatement stmt : body.getStatements()) {
                    if (!(stmt instanceof PsiExpressionStatement)) continue;
                    PsiExpression expr = ((PsiExpressionStatement) stmt).getExpression();
                    if (!(expr instanceof PsiAssignmentExpression)) continue;
                    PsiAssignmentExpression assign = (PsiAssignmentExpression) expr;
                    PsiExpression lhs = assign.getLExpression();
                    PsiExpression rhs = assign.getRExpression();
                    if (lhs instanceof PsiReferenceExpression && rhs instanceof PsiReferenceExpression) {
                        String rhsName = ((PsiReferenceExpression) rhs).getReferenceName();
                        String lhsName = ((PsiReferenceExpression) lhs).getReferenceName();
                        if (paramName.equals(rhsName) && lhsName != null) {
                            externalDependencies.put(lhsName, typeName);
                        }
                    }
                }
            }
        }
    }

    // =========================================================================
    // STATEMENT ANALYSIS — returns a flat list of sibling components
    // =========================================================================

    /**
     * Converts an array of PSI statements into a flat list of MethodComponents.
     * Each statement may expand into multiple siblings (e.g., IF + ELSE-IF + ELSE,
     * or TRY_BLOCK + CATCH_BLOCK + FINALLY_BLOCK).
     */
    private List<MethodComponent> analyzeStatements(PsiStatement[] statements) {
        List<MethodComponent> result = new ArrayList<>();
        for (PsiStatement stmt : statements) {
            result.addAll(analyzeStatementToList(stmt));
        }
        return result;
    }

    /**
     * Converts a single PSI statement into zero or more MethodComponents.
     * Returns a list because one statement (e.g., try-catch) expands into several siblings.
     */
    private List<MethodComponent> analyzeStatementToList(PsiStatement statement) {
        if (statement instanceof PsiTryStatement) {
            return analyzeTryStatement((PsiTryStatement) statement);

        } else if (statement instanceof PsiIfStatement) {
            return analyzeIfChain((PsiIfStatement) statement);

        } else if (statement instanceof PsiForStatement) {
            return singletonList(analyzeForStatement((PsiForStatement) statement));

        } else if (statement instanceof PsiForeachStatement) {
            return singletonList(analyzeForeachStatement((PsiForeachStatement) statement));

        } else if (statement instanceof PsiWhileStatement) {
            return singletonList(analyzeWhileStatement((PsiWhileStatement) statement));

        } else if (statement instanceof PsiDoWhileStatement) {
            return singletonList(analyzeDoWhileStatement((PsiDoWhileStatement) statement));

        } else if (statement instanceof PsiThrowStatement) {
            return singletonList(analyzeThrowStatement((PsiThrowStatement) statement));

        } else if (statement instanceof PsiReturnStatement) {
            return singletonList(analyzeReturnStatement((PsiReturnStatement) statement));

        } else if (statement instanceof PsiExpressionStatement) {
            PsiExpression expr = ((PsiExpressionStatement) statement).getExpression();
            MethodComponent c = findExternalCallInExpression(expr, statement);
            return c != null ? singletonList(c) : Collections.emptyList();

        } else if (statement instanceof PsiDeclarationStatement) {
            // Type var = externalDep.method();
            for (PsiElement elem : ((PsiDeclarationStatement) statement).getDeclaredElements()) {
                if (elem instanceof PsiLocalVariable) {
                    PsiExpression init = ((PsiLocalVariable) elem).getInitializer();
                    if (init != null) {
                        MethodComponent c = findExternalCallInExpression(init, statement);
                        if (c != null) return singletonList(c);
                    }
                }
            }
        } else if (statement instanceof PsiBlockStatement) {
            return analyzeStatements(((PsiBlockStatement) statement).getCodeBlock().getStatements());
        }

        return Collections.emptyList();
    }

    // =========================================================================
    // TRY → [TRY_BLOCK, CATCH_BLOCK..., FINALLY_BLOCK?] (all siblings)
    // =========================================================================

    /**
     * Splits a try statement into separate sibling components:
     * <pre>
     *   TRY_BLOCK     → contains children from the try body
     *   CATCH_BLOCK   → one per catch clause (label = "catch (ExType e)")
     *   FINALLY_BLOCK → if a finally block exists
     * </pre>
     * All three are siblings, NOT nested inside each other.
     */
    private List<MethodComponent> analyzeTryStatement(PsiTryStatement tryStmt) {
        List<MethodComponent> result = new ArrayList<>();

        // --- TRY_BLOCK ---
        PsiCodeBlock tryBlock = tryStmt.getTryBlock();
        if (tryBlock != null) {
            MethodComponent tryComp = new MethodComponent(
                MethodComponent.ComponentType.TRY_BLOCK, "try", tryStmt);
            for (MethodComponent child : analyzeStatements(tryBlock.getStatements())) {
                tryComp.addChild(child);
            }
            result.add(tryComp);
        }

        // --- CATCH_BLOCK (one per clause) ---
        for (PsiCatchSection catchSection : tryStmt.getCatchSections()) {
            PsiParameter param = catchSection.getParameter();
            String exceptionType = param != null ? param.getType().getPresentableText() : "Exception";
            String label = "catch (" + exceptionType + ")";

            MethodComponent catchComp = new MethodComponent(
                MethodComponent.ComponentType.CATCH_BLOCK, label, catchSection);

            PsiCodeBlock catchBlock = catchSection.getCatchBlock();
            if (catchBlock != null) {
                for (MethodComponent child : analyzeStatements(catchBlock.getStatements())) {
                    catchComp.addChild(child);
                }
            }
            result.add(catchComp);
        }

        // --- FINALLY_BLOCK ---
        PsiCodeBlock finallyBlock = tryStmt.getFinallyBlock();
        if (finallyBlock != null) {
            MethodComponent finallyComp = new MethodComponent(
                MethodComponent.ComponentType.FINALLY_BLOCK, "finally", tryStmt);
            for (MethodComponent child : analyzeStatements(finallyBlock.getStatements())) {
                finallyComp.addChild(child);
            }
            result.add(finallyComp);
        }

        return result;
    }

    // =========================================================================
    // IF → [IF_CONDITION, ELSE_IF_CONDITION..., ELSE_BLOCK?] (all siblings)
    // =========================================================================

    /**
     * Flattens an if/else-if/else chain into a flat list of sibling components.
     * <pre>
     *   IF_CONDITION      → first if
     *   ELSE_IF_CONDITION → each else-if
     *   ELSE_BLOCK        → the final else (if any)
     * </pre>
     * None of these are nested inside each other — they are true siblings.
     */
    private List<MethodComponent> analyzeIfChain(PsiIfStatement ifStmt) {
        List<MethodComponent> result = new ArrayList<>();

        // First IF
        String condition = ifStmt.getCondition() != null ? ifStmt.getCondition().getText() : "condition";
        MethodComponent ifComp = new MethodComponent(
            MethodComponent.ComponentType.IF_CONDITION, "if (" + truncateCondition(condition) + ")", ifStmt);
        addBranchChildren(ifComp, ifStmt.getThenBranch());
        result.add(ifComp);

        // Walk the else chain
        PsiStatement elseBranch = ifStmt.getElseBranch();
        while (elseBranch != null) {
            if (elseBranch instanceof PsiIfStatement) {
                // This is an else-if
                PsiIfStatement elseIfStmt = (PsiIfStatement) elseBranch;
                String elseIfCond = elseIfStmt.getCondition() != null ?
                    elseIfStmt.getCondition().getText() : "condition";
                MethodComponent elseIfComp = new MethodComponent(
                    MethodComponent.ComponentType.ELSE_IF_CONDITION,
                    "else if (" + truncateCondition(elseIfCond) + ")",
                    elseIfStmt);
                addBranchChildren(elseIfComp, elseIfStmt.getThenBranch());
                result.add(elseIfComp);
                elseBranch = elseIfStmt.getElseBranch();
            } else {
                // Plain else block
                MethodComponent elseComp = new MethodComponent(
                    MethodComponent.ComponentType.ELSE_BLOCK, "else", elseBranch);
                addBranchChildren(elseComp, elseBranch);
                result.add(elseComp);
                elseBranch = null;
            }
        }

        return result;
    }

    /**
     * Adds the children of a branch statement (then/else body) to a parent component.
     * Handles both block-wrapped ({}) and single-statement branches.
     */
    private void addBranchChildren(MethodComponent parent, PsiStatement branch) {
        if (branch == null) return;
        if (branch instanceof PsiBlockStatement) {
            for (MethodComponent child : analyzeStatements(
                    ((PsiBlockStatement) branch).getCodeBlock().getStatements())) {
                parent.addChild(child);
            }
        } else {
            for (MethodComponent child : analyzeStatementToList(branch)) {
                parent.addChild(child);
            }
        }
    }

    // =========================================================================
    // LOOPS
    // =========================================================================

    private MethodComponent analyzeForStatement(PsiForStatement forStmt) {
        String init = forStmt.getInitialization() != null ? forStmt.getInitialization().getText() : "";
        String cond = forStmt.getCondition() != null ? forStmt.getCondition().getText() : "";
        MethodComponent comp = new MethodComponent(
            MethodComponent.ComponentType.FOR_LOOP,
            "for (" + truncateCondition(init + "; " + cond) + ")",
            forStmt);
        addBranchChildren(comp, forStmt.getBody());
        return comp;
    }

    private MethodComponent analyzeForeachStatement(PsiForeachStatement foreachStmt) {
        String param = foreachStmt.getIterationParameter().getName();
        String iteratedExpr = foreachStmt.getIteratedValue() != null ?
            foreachStmt.getIteratedValue().getText() : "...";
        MethodComponent comp = new MethodComponent(
            MethodComponent.ComponentType.FOR_LOOP,
            "for (" + param + " : " + truncateCondition(iteratedExpr) + ")",
            foreachStmt);
        addBranchChildren(comp, foreachStmt.getBody());
        return comp;
    }

    private MethodComponent analyzeWhileStatement(PsiWhileStatement whileStmt) {
        String cond = whileStmt.getCondition() != null ? whileStmt.getCondition().getText() : "condition";
        MethodComponent comp = new MethodComponent(
            MethodComponent.ComponentType.WHILE_LOOP,
            "while (" + truncateCondition(cond) + ")",
            whileStmt);
        addBranchChildren(comp, whileStmt.getBody());
        return comp;
    }

    private MethodComponent analyzeDoWhileStatement(PsiDoWhileStatement doWhileStmt) {
        String cond = doWhileStmt.getCondition() != null ? doWhileStmt.getCondition().getText() : "condition";
        MethodComponent comp = new MethodComponent(
            MethodComponent.ComponentType.WHILE_LOOP,
            "do-while (" + truncateCondition(cond) + ")",
            doWhileStmt);
        addBranchChildren(comp, doWhileStmt.getBody());
        return comp;
    }

    // =========================================================================
    // THROW / RETURN
    // =========================================================================

    /**
     * Builds a THROW component showing the exception class being thrown.
     * Example: "throw new IllegalArgumentException(...)" → "throw IllegalArgumentException"
     */
    private MethodComponent analyzeThrowStatement(PsiThrowStatement throwStmt) {
        String label = "throw";
        PsiExpression exception = throwStmt.getException();
        if (exception != null) {
            if (exception instanceof PsiNewExpression) {
                PsiNewExpression newExpr = (PsiNewExpression) exception;
                if (newExpr.getClassReference() != null) {
                    label = "throw " + newExpr.getClassReference().getReferenceName();
                }
            } else {
                String text = exception.getText();
                label = "throw " + (text.length() > 40 ? text.substring(0, 37) + "..." : text);
            }
        }
        return new MethodComponent(MethodComponent.ComponentType.THROW, label, throwStmt);
    }

    /**
     * Builds a RETURN component.
     * If the return expression contains an external call, that call is shown as a child.
     * Label shows a shortened version of the return expression.
     */
    private MethodComponent analyzeReturnStatement(PsiReturnStatement returnStmt) {
        String label = "return";
        PsiExpression retVal = returnStmt.getReturnValue();
        if (retVal != null) {
            String text = retVal.getText();
            label = "return " + (text.length() > 40 ? text.substring(0, 37) + "..." : text);
        }
        MethodComponent returnComp = new MethodComponent(
            MethodComponent.ComponentType.RETURN, label, returnStmt);

        // If the return expression itself calls an external method, add it as a child
        if (retVal != null) {
            MethodComponent call = findExternalCallInExpression(retVal, returnStmt);
            if (call != null) returnComp.addChild(call);
        }
        return returnComp;
    }

    // =========================================================================
    // EXTERNAL METHOD CALL DETECTION
    // =========================================================================

    /**
     * Walks an expression tree to find the first external dependency method call.
     * External = the qualifier variable is in {@link #externalDependencies}.
     *
     * Handles:
     * - Direct call:      service.method()
     * - Assignment RHS:   var = service.method()
     * - Chained call:     service.method().other()  (checks qualifier recursively)
     * - Parenthesized:    (service.method())
     *
     * @param expr      The expression to inspect
     * @param psiSource The parent PSI statement (used as fallback psiElement)
     * @return METHOD_CALL or SQL_QUERY component, or null if no external call found
     */
    private MethodComponent findExternalCallInExpression(PsiExpression expr, PsiElement psiSource) {
        if (expr == null) return null;

        if (expr instanceof PsiMethodCallExpression) {
            PsiMethodCallExpression call = (PsiMethodCallExpression) expr;

            // First check external calls
            MethodComponent external = buildExternalCallComponent(call);
            if (external != null) return external;

            // Then check internal calls
            MethodComponent internal = buildInternalCallComponent(call);
            if (internal != null) return internal;

            // Qualifier recursion (chained calls: a.b().c())
            PsiExpression qualifier = call.getMethodExpression().getQualifierExpression();
            return findExternalCallInExpression(qualifier, psiSource);

        } else if (expr instanceof PsiAssignmentExpression) {
            return findExternalCallInExpression(
                    ((PsiAssignmentExpression) expr).getRExpression(), psiSource);

        } else if (expr instanceof PsiParenthesizedExpression) {
            return findExternalCallInExpression(
                    ((PsiParenthesizedExpression) expr).getExpression(), psiSource);

        } else if (expr instanceof PsiTypeCastExpression) {
            return findExternalCallInExpression(
                    ((PsiTypeCastExpression) expr).getOperand(), psiSource);
        }

        return null;
    }

    private MethodComponent buildInternalCallComponent(PsiMethodCallExpression methodCall) {
        PsiReferenceExpression methodExpr = methodCall.getMethodExpression();
        String methodName = methodExpr.getReferenceName();
        if (methodName == null) return null;

        PsiExpression qualifier = methodExpr.getQualifierExpression();
        String qualifierText = qualifier != null ? qualifier.getText() : null;

        // Case 1: bare call or "this.method()"
        if (qualifierText == null || "this".equals(qualifierText)) {
            if (internalMethods.contains(methodName)) {
                return new MethodComponent(
                        MethodComponent.ComponentType.INTERNAL_METHOD_CALL,
                        methodName + "()",
                        methodCall
                );
            }
        }

        // Case 2: static call like MyClass.method()
        PsiMethod resolved = methodCall.resolveMethod();
        if (resolved != null) {
            PsiClass containingClass = resolved.getContainingClass();
            if (containingClass != null && containingClass.equals(methodExpr.getContainingFile())) {
                if (internalMethods.contains(methodName)) {
                    return new MethodComponent(
                            MethodComponent.ComponentType.INTERNAL_METHOD_CALL,
                            containingClass.getName() + "." + methodName + "()",
                            methodCall
                    );
                }
            }
        }

        return null;
    }





    /**
     * Checks if a method call is on a tracked external dependency variable.
     * If yes, builds and returns the appropriate component (SQL_QUERY or METHOD_CALL).
     * If no, returns null.
     *
     * @param methodCall The method call expression to check
     * @return MethodComponent or null
     */
    private MethodComponent buildExternalCallComponent(PsiMethodCallExpression methodCall) {
        PsiReferenceExpression methodExpr = methodCall.getMethodExpression();
        PsiExpression qualifier = methodExpr.getQualifierExpression();
        String methodName = methodExpr.getReferenceName();
        if (methodName == null) return null;

        // Must have a qualifier (not a bare local call)
        if (qualifier == null) return null;

        // The qualifier must be a simple variable name in our dependency map
        String qualifierText = qualifier.getText();

        // Handle chained qualifiers like "this.service" → check last part
        String lookupKey = qualifierText;
        if (qualifierText.startsWith("this.")) {
            lookupKey = qualifierText.substring(5);
        }

        if (!externalDependencies.containsKey(lookupKey)) return null;

        String externalClassName = externalDependencies.get(lookupKey);
        String label = externalClassName + "." + methodName + "()";

        // Check if any string argument contains SQL
        for (PsiExpression arg : methodCall.getArgumentList().getExpressions()) {
            String argText = arg.getText();
            if (argText.contains("\"") || argText.contains("'")) {
                String content = extractStringContent(argText);
                if (SQL_PATTERN.matcher(content).find()) {
                    MethodComponent sqlComp = new MethodComponent(
                        MethodComponent.ComponentType.SQL_QUERY, label, methodCall);
                    sqlComp.setMetadata(content);
                    return sqlComp;
                }
            }
        }

        // Regular external method call — mark ownership metadata
        MethodComponent comp = new MethodComponent(
            MethodComponent.ComponentType.METHOD_CALL, label, methodCall);
        comp.setOwningClass(externalClassName);
        comp.setOwnershipType(MethodComponent.OwnershipType.EXTERNAL);
        return comp;
    }

    // =========================================================================
    // HELPERS
    // =========================================================================

    private boolean isUtilityMethod(PsiMethod method) {
        String name = method.getName();
        return name.startsWith("get") || name.startsWith("set") ||
               name.equals("toString") || name.equals("equals") || name.equals("hashCode");
    }

    private String buildMethodSignature(PsiMethod method) {
        StringBuilder sb = new StringBuilder(method.getName()).append("(");
        PsiParameter[] params = method.getParameterList().getParameters();
        for (int i = 0; i < params.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(params[i].getType().getPresentableText())
              .append(" ").append(params[i].getName());
        }
        sb.append(")");
        PsiType returnType = method.getReturnType();
        if (returnType != null) sb.append(": ").append(returnType.getPresentableText());
        return sb.toString();
    }

    /** Truncates long condition text to keep labels readable. */
    private String truncateCondition(String text) {
        if (text == null) return "";
        text = text.trim();
        return text.length() > 50 ? text.substring(0, 47) + "..." : text;
    }

    private String extractStringContent(String text) {
        return text.replaceAll("[\"']", "").replaceAll("\\s*\\+\\s*", " ").trim();
    }

    private List<MethodComponent> singletonList(MethodComponent c) {
        if (c == null) return Collections.emptyList();
        List<MethodComponent> list = new ArrayList<>(1);
        list.add(c);
        return list;
    }
}

