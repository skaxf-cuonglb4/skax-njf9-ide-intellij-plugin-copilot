package com.nexcore.nexcore.ui;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ModalityState;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.project.Project;
import com.intellij.pom.Navigatable;
import com.intellij.psi.*;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.ui.JBColor;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.util.concurrency.AppExecutorUtil;
import com.nexcore.nexcore.model.ClassDiagramData;
import com.nexcore.nexcore.model.MethodComponent;
import com.nexcore.nexcore.services.JavaParserService;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.*;
import java.util.List;

/**
 * UML Sequence Diagram style panel - renders method execution flow visually.
 *
 * <h2>Architecture Overview:</h2>
 * <pre>
 * 1. PRE-ANALYSIS PHASE (Constructor, Read Action):
 *    - Scans all method calls in the Java class
 *    - Identifies important external classes (Services, DAOs, etc.)
 *    - Filters out DTOs, utilities, and Java built-ins
 *    - Caches method metadata to avoid EDT violations
 *
 * 2. RENDERING PHASE (paintComponent, EDT):
 *    - Draws class boxes at the top
 *    - Draws lifelines (vertical dashed lines)
 *    - Iterates through method components and draws each one
 *    - Uses cached data only (no PSI operations on EDT!)
 *
 * 3. INTERACTION PHASE (Mouse Events, EDT):
 *    - Detects clicks on components
 *    - Navigates to corresponding source code
 * </pre>
 *
 * <h2>Visual Layout:</h2>
 * <pre>
 * [MainClass]    [Service]    [DAO]
 *      │             │           │
 *      │─────────────→ method1() │  ← Arrow = method call
 *      │             │           │
 *      │─────────────────────────→  ← Arrow = method call
 *      │             │           │
 * </pre>
 *
 * <h2>Threading Model:</h2>
 * <ul>
 *   <li><b>Constructor:</b> Runs pre-analysis in ReadAction (background thread)</li>
 *   <li><b>paintComponent:</b> Runs on EDT, uses only cached data</li>
 *   <li><b>Mouse events:</b> Run on EDT, trigger navigation</li>
 * </ul>
 *
 * @author Your Team
 * @version 2.0
 * @since 1.0
 */
@SuppressWarnings("UseJBColor")
public class ClassDiagramPanel extends JPanel {

    // ============================================================================
    // SECTION 1: DATA MODELS
    // ============================================================================

    /**
     * The parsed Java class data containing all methods and their components.
     * This is built by JavaParserService before this panel is created.
     */
    private final ClassDiagramData diagramData;

    /**
     * The IntelliJ project reference (used for lazy expansion of external methods).
     */
    private final Project project;

    /**
     * Canvas reference, kept for triggering repaint on expand.
     */
    private DiagramCanvas canvas;

    // ============================================================================
    // SECTION 2: VISUAL SETTINGS (UML Sequence Diagram Style)
    // ============================================================================

    /**
     * Width of class boxes at the top
     */
    private static final int CLASS_BOX_WIDTH = 200;

    /**
     * Height of class boxes at the top
     */
    private static final int CLASS_BOX_HEIGHT = 50;

    /**
     * Width of the execution box (vertical bar on lifeline)
     */
    private static final int EXECUTION_BOX_WIDTH = 18;

    /**
     * Height of each step/interaction in the sequence
     */
    private static final int STEP_HEIGHT = 40;

    /**
     * Horizontal spacing between class columns
     */
    private static final int HORIZONTAL_GAP = 150;

    /**
     * Vertical gap added between each sibling component so they don't stick together
     */
    private static final int COMPONENT_GAP = 10;

    /**
     * Left margin from edge of panel
     */
    private static final int LEFT_MARGIN = 40;

    /**
     * Top margin from edge of panel
     */
    private static final int TOP_MARGIN = 20;

    /**
     * Gap between class box and start of lifeline
     */
    private static final int LIFELINE_START_OFFSET = 70;

    // ============================================================================
    // SECTION 3: RUNTIME DATA STRUCTURES
    // ============================================================================

    /**
     * Maps rectangles (drawn components) to their metadata for click detection.
     * When user clicks, we check if click point is inside any rectangle.
     * <p>
     * Example: Rectangle(x=100, y=200, w=150, h=25) → ComponentInfo("getUserById()", PsiMethodCallExpression)
     */
    private final Map<Rectangle, ComponentInfo> componentBounds = new HashMap<>();

    /**
     * Maps class names to their horizontal position index.
     * <p>
     * Example:
     * "ReportHandler"  → 0 (main class, leftmost)
     * "UserService"    → 1 (first external class)
     * "ProjectDAO"     → 2 (second external class)
     * <p>
     * This determines the X position of each class box and lifeline.
     */
    private final Map<String, Integer> classPositions = new LinkedHashMap<>();

    /**
     * Current Y position while drawing. Increments as we draw each component.
     * This is reset at the start of each paint cycle.
     */
    private int currentY = TOP_MARGIN;

    // ============================================================================
    // SECTION 4: PRE-ANALYZED DATA (To avoid EDT violations)
    // ============================================================================

    /**
     * Flag indicating whether pre-analysis is complete.
     * If false, paintComponent shows "Analyzing..." message.
     */
    private boolean isAnalyzed = false;

    /**
     * Caches the getText() result for every PSI element found in all components.
     * Populated during pre-analysis (inside a ReadAction) so that paintComponent
     * (which runs on the EDT) never needs to call element.getText() directly.
     * Key: PsiElement (any component's psiElement)
     * Value: The element's source text
     */
    private final Map<PsiElement, String> psiTextCache = new HashMap<>();

    /**
     * Set of method calls that should be hidden (simple getters/setters).
     * These are detected during pre-analysis and skipped during rendering.
     * <p>
     * Example: If "dto.getName()" is a simple getter, it won't be drawn as an arrow.
     */
    private final Set<PsiElement> hiddenMethods = new HashSet<>();

    private String hoveredKey = null;
    private String selectedKey = null;
    private final List<Runnable> tooltipDrawers = new ArrayList<>();

    // ============================================================================
    // SECTION 5: CONSTRUCTOR & INITIALIZATION
    // ============================================================================

    /**
     * Creates a new ClassDiagramPanel and initiates pre-analysis.
     *
     * <h3>Initialization Flow:</h3>
     * <ol>
     *   <li>Store reference to diagram data (pre-parsed by JavaParserService)</li>
     *   <li>Set up UI (white background, BorderLayout)</li>
     *   <li>Launch background thread to pre-analyze class structure (in ReadAction)</li>
     *   <li>Create scrollable canvas for diagram rendering</li>
     *   <li>Attach mouse listeners for click navigation and cursor changes</li>
     * </ol>
     *
     * <h3>Why Pre-Analysis?</h3>
     * IntelliJ's threading model requires:
     * <ul>
     *   <li><b>PSI operations</b> (reading code structure) must be in ReadAction</li>
     *   <li><b>EDT</b> (painting, UI events) cannot do slow operations</li>
     *   <li>Solution: Analyze in background, cache results, paint uses cache only</li>
     * </ul>
     *
     * @param project     The IntelliJ project (not used currently, but available for future features)
     * @param diagramData Pre-parsed class data from JavaParserService
     */
    public ClassDiagramPanel(Project project, ClassDiagramData diagramData) {
        this.diagramData = diagramData;
        this.project = project;
        setBackground(JBColor.WHITE);
        setLayout(new BorderLayout());

        // Pre-analyze class structure in read action (NOT on EDT during paint)
        com.intellij.openapi.application.ApplicationManager.getApplication().runReadAction(() -> {
            preAnalyzeClassStructure();
        });

        // Create the actual drawing canvas
        canvas = new DiagramCanvas();
        JBScrollPane scrollPane = new JBScrollPane(canvas);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane, BorderLayout.CENTER);

        // Mouse listener: single vs double click + right-click context menu
        canvas.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                ComponentInfo info = getComponentInfoAt(e.getPoint());
                if (info == null) return;

                if (SwingUtilities.isRightMouseButton(e)) {
                    // Right-click: show context menu if this is an expandable METHOD_CALL
                    showContextMenu(e, info);
                    return;
                }

                if (e.getClickCount() == 1) {
                    selectedKey = info.getStableKey();
                    canvas.repaint();
                } else if (e.getClickCount() == 2) {
                    selectedKey = info.getStableKey();
                    handleClick(e.getPoint());
                    canvas.repaint();
                }
            }
        });

        // Mouse motion listener: hover highlight + cursor change
        canvas.addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                ComponentInfo info = getComponentInfoAt(e.getPoint());
                hoveredKey = info != null ? info.getStableKey() : null;
                canvas.setCursor(info != null ?
                        Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) :
                        Cursor.getDefaultCursor());
                canvas.repaint();
            }
        });
    }

    /**
     * Shows a context menu for a component.
     * If the component is an expandable METHOD_CALL (EXTERNAL, not yet expanded),
     * shows an "Expand" option to lazy-load the external method body.
     */
    private void showContextMenu(MouseEvent e, ComponentInfo info) {
        JPopupMenu menu = new JPopupMenu();

        // Navigate to source
        JMenuItem navItem = new JMenuItem("Go to Source");
        navItem.addActionListener(ev -> {
            if (info.psiElement != null) navigateToElement(info.psiElement);
        });
        menu.add(navItem);

        // Expand action — only for unexpanded external METHOD_CALL nodes
        if (info.methodComponent != null
                && info.methodComponent.getType() == MethodComponent.ComponentType.METHOD_CALL
                && info.methodComponent.getOwnershipType() == MethodComponent.OwnershipType.EXTERNAL
                && !info.methodComponent.isExpanded()) {
            JMenuItem expandItem = new JMenuItem("Expand");
            expandItem.addActionListener(ev -> expandExternalMethod(info.methodComponent));
            menu.add(expandItem);
        }

        // Collapse action — only for already-expanded nodes
        if (info.methodComponent != null
                && info.methodComponent.getType() == MethodComponent.ComponentType.METHOD_CALL
                && info.methodComponent.isExpanded()) {
            JMenuItem collapseItem = new JMenuItem("Collapse");
            collapseItem.addActionListener(ev -> collapseExternalMethod(info.methodComponent));
            menu.add(collapseItem);
        }

        menu.show(canvas, e.getX(), e.getY());
    }

    /**
     * Step 5: Lazy expansion of an external METHOD_CALL node.
     * <ol>
     *   <li>Resolve the PsiMethod from the call expression (in a ReadAction on pooled thread)</li>
     *   <li>Parse the external method body via JavaParserService.analyzeExternalMethod()</li>
     *   <li>Add parsed children to the component</li>
     *   <li>Mark component as expanded</li>
     *   <li>Run preAnalyzeClassStructure() again to pick up any NEW external classes</li>
     *   <li>Repaint the canvas</li>
     * </ol>
     */
    private void expandExternalMethod(MethodComponent component) {
        com.intellij.openapi.application.ApplicationManager.getApplication().executeOnPooledThread(() -> {
            com.intellij.openapi.application.ApplicationManager.getApplication().runReadAction(() -> {
                try {
                    PsiElement psiEl = component.getPsiElement();
                    if (!(psiEl instanceof PsiMethodCallExpression)) return;

                    PsiMethodCallExpression callExpr = (PsiMethodCallExpression) psiEl;
                    PsiMethod resolvedMethod = callExpr.resolveMethod();
                    if (resolvedMethod == null) return;

                    // Parse the external method body
                    JavaParserService parserService = new JavaParserService(project);
                    MethodComponent expandedMethod = parserService.analyzeExternalMethod(resolvedMethod);

                    // Add parsed children to the component (remove old ones first)
                    component.getChildren().clear();
                    for (MethodComponent child : expandedMethod.getChildren()) {
                        component.addChild(child);
                    }
                    component.setExpanded(true);

                    // Cache PSI text for newly added children (must be inside ReadAction)
                    for (MethodComponent child : component.getChildren()) {
                        cachePsiTextRecursively(child);
                    }

                    // Step 6: Recalculate layout — pick up new external classes
                    preAnalyzeClassStructure();

                } catch (Exception ex) {
                    // Ignore resolution errors silently
                }
            });

            // Repaint on EDT after analysis
            SwingUtilities.invokeLater(() -> canvas.repaint());
        });
    }


    /**
     * Resolves the call and returns a parsed MethodComponent tree, or null if resolution fails.
     * Runs inside a ReadAction (via nonBlocking above).
     */
    private MethodComponent computeExpandedChildren(Project project, MethodComponent component) {
        // Basic guards
        if (component == null) return null;

        PsiElement psiEl = component.getPsiElement();
        if (psiEl == null || !psiEl.isValid()) return null;

        // Only proceed for a Java method call
        if (!(psiEl instanceof PsiMethodCallExpression callExpr)) return null;

        // Verify file context is valid
        PsiFile containingFile = psiEl.getContainingFile();
        if (containingFile == null || !containingFile.isValid()) return null;

        // Resolve the target method (fast path)
        PsiMethod resolvedMethod = callExpr.resolveMethod();
        if (resolvedMethod == null) {
            // Try to collect diagnostics/candidates to understand why resolve failed
            logResolveDiagnostics(callExpr);
            return null;
        }

        // At this point we have a method; hand it to your parser service
        JavaParserService parserService = new JavaParserService(project);
        return parserService.analyzeExternalMethod(resolvedMethod); // may return null if parse fails
    }

    /**
     * Helpful diagnostics when resolve fails. Keep lightweight; avoid heavy computations here.
     */
    private void logResolveDiagnostics(PsiMethodCallExpression callExpr) {
        try {
            PsiReferenceExpression ref = callExpr.getMethodExpression();

            PsiExpression qualifier = ref.getQualifierExpression();
            PsiType qualifierType = (qualifier != null) ? qualifier.getType() : null;

            PsiExpression[] args = callExpr.getArgumentList().getExpressions();
            PsiType[] argTypes = new PsiType[args.length];
            for (int i = 0; i < args.length; i++) {
                argTypes[i] = args[i] != null ? args[i].getType() : null;
            }

            JavaResolveResult[] candidates = ref.multiResolve(true);

        } catch (Throwable t) {
            // Never let diagnostics break the analysis
        }
    }


    /**
     * Collapses a previously expanded external METHOD_CALL back to a leaf node.
     */
    private void collapseExternalMethod(MethodComponent component) {
        component.getChildren().clear();
        component.setExpanded(false);

        // Recalculate layout — removed classes may no longer be needed
        com.intellij.openapi.application.ApplicationManager.getApplication().executeOnPooledThread(() -> {
            com.intellij.openapi.application.ApplicationManager.getApplication().runReadAction(() -> {
                preAnalyzeClassStructure();
            });
            SwingUtilities.invokeLater(() -> canvas.repaint());
        });
    }


    /**
     * Truncates text to fit within a given width.
     * If the text is too long, appends "..." at the end.
     */
    private String truncateToFit(Graphics2D g2d, String text, int maxWidth) {
        FontMetrics fm = g2d.getFontMetrics();
        if (fm.stringWidth(text) <= maxWidth) {
            return text;
        }

        String ellipsis = "...";
        int ellipsisWidth = fm.stringWidth(ellipsis);

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            String candidate = sb.toString() + text.charAt(i);
            if (fm.stringWidth(candidate) + ellipsisWidth > maxWidth) {
                break;
            }
            sb.append(text.charAt(i));
        }
        return sb.toString() + ellipsis;
    }


    /**
     * Returns the per-class internal box key for a given class name.
     * Each class that has internal calls gets its own column box labeled "<<ClassName.internal>>".
     * Example: "MonitoringReportHandler" → "<<MonitoringReportHandler.internal>>"
     */
    private static String internalKeyFor(String className) {
        return "<<" + className + ".internal>>";
    }

    /**
     * Pre-analyzes the class structure to find all involved classes.
     * This MUST be called in a read action, NOT on EDT during painting.
     *
     * Strategy:
     * - Main class is always column 0.
     * - External classes are added in encounter order.
     * - Each "<<ClassName.internal>>" box is placed in the column IMMEDIATELY after
     *   its owner class, so it appears visually adjacent to that class.
     */
    private void preAnalyzeClassStructure() {
        classPositions.clear();

        // Pass 1: Collect an ordered list of class keys and which classes need internal boxes.
        List<String> orderedKeys = new ArrayList<>();          // encounter order, no duplicates
        Map<String, String> internalOwner = new LinkedHashMap<>(); // internalKey → ownerKey

        orderedKeys.add(diagramData.getClassName()); // main class always first

        for (MethodComponent method : diagramData.getMethods()) {
            collectClasses(method, diagramData.getClassName(), orderedKeys, internalOwner);
        }

        // Pass 2: Build final column order — after each class insert its internal box (if any).
        List<String> finalOrder = new ArrayList<>();
        for (String key : orderedKeys) {
            if (!finalOrder.contains(key)) {
                finalOrder.add(key);
            }
            // Insert this class's internal box right after it
            String internalKey = internalKeyFor(key);
            if (internalOwner.containsKey(internalKey) && !finalOrder.contains(internalKey)) {
                finalOrder.add(internalKey);
            }
        }
        // Safety net: append any internal boxes whose owner wasn't in orderedKeys
        for (String iKey : internalOwner.keySet()) {
            if (!finalOrder.contains(iKey)) {
                finalOrder.add(iKey);
            }
        }

        // Pass 3: Assign sequential column indices from the final order
        for (int i = 0; i < finalOrder.size(); i++) {
            classPositions.put(finalOrder.get(i), i);
        }

        // Cache PSI text for ALL components (so EDT paint never calls getText())
        for (MethodComponent method : diagramData.getMethods()) {
            cachePsiTextRecursively(method);
        }

        isAnalyzed = true;
    }

    /**
     * Recursively collects class keys (external + internal) in encounter order.
     *
     * @param component      Component being inspected
     * @param currentOwner   Class name that owns this component tree
     * @param orderedKeys    Accumulates class keys in encounter order (no duplicates)
     * @param internalOwner  Maps internalKey → ownerKey so Pass 2 can place them correctly
     */
    private void collectClasses(MethodComponent component, String currentOwner,
                                List<String> orderedKeys, Map<String, String> internalOwner) {
        switch (component.getType()) {
            case METHOD_CALL:
            case SQL_QUERY: {
                String calledClass = component.getOwningClass();
                if (calledClass == null || calledClass.equals(diagramData.getClassName())) {
                    calledClass = extractClassNameSafe(component);
                }
                if (calledClass != null && !calledClass.equals(diagramData.getClassName())
                        && !orderedKeys.contains(calledClass)) {
                    orderedKeys.add(calledClass);
                }
                if (calledClass != null && component.getOwningClass() == null) {
                    component.setOwningClass(calledClass);
                }
                cacheMethodCode(component);

                String childOwner = (calledClass != null && !calledClass.equals(diagramData.getClassName()))
                        ? calledClass : currentOwner;
                for (MethodComponent child : component.getChildren()) {
                    collectClasses(child, childOwner, orderedKeys, internalOwner);
                }
                break;
            }
            case INTERNAL_METHOD_CALL: {
                // Record that currentOwner needs an internal box
                String internalKey = internalKeyFor(currentOwner);
                internalOwner.put(internalKey, currentOwner);
                for (MethodComponent child : component.getChildren()) {
                    collectClasses(child, currentOwner, orderedKeys, internalOwner);
                }
                break;
            }
            default: {
                for (MethodComponent child : component.getChildren()) {
                    collectClasses(child, currentOwner, orderedKeys, internalOwner);
                }
                break;
            }
        }
    }

    /**
     * Recursively walks every component and caches its PSI element text.
     * Must be called inside a ReadAction.
     */
    private void cachePsiTextRecursively(MethodComponent component) {
        PsiElement el = component.getPsiElement();
        if (el != null && !psiTextCache.containsKey(el)) {
            try {
                String text = el.getText();
                if (text != null) {
                    psiTextCache.put(el, text);
                }
            } catch (Exception e) {
                // Ignore elements that can't provide text
            }
        }
        for (MethodComponent child : component.getChildren()) {
            cachePsiTextRecursively(child);
        }
    }


    private int measureComponents(List<MethodComponent> components, int startY) {
        int y = startY;
        for (MethodComponent comp : components) {
            y = measureComponent(comp, y);
            y += COMPONENT_GAP; // gap between sibling components
        }
        return y;
    }

    /**
     * Accurately measures the height a single component will consume when drawn,
     * mirroring the exact logic of each draw method so the root method box is sized correctly.
     * <p>
     * Block components (IF, TRY, CATCH, FINALLY, ELSE, ELSE-IF, METHOD_CALL, RETURN):
     * headerHeight(25) + gap(5) + children + trailing(10)
     * <p>
     * Loop: header(30) + children  [no trailing +10]
     * <p>
     * Leaf components:
     * SQL_QUERY:        35
     * THROW:            27  (22 + 5)
     * GENERIC/STATEMENT/ASSIGNMENT: 25 (20 + 5)
     */
    private int measureComponent(MethodComponent comp, int startY) {
        switch (comp.getType()) {
            // METHOD_CALL: header(25) + gap(5) + children + padding top(5) + trailing(10)
            case METHOD_CALL:
            case INTERNAL_METHOD_CALL: {
                int y = startY + 5 + 25 + 5; // top padding + header + gap
                if (comp.hasChildren()) {
                    y = measureComponents(comp.getChildren(), y);
                }
                return y + 10; // bottom padding
            }

            // Block components: header(25) + gap(5) + children, NO trailing
            case TRY_BLOCK:
            case CATCH_BLOCK:
            case FINALLY_BLOCK:
            case IF_CONDITION:
            case ELSE_IF_CONDITION:
            case ELSE_BLOCK:
            case RETURN: {
                int y = startY + 25 + 5; // header + gap
                if (comp.hasChildren()) {
                    y = measureComponents(comp.getChildren(), y);
                }
                return y; // no trailing
            }

            // Loop: header(30) + children, no trailing
            case FOR_LOOP:
            case WHILE_LOOP: {
                int y = startY + 30;
                if (comp.hasChildren()) {
                    y = measureComponents(comp.getChildren(), y);
                }
                return y;
            }

            // SQL leaf: 35px total
            case SQL_QUERY:
                return startY + 35;

            // Throw leaf: 22px box + 5px gap = 27px
            case THROW:
                return startY + 27;

            // Generic/Statement/Assignment leaf: 20px box + 5px gap = 25px
            case ASSIGNMENT:
            case STATEMENT:
            default:
                return startY + 25;
        }
    }


    /**
     * Caches the method code for tooltip display.
     * Also determines if the method should be hidden (simple getter/setter).
     * Must be called inside a ReadAction.
     */
    private void cacheMethodCode(MethodComponent component) {
        if (component.getPsiElement() instanceof PsiMethodCallExpression) {
            PsiMethodCallExpression call = (PsiMethodCallExpression) component.getPsiElement();
            try {
                PsiMethod method = call.resolveMethod();
                if (method != null) {
                    // Check if should be hidden
                    if (shouldHideMethod(method)) {
                        hiddenMethods.add(component.getPsiElement());
                    }

                    // Cache the resolved method's text keyed on the call-site element
                    // so getSourceSnippet can retrieve it without accessing PSI on EDT
                    if (method.getBody() != null) {
                        String code = method.getText();
                        if (code != null && !code.isEmpty() && code.length() < 2000) {
                            psiTextCache.put(component.getPsiElement(), code);
                        }
                    }
                }
            } catch (Exception e) {
                // Ignore
            }
        }
    }

    /**
     * Returns true only for trivially simple field accessors:
     *
     * Getter: method name starts with "get"/"is", has exactly 1 statement which is a
     *         return of a plain field reference (PsiReferenceExpression with no qualifier,
     *         or "this.field"). Method calls in the return expression disqualify it.
     *
     * Setter: method name starts with "set", has exactly 1 statement which is an
     *         assignment where the RHS is a plain parameter reference (no method call).
     *
     * This deliberately excludes delegation methods such as:
     *   String getName() { return service.getName(); }
     * which look like getters but contain an external call that must be shown.
     */
    private boolean isSimpleAccessor(PsiMethod method) {
        if (method == null || method.getBody() == null) {
            return false;
        }

        String name = method.getName();
        PsiCodeBlock body = method.getBody();
        PsiStatement[] statements = body.getStatements();

        if (statements.length != 1) return false;

        // Simple getter: getX() / isX() → return <fieldRef>  (no method calls)
        if ((name.startsWith("get") || name.startsWith("is"))
                && statements[0] instanceof PsiReturnStatement) {
            PsiReturnStatement ret = (PsiReturnStatement) statements[0];
            PsiExpression val = ret.getReturnValue();
            // Must be a plain reference (field or parameter) — not a method call
            if (val instanceof PsiReferenceExpression) {
                PsiExpression qualifier = ((PsiReferenceExpression) val).getQualifierExpression();
                // Allow bare "field" or "this.field" — reject anything with a method call qualifier
                return qualifier == null || qualifier instanceof PsiThisExpression;
            }
            return false;
        }

        // Simple setter: setX(v) → this.field = v  (RHS is a plain reference)
        if (name.startsWith("set") && statements[0] instanceof PsiExpressionStatement) {
            PsiExpression expr = ((PsiExpressionStatement) statements[0]).getExpression();
            if (expr instanceof PsiAssignmentExpression) {
                PsiExpression rhs = ((PsiAssignmentExpression) expr).getRExpression();
                // RHS must be a plain reference — not a method call
                return rhs instanceof PsiReferenceExpression;
            }
            return false;
        }

        return false;
    }

    /**
     * Checks if a method should be hidden from the diagram.
     *
     * Only truly trivial accessors are hidden:
     * - Simple getter: getX() / isX() with a single return-field statement
     * - Simple setter: setX(v) with a single field-assignment statement
     *
     * We deliberately do NOT hide methods just because they have ≤ 1 statement —
     * service delegation methods (e.g. return repo.findAll()) are single-statement
     * but must be shown as external calls in the diagram.
     */
    private boolean shouldHideMethod(PsiMethod method) {
        if (method == null) {
            return false;
        }

        // Only hide simple getters/setters — nothing else
        return isSimpleAccessor(method);
    }

    /**
     * Safely extracts class name from component without EDT violations.
     */
    private String extractClassNameSafe(MethodComponent component) {
        if (component.getPsiElement() instanceof PsiMethodCallExpression) {
            PsiMethodCallExpression call = (PsiMethodCallExpression) component.getPsiElement();
            try {
                PsiMethod method = call.resolveMethod();
                if (method != null) {
                    PsiClass containingClass = method.getContainingClass();
                    if (containingClass != null) {
                        String className = containingClass.getName();
                        // Don't show main class as separate
                        if (className != null && !className.equals(diagramData.getClassName())) {
                            return className;
                        }
                    }
                }
            } catch (Exception e) {
                // Ignore resolution errors
            }
        }
        return null;
    }

    private ComponentInfo getComponentInfoAt(Point point) {
        ComponentInfo best = null;
        long bestArea = Long.MAX_VALUE;
        for (Map.Entry<Rectangle, ComponentInfo> entry : componentBounds.entrySet()) {
            Rectangle r = entry.getKey();
            if (r.contains(point)) {
                long area = (long) r.width * r.height;
                if (area < bestArea) {
                    bestArea = area;
                    best = entry.getValue();
                }
            }
        }
        return best;
    }

    private void handleClick(Point point) {
        ComponentInfo info = getComponentInfoAt(point);
        if (info != null && info.psiElement != null) {
            navigateToElement(info.psiElement);
        }
    }

    private void navigateToElement(PsiElement element) {
        if (element instanceof Navigatable) {
            Navigatable navigatable = (Navigatable) element;
            if (navigatable.canNavigate()) {
                navigatable.navigate(true);
            }
        }
    }


    private PsiElement resolveExternalMethod(MethodComponent component) {
        PsiElement element = component.getPsiElement();
        if (element instanceof PsiMethodCallExpression) {
            PsiMethodCallExpression callExpr = (PsiMethodCallExpression) element;
            PsiMethod resolved = callExpr.resolveMethod();
            if (resolved != null) {
                return resolved; // definition in external class
            }
        }
        return element; // fallback: call site
    }


    private class DiagramCanvas extends JPanel {
        public DiagramCanvas() {
            setBackground(JBColor.WHITE);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g;
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            componentBounds.clear();
            currentY = TOP_MARGIN;

            if (!isAnalyzed) {
                g2d.drawString("Analyzing class structure...", 50, 50);
                return;
            }

            // Draw class boxes
            int classY = drawClassBoxes(g2d);
            currentY = classY + LIFELINE_START_OFFSET;

            int previousY = classY + CLASS_BOX_HEIGHT;

            // Draw each method for the main class
            for (MethodComponent method : diagramData.getMethods()) {
                currentY += 20;
                int methodStartY = currentY;

                // Draw lifeline segment only for the main class
                drawMainClassLifelineSegment(g2d, previousY, methodStartY);

                currentY = drawMethodSequence(g2d, method);
                previousY = currentY;
            }


            // Extend main class lifeline to bottom
            drawMainClassLifelineSegment(g2d, previousY, currentY + 50);

            // Draw continuous lifelines for external classes
            int diagramBottom = currentY + 50;

            drawExternalClassLifelines(g2d, classY + CLASS_BOX_HEIGHT, diagramBottom);

            // Now draw tooltips on top
            for (Runnable drawer : tooltipDrawers) {
                drawer.run();
            }
            tooltipDrawers.clear();

            setPreferredSize(new Dimension(
                    LEFT_MARGIN + classPositions.size() * (CLASS_BOX_WIDTH + HORIZONTAL_GAP) + 100,
                    currentY + 100
            ));
            revalidate();
        }


        private int drawClassBoxes(Graphics2D g2d) {
            int y = TOP_MARGIN;

            // Sort entries by their column index so boxes are drawn left→right in order
            List<Map.Entry<String, Integer>> sorted = new ArrayList<>(classPositions.entrySet());
            sorted.sort(Map.Entry.comparingByValue());

            for (Map.Entry<String, Integer> entry : sorted) {
                String key = entry.getKey();
                int colIndex = entry.getValue();
                int x = getClassX(colIndex);

                boolean isInternal = key.startsWith("<<") && key.endsWith(".internal>>");

                if (isInternal) {
                    // Internal boxes: light blue background, italic label "<<internal>>"
                    g2d.setColor(new Color(200, 230, 255));
                    g2d.fillRect(x, y, CLASS_BOX_WIDTH, CLASS_BOX_HEIGHT);
                    g2d.setColor(new Color(0, 80, 160));
                    g2d.drawRect(x, y, CLASS_BOX_WIDTH, CLASS_BOX_HEIGHT);
                    // Build friendly display: "<<ClassName.internal>>" → display as two lines
                    // Extract owner name from key "<<OwnerClass.internal>>"
                    String ownerName = key.substring(2, key.length() - ".internal>>".length());
                    g2d.setFont(new Font("Arial", Font.ITALIC, 10));
                    g2d.setColor(new Color(0, 80, 160));
                    // Top line: owner class name
                    FontMetrics fm = g2d.getFontMetrics();
                    String ownerLabel = truncate(ownerName, 18);
                    int ownerW = fm.stringWidth(ownerLabel);
                    g2d.drawString(ownerLabel, x + (CLASS_BOX_WIDTH - ownerW) / 2, y + 18);
                    // Bottom line: <<internal>>
                    String internalLabel = "<<internal>>";
                    int internalW = fm.stringWidth(internalLabel);
                    g2d.drawString(internalLabel, x + (CLASS_BOX_WIDTH - internalW) / 2, y + 34);
                } else {
                    // Regular class box: yellow background
                    g2d.setColor(new Color(255, 255, 200));
                    g2d.fillRect(x, y, CLASS_BOX_WIDTH, CLASS_BOX_HEIGHT);
                    g2d.setColor(Color.BLACK);
                    g2d.drawRect(x, y, CLASS_BOX_WIDTH, CLASS_BOX_HEIGHT);
                    g2d.setFont(new Font("Arial", Font.BOLD, 12));
                    drawCenteredText(g2d, key, x, y, CLASS_BOX_WIDTH, CLASS_BOX_HEIGHT);
                }
            }

            return y;
        }

        /**
         * Draws the entire sequence for a single method (entry point for each method in the class).
         *
         * <h3>Visual Flow:</h3>
         * <pre>
         * [MainClass]
         *      │  ← This execution box is drawn here
         *      ⚙ getUserById(int id)  ← Method label
         *      │
         *      ├─→ [Service]  ← Child components drawn recursively
         *      ├─→ [DAO]
         *      │
         * </pre>
         *
         * <h3>Algorithm:</h3>
         * <ol>
         *   <li>Draw execution box on main class lifeline (vertical bar showing method is active)</li>
         *   <li>Draw method name label next to the box</li>
         *   <li>Register the box in componentBounds for click detection</li>
         *   <li>Recursively draw all child components (method calls, if/else, loops, etc.)</li>
         *   <li>Return the final Y position for next method to start</li>
         * </ol>
         *
         * @param g2d    Graphics context
         * @param method The method component to draw (contains all sub-components as children)
         * @return The Y position after drawing this method (for next method to continue from)
         */
        private int drawMethodSequence(Graphics2D g2d, MethodComponent method) {
            int mainClassX = getClassCenterX(0);
            int startY = currentY;

            int methodBoxWidth = CLASS_BOX_WIDTH;
            int boxX = mainClassX - (methodBoxWidth / 2);

            // STEP 1: Measure children height (simulate without drawing)
            int childStartY = startY + 30;
            int tempY = childStartY;
            if (method.hasChildren()) {
                tempY = measureComponents(method.getChildren(), childStartY);
            }

            // STEP 2: Height = header(30) + children height + bottom padding(20)
            int boxHeight = (tempY - startY) + 20;

            // STEP 3: Draw parent background
            g2d.setColor(new Color(200, 230, 255));
            g2d.fillRect(boxX, startY, methodBoxWidth, boxHeight);

            // STEP 5: Draw parent border + label
            g2d.setColor(Color.BLACK);
            g2d.drawRect(boxX, startY, methodBoxWidth, boxHeight);
            g2d.setFont(new Font("Arial", Font.PLAIN, 11));
            String label = truncateToFit(g2d, "⚙ " + method.getName(), methodBoxWidth - 20);
            g2d.drawString(label, boxX + 10, startY + 20);

            // STEP 4: Draw children for real
            currentY = childStartY;
            if (method.hasChildren()) {
                currentY = drawComponents(g2d, method.getChildren(), 0, 1);
            }

            // STEP 6: Register clickable area
            Rectangle methodRect = new Rectangle(boxX, startY, methodBoxWidth, boxHeight);
            ComponentInfo info = new ComponentInfo(method.getName(), method.getPsiElement());
            componentBounds.put(methodRect, info);

            if (hoveredKey != null && hoveredKey.equals(info.getStableKey())) {
                drawHighlight(g2d, methodRect);
            }
            if (selectedKey != null && selectedKey.equals(info.getStableKey())) {
                drawHighlight(g2d, methodRect);
            }

            // STEP 7: Advance Y — start next method box 20px below the bottom of this box
            currentY = startY + boxHeight + 20;
            return currentY;
        }


        /**
         * Iterates through a list of components and draws each one.
         *
         * <h3>Purpose:</h3>
         * Simple iteration wrapper that maintains context (caller index, nest level).
         *
         * @param g2d         Graphics context
         * @param components  List of components to draw (siblings in the same scope)
         * @param callerIndex Which class column these components belong to (0=main, 1=first external, etc.)
         * @param nestLevel   How deep we are in nested structures (for indentation)
         * @return Final Y position after drawing all components
         */
        private int drawComponents(Graphics2D g2d, List<MethodComponent> components, int callerIndex, int nestLevel) {
            for (MethodComponent component : components) {
                currentY = drawComponent(g2d, component, callerIndex, nestLevel);
                currentY += COMPONENT_GAP; // gap between sibling components
            }
            return currentY;
        }

        /**
         * Main routing method - dispatches to specific drawing methods based on component type.
         *
         * <h3>Component Type Routing:</h3>
         * <table border="1">
         *   <tr><th>Type</th><th>Drawn As</th><th>Method Called</th></tr>
         *   <tr><td>METHOD_CALL</td><td>Arrow to external class OR inline box</td><td>drawMethodCall()</td></tr>
         *   <tr><td>TRY_CATCH</td><td>Yellow bracket with "TRY-CATCH" label</td><td>drawTryCatch()</td></tr>
         *   <tr><td>IF_CONDITION</td><td>Green bracket with "IF" label</td><td>drawIfCondition()</td></tr>
         *   <tr><td>ELSE_BLOCK</td><td>Light green bracket with "ELSE"</td><td>drawElseBlock()</td></tr>
         *   <tr><td>FOR/WHILE_LOOP</td><td>Red bracket with "LOOP"</td><td>drawLoop()</td></tr>
         *   <tr><td>SQL_QUERY</td><td>Orange box with SQL text</td><td>drawSqlQuery()</td></tr>
         *   <tr><td>RETURN</td><td>Blue box with return arrow</td><td>drawReturnStatement()</td></tr>
         *   <tr><td>Other</td><td>Gray generic box</td><td>drawGenericComponent()</td></tr>
         * </table>
         *
         * <h3>Indentation Logic:</h3>
         * <pre>
         * nestLevel 0: indent = 0px   (top-level statements)
         * nestLevel 1: indent = 20px  (inside IF/TRY/LOOP)
         * nestLevel 2: indent = 40px  (nested IF inside TRY)
         * etc.
         * </pre>
         *
         * @param g2d         Graphics context
         * @param component   The component to draw
         * @param callerIndex Which class column this belongs to
         * @param nestLevel   Nesting depth (0=top level, 1=inside IF, 2=inside IF inside TRY, etc.)
         * @return Updated Y position
         */
        private int drawComponent(Graphics2D g2d, MethodComponent component, int callerIndex, int nestLevel) {
            int indent = nestLevel * 20;

            switch (component.getType()) {
                case METHOD_CALL:
                case INTERNAL_METHOD_CALL:
                    return drawMethodCall(g2d, component, callerIndex, nestLevel, indent);
                // TRY/CATCH/FINALLY are siblings — each drawn with its own colour/label
                case TRY_BLOCK:
                    return drawTryBlock(g2d, component, callerIndex, nestLevel, indent);
                case CATCH_BLOCK:
                    return drawCatchBlock(g2d, component, callerIndex, nestLevel, indent);
                case FINALLY_BLOCK:
                    return drawFinallyBlock(g2d, component, callerIndex, nestLevel, indent);
                // IF / ELSE-IF / ELSE are siblings — all drawn at the same indent level
                case IF_CONDITION:
                    return drawIfCondition(g2d, component, callerIndex, nestLevel, indent);
                case ELSE_IF_CONDITION:
                    return drawElseIfCondition(g2d, component, callerIndex, nestLevel, indent);
                case ELSE_BLOCK:
                    return drawElseBlock(g2d, component, callerIndex, nestLevel, indent);
                case FOR_LOOP:
                case WHILE_LOOP:
                    return drawLoop(g2d, component, callerIndex, nestLevel, indent);
                case SQL_QUERY:
                    return drawSqlQuery(g2d, component, callerIndex, indent);
                case RETURN:
                    return drawReturnStatement(g2d, component, callerIndex, nestLevel, indent);
                case THROW:
                    return drawThrowStatement(g2d, component, callerIndex, indent);
                case ASSIGNMENT:
                case STATEMENT:
                default:
                    return drawGenericComponent(g2d, component, callerIndex, indent, nestLevel);
            }
        }

        /**
         * Draws a method call - either as arrow to external class OR as inline box.
         *
         * <h3>Decision Logic Flow:</h3>
         * <pre>
         * 1. Check if method is in hiddenMethods set (simple getter/setter)
         *    → YES: Skip drawing, but still process children
         *    → NO: Continue
         *
         * 2. Extract class name that owns this method
         *    Example: userService.getUserById() → className = "UserService"
         *
         * 3. Check if className is in classPositions (important external class)
         *    → YES: Draw as ARROW (Scenario A)
         *    → NO: Draw as INLINE BOX (Scenario B)
         * </pre>
         *
         * <h3>Scenario A: Arrow to External Class</h3>
         * <pre>
         * Used when calling important classes (Service, DAO, etc.)
         *
         * [MainClass]         [UserService]
         *      │─────────────────→  getUserById()
         *      │                    │
         *      │                    │ (execution box drawn here)
         * </pre>
         *
         * <h3>Scenario B: Inline Box</h3>
         * <pre>
         * Used for DTO methods, local methods, or non-important classes
         *
         * [MainClass]
         *      │
         *      → dto.getName()  ← Inline box with indent
         *      │
         * </pre>
         *
         * <h3>Why This Design?</h3>
         * <ul>
         *   <li><b>Readability:</b> Important interactions (Service calls) stand out as arrows</li>
         *   <li><b>Space Efficiency:</b> Minor calls don't clutter with extra columns</li>
         *   <li><b>Visual Hierarchy:</b> Main flow (arrows) vs details (inline boxes)</li>
         * </ul>
         *
         * @param g2d         Graphics context
         * @param component   The method call component
         * @param callerIndex Which class is making this call (column index)
         * @param indent      Horizontal indentation for nesting
         * @return Updated Y position
         */
        private int drawMethodCall(Graphics2D g2d, MethodComponent component,
                                   int callerIndex, int nestLevel, int indent) {
            boolean shouldHide = hiddenMethods.contains(component.getPsiElement());
            if (shouldHide) {
                if (component.hasChildren()) {
                    currentY = drawComponents(g2d, component.getChildren(), callerIndex, nestLevel);
                }
                return currentY;
            }

            // Resolve the target class name.
            // Priority: owningClass set at parse time (no EDT PSI access needed) → PSI fallback
            String calledClass = component.getOwningClass();
            if (calledClass == null || calledClass.equals(diagramData.getClassName())) {
                // owningClass not set or is the main class — try PSI resolution
                calledClass = extractClassNameSafe(component);
            }

            int targetIndex;
            if (component.getType() == MethodComponent.ComponentType.INTERNAL_METHOD_CALL) {
                // Each class gets its own internal box — look up by caller's class name
                String callerClassName = getClassNameByIndex(callerIndex);
                String internalKey = callerClassName != null
                        ? internalKeyFor(callerClassName)
                        : internalKeyFor(diagramData.getClassName());
                Integer internalIdx = classPositions.get(internalKey);
                targetIndex = (internalIdx != null) ? internalIdx : callerIndex;
            } else {
                // Use classPositions map (populated in ReadAction during pre-analysis)
                // calledClass must be in classPositions if pre-analysis registered it
                if (calledClass != null && classPositions.containsKey(calledClass)) {
                    targetIndex = classPositions.get(calledClass);
                } else {
                    // Last resort: scan classPositions for a key that ends with calledClass
                    // (handles edge cases where class name differs slightly)
                    targetIndex = callerIndex; // default: no arrow
                    if (calledClass != null) {
                        for (Map.Entry<String, Integer> entry : classPositions.entrySet()) {
                            if (!entry.getKey().startsWith("<<") &&
                                    entry.getKey().endsWith(calledClass)) {
                                targetIndex = entry.getValue();
                                break;
                            }
                        }
                    }
                }
            }

            int classX = getClassCenterX(callerIndex) - (CLASS_BOX_WIDTH / 2);
            int startY = currentY;

            int methodWidth = CLASS_BOX_WIDTH - indent;
            int boxX = classX + indent;
            int stripWidth = (int) (methodWidth * 0.2);
            int headerHeight = 25;
            int paddingTop = 5;
            int paddingBottom = 10;

            // --- First pass: calculate height (with top + bottom padding) ---
            int tempY = currentY + paddingTop + headerHeight + 5;
            if (component.hasChildren()) {
                // Reset nestLevel to 1 when measuring children for external classes
                // (matches the draw pass logic below)
                int measureNestLevel = (targetIndex != callerIndex) ? 1 : nestLevel + 1;
                tempY = simulateLayout(component.getChildren(), targetIndex, measureNestLevel, tempY);
            }
            int fullHeight = tempY - startY + paddingBottom;

            // --- Draw background strip ---
            g2d.setColor(new Color(255, 255, 255));
            g2d.fillRect(boxX, startY, stripWidth, fullHeight);
            g2d.setColor(Color.BLACK);
            g2d.drawRect(boxX, startY, stripWidth, fullHeight);

            // Draw header text
            g2d.setFont(new Font("Arial", Font.BOLD, 10));
            g2d.setColor(Color.BLACK);
            g2d.drawString("", boxX + 10, startY + paddingTop + 17);

            // Register clickable area — pass methodComponent for right-click expand
            Rectangle callRect = new Rectangle(boxX, startY, methodWidth, fullHeight);
            ComponentInfo info = new ComponentInfo(component.getName(), component.getPsiElement(), component);
            componentBounds.put(callRect, info);

            if (hoveredKey != null && hoveredKey.equals(info.getStableKey())) {
                drawHighlight(g2d, callRect);
                // Show tooltip with code
                String snippet = getSourceSnippet(component.getPsiElement());
                tooltipDrawers.add(() -> drawTooltip(g2d, callRect, snippet));
            }

            if (selectedKey != null && selectedKey.equals(info.getStableKey())) {
                drawHighlight(g2d, callRect);
            }

            // --- Draw arrow AFTER box ---
            if (targetIndex != callerIndex) {
                int toX = getClassCenterX(targetIndex);
                int arrowStartX = boxX + stripWidth; // right edge of call box
                int arrowY = startY + fullHeight / 2;

                g2d.setColor(new Color(142, 124, 195));  // Purple arrow
                g2d.setStroke(new BasicStroke(2));
                drawArrow(g2d, arrowStartX, arrowY, toX, arrowY);
                g2d.setStroke(new BasicStroke(1));

                // --- Draw external execution box on target lifeline ---
                // Use the same CLASS_BOX_WIDTH as child components so the box is never
                // narrower than its nested content.
                int execBoxWidth = CLASS_BOX_WIDTH;
                int execBoxHeight = fullHeight;
                int execBoxX = toX - execBoxWidth / 2;
                int execBoxY = startY;

                g2d.setColor(new Color(230, 230, 250)); // Lavender
                g2d.fillRect(execBoxX, execBoxY, execBoxWidth, execBoxHeight);
                g2d.setColor(Color.BLACK);
                g2d.drawRect(execBoxX, execBoxY, execBoxWidth, execBoxHeight);

                // Label with method name + expand indicator
                g2d.setFont(new Font("Arial", Font.PLAIN, 11));
                g2d.setColor(Color.BLACK);
                String expandIndicator = component.isExpanded() ? "▼ " : "▶ ";
                g2d.drawString(expandIndicator + component.getName(), execBoxX + 10, execBoxY + paddingTop + 17);

                // Register clickable area for external method — pass methodComponent
                Rectangle externalRect = new Rectangle(execBoxX, execBoxY, execBoxWidth, execBoxHeight);
                PsiElement externalElement = resolveExternalMethod(component);
                ComponentInfo extInfo = new ComponentInfo(component.getName(), externalElement, component);
                componentBounds.put(externalRect, extInfo);

                if (hoveredKey != null && hoveredKey.equals(extInfo.getStableKey())) {
                    drawHighlight(g2d, externalRect);
                    // Show tooltip with code
                    String snippet = getSourceSnippet(externalElement);
                    tooltipDrawers.add(() -> drawTooltip(g2d, externalRect, snippet));
                }

                if (selectedKey != null && selectedKey.equals(extInfo.getStableKey())) {
                    drawHighlight(g2d, externalRect);
                }
            }

            // --- Second pass: draw children (starting after top padding + header + gap) ---
            currentY = startY + paddingTop + headerHeight + 5;
            if (component.hasChildren()) {
                // When drawing inside an external class box, reset nestLevel to 1
                // so indentation starts fresh (same as main class children at nestLevel=1).
                // Without this, accumulated nestLevel from the caller's depth would
                // cause external children to be indented further than main class children.
                int childNestLevel = (targetIndex != callerIndex) ? 1 : nestLevel + 1;
                currentY = drawComponents(g2d, component.getChildren(), targetIndex, childNestLevel);
            }

            return currentY + paddingBottom;
        }


        /**
         * Draws the TRY {} block — teal/blue-green colour.
         * Same template as drawTryCatch but label="try" and colour differs.
         *
         * @param g2d         Graphics context
         * @param component   The TRY_BLOCK component (children = try body statements)
         * @param callerIndex Which class column
         * @param nestLevel   Current nesting depth
         * @param indent      Horizontal indentation
         * @return Updated Y position
         */
        private int drawTryBlock(Graphics2D g2d, MethodComponent component,
                                 int callerIndex, int nestLevel, int indent) {
            int classX = getClassCenterX(callerIndex) - (CLASS_BOX_WIDTH / 2);
            int startY = currentY;

            int methodWidth = CLASS_BOX_WIDTH - indent;
            int boxX = classX + indent;
            int stripWidth = (int) (methodWidth * 0.2);
            int headerHeight = 25;

            // --- First pass: calculate height ---
            int tempY = currentY + headerHeight + 5;
            if (component.hasChildren()) {
                tempY = simulateLayout(component.getChildren(), callerIndex, nestLevel + 1, tempY);
            }
            int fullHeight = tempY - startY;

            // --- Draw background strip (teal) ---
            g2d.setColor(new Color(0, 150, 136));   // Teal
            g2d.fillRect(boxX, startY, stripWidth, fullHeight);
            g2d.setColor(Color.BLACK);
            g2d.drawRect(boxX, startY, stripWidth, fullHeight);

            // Draw header text
            g2d.setFont(new Font("Arial", Font.BOLD, 10));
            g2d.setColor(Color.BLACK);
            g2d.drawString("TRY", boxX + 10, startY + 17);

            // Register clickable area
            Rectangle tryRect = new Rectangle(boxX, startY, methodWidth, fullHeight);
            ComponentInfo info = new ComponentInfo("try", component.getPsiElement());
            componentBounds.put(tryRect, info);

            // Highlight border if hovered/selected
            if (hoveredKey != null && hoveredKey.equals(info.getStableKey())) {
                drawHighlight(g2d, tryRect);
                // Show tooltip with code
                String snippet = getSourceSnippet(component.getPsiElement());
                tooltipDrawers.add(() -> drawTooltip(g2d, tryRect, snippet));
            }

            // Highlight border if hovered/selected
            if (selectedKey != null && selectedKey.equals(info.getStableKey())) {
                drawHighlight(g2d, tryRect);
            }

            // --- Second pass: actually draw children ---
            currentY = startY + headerHeight + 5;
            if (component.hasChildren()) {
                currentY = drawComponents(g2d, component.getChildren(), callerIndex, nestLevel + 1);
            }

            return currentY;
        }

        /**
         * Draws a CATCH () {} block — orange colour.
         * One method call per catch clause; label comes from component.getName() (e.g. "catch (IOException)").
         * Same template as drawTryCatch but label=component.getName() and colour=orange.
         *
         * @param g2d         Graphics context
         * @param component   The CATCH_BLOCK component (children = catch body statements)
         * @param callerIndex Which class column
         * @param nestLevel   Current nesting depth
         * @param indent      Horizontal indentation
         * @return Updated Y position
         */
        private int drawCatchBlock(Graphics2D g2d, MethodComponent component,
                                   int callerIndex, int nestLevel, int indent) {
            int classX = getClassCenterX(callerIndex) - (CLASS_BOX_WIDTH / 2);
            int startY = currentY;

            int methodWidth = CLASS_BOX_WIDTH - indent;
            int boxX = classX + indent;
            int stripWidth = (int) (methodWidth * 0.2);
            int headerHeight = 25;

            // --- First pass: calculate height ---
            int tempY = currentY + headerHeight + 5;
            if (component.hasChildren()) {
                tempY = simulateLayout(component.getChildren(), callerIndex, nestLevel + 1, tempY);
            }
            int fullHeight = tempY - startY;

            // --- Draw background strip (deep orange) ---
            g2d.setColor(new Color(230, 81, 0));    // Deep orange
            g2d.fillRect(boxX, startY, stripWidth, fullHeight);
            g2d.setColor(Color.BLACK);
            g2d.drawRect(boxX, startY, stripWidth, fullHeight);

            // Draw header text — use the component name which contains the exception type
            g2d.setFont(new Font("Arial", Font.BOLD, 10));
            g2d.setColor(Color.BLACK);
            g2d.drawString(truncate(component.getName(), 18), boxX + 10, startY + 17);

            // Register clickable area
            Rectangle catchRect = new Rectangle(boxX, startY, methodWidth, fullHeight);
            ComponentInfo info = new ComponentInfo(component.getName(), component.getPsiElement());
            componentBounds.put(catchRect, info);

            // Highlight border if hovered/selected
            if (hoveredKey != null && hoveredKey.equals(info.getStableKey())) {
                drawHighlight(g2d, catchRect);
                // Show tooltip with code
                String snippet = getSourceSnippet(component.getPsiElement());
                tooltipDrawers.add(() -> drawTooltip(g2d, catchRect, snippet));
            }

            // Highlight border if hovered/selected
            if (selectedKey != null && selectedKey.equals(info.getStableKey())) {
                drawHighlight(g2d, catchRect);
            }

            // --- Second pass: actually draw children ---
            currentY = startY + headerHeight + 5;
            if (component.hasChildren()) {
                currentY = drawComponents(g2d, component.getChildren(), callerIndex, nestLevel + 1);
            }

            return currentY;
        }

        /**
         * Draws the FINALLY {} block — purple colour.
         * Same template as drawTryCatch but label="finally" and colour=purple.
         *
         * @param g2d         Graphics context
         * @param component   The FINALLY_BLOCK component (children = finally body statements)
         * @param callerIndex Which class column
         * @param nestLevel   Current nesting depth
         * @param indent      Horizontal indentation
         * @return Updated Y position
         */
        private int drawFinallyBlock(Graphics2D g2d, MethodComponent component,
                                     int callerIndex, int nestLevel, int indent) {
            int classX = getClassCenterX(callerIndex) - (CLASS_BOX_WIDTH / 2);
            int startY = currentY;

            int methodWidth = CLASS_BOX_WIDTH - indent;
            int boxX = classX + indent;
            int stripWidth = (int) (methodWidth * 0.2);
            int headerHeight = 25;

            // --- First pass: calculate height ---
            int tempY = currentY + headerHeight + 5;
            if (component.hasChildren()) {
                tempY = simulateLayout(component.getChildren(), callerIndex, nestLevel + 1, tempY);
            }
            int fullHeight = tempY - startY;

            // --- Draw background strip (purple) ---
            g2d.setColor(new Color(106, 27, 154));  // Purple
            g2d.fillRect(boxX, startY, stripWidth, fullHeight);
            g2d.setColor(Color.BLACK);
            g2d.drawRect(boxX, startY, stripWidth, fullHeight);

            // Draw header text
            g2d.setFont(new Font("Arial", Font.BOLD, 10));
            g2d.setColor(Color.BLACK);
            g2d.drawString("FINALLY", boxX + 10, startY + 17);

            // Register clickable area
            Rectangle finallyRect = new Rectangle(boxX, startY, methodWidth, fullHeight);
            ComponentInfo info = new ComponentInfo("finally", component.getPsiElement());
            componentBounds.put(finallyRect, info);

            // Highlight border if hovered/selected
            if (hoveredKey != null && hoveredKey.equals(info.getStableKey())) {
                drawHighlight(g2d, finallyRect);
                // Show tooltip with code
                String snippet = getSourceSnippet(component.getPsiElement());
                tooltipDrawers.add(() -> drawTooltip(g2d, finallyRect, snippet));
            }

            // Highlight border if hovered/selected
            if (selectedKey != null && selectedKey.equals(info.getStableKey())) {
                drawHighlight(g2d, finallyRect);
            }

            // --- Second pass: actually draw children ---
            currentY = startY + headerHeight + 5;
            if (component.hasChildren()) {
                currentY = drawComponents(g2d, component.getChildren(), callerIndex, nestLevel + 1);
            }

            return currentY;
        }

        /**
         * Draws an ELSE-IF block — dark green colour, same level as IF (sibling, not nested).
         * Same template as drawIfCondition but label=component.getName() and colour=dark green.
         *
         * @param g2d         Graphics context
         * @param component   The ELSE_IF_CONDITION component (children = else-if body)
         * @param callerIndex Which class column
         * @param nestLevel   Current nesting depth
         * @param indent      Horizontal indentation
         * @return Updated Y position
         */
        private int drawElseIfCondition(Graphics2D g2d, MethodComponent component,
                                        int callerIndex, int nestLevel, int indent) {
            int classX = getClassCenterX(callerIndex) - (CLASS_BOX_WIDTH / 2);
            int startY = currentY;

            int methodWidth = CLASS_BOX_WIDTH - indent;
            int boxX = classX + indent;
            int stripWidth = (int) (methodWidth * 0.2);
            int headerHeight = 25;

            // --- First pass: calculate height ---
            int tempY = currentY + headerHeight + 5;
            if (component.hasChildren()) {
                tempY = simulateLayout(component.getChildren(), callerIndex, nestLevel + 1, tempY);
            }
            int fullHeight = tempY - startY;

            // --- Draw background strip (dark green) ---
            g2d.setColor(new Color(27, 94, 32));    // Dark green (different from IF's green)
            g2d.fillRect(boxX, startY, stripWidth, fullHeight);
            g2d.setColor(Color.BLACK);
            g2d.drawRect(boxX, startY, stripWidth, fullHeight);

            // Draw header text — use component name which contains the condition
            g2d.setFont(new Font("Arial", Font.BOLD, 10));
            g2d.setColor(Color.BLACK);
            g2d.drawString(truncate(component.getName(), 18), boxX + 10, startY + 17);

            // Register clickable area
            Rectangle elseIfRect = new Rectangle(boxX, startY, methodWidth, fullHeight);
            ComponentInfo info = new ComponentInfo(component.getName(), component.getPsiElement());
            componentBounds.put(elseIfRect, info);

            // Highlight border if hovered/selected
            if (hoveredKey != null && hoveredKey.equals(info.getStableKey())) {
                drawHighlight(g2d, elseIfRect);
                // Show tooltip with code
                String snippet = getSourceSnippet(component.getPsiElement());
                tooltipDrawers.add(() -> drawTooltip(g2d, elseIfRect, snippet));
            }

            // Highlight border if hovered/selected
            if (selectedKey != null && selectedKey.equals(info.getStableKey())) {
                drawHighlight(g2d, elseIfRect);
            }

            // --- Second pass: actually draw children ---
            currentY = startY + headerHeight + 5;
            if (component.hasChildren()) {
                currentY = drawComponents(g2d, component.getChildren(), callerIndex, nestLevel + 1);
            }

            return currentY;
        }

        /**
         * Draws a THROW statement — dark red colour, leaf node (no children).
         * Unlike block components, throw has no child block so no simulateLayout pass needed.
         *
         * @param g2d         Graphics context
         * @param component   The THROW component (name = "throw SomeException")
         * @param callerIndex Which class column
         * @param indent      Horizontal indentation
         * @return Updated Y position
         */
        private int drawThrowStatement(Graphics2D g2d, MethodComponent component, int callerIndex, int indent) {
            int classX = getClassCenterX(callerIndex) - (CLASS_BOX_WIDTH / 2);
            int boxWidth = CLASS_BOX_WIDTH - indent - 20;
            int boxHeight = 22;

            // Dark red background — signals exception / error path
            g2d.setColor(new Color(183, 28, 28));   // Dark red
            g2d.fillRect(classX + 10 + indent, currentY, boxWidth, boxHeight);
            g2d.setColor(Color.BLACK);
            g2d.drawRect(classX + 10 + indent, currentY, boxWidth, boxHeight);

            // Draw label — "⚡ throw SomeException"
            g2d.setFont(new Font("Arial", Font.BOLD, 10));
            g2d.setColor(Color.WHITE);
            g2d.drawString("\u26a1 " + truncate(component.getName(), 22), classX + 15 + indent, currentY + 15);

            // Register clickable area
            Rectangle throwRect = new Rectangle(classX + 10 + indent, currentY, boxWidth, boxHeight);
            ComponentInfo info = new ComponentInfo(component.getName(), component.getPsiElement());
            componentBounds.put(throwRect, info);

            // Highlight border if hovered/selected
            if (hoveredKey != null && hoveredKey.equals(info.getStableKey())) {
                drawHighlight(g2d, throwRect);

                // Show tooltip with code
                String snippet = getSourceSnippet(component.getPsiElement());
                tooltipDrawers.add(() -> drawTooltip(g2d, throwRect, snippet));
            }

            // Highlight border if hovered/selected
            if (selectedKey != null && selectedKey.equals(info.getStableKey())) {
                drawHighlight(g2d, throwRect);

            }

            currentY += boxHeight + 5;
            return currentY;
        }

        /**
         * Simulates layout of a list of components to calculate final Y position
         * without actually drawing them.
         *
         * @param children    list of child components
         * @param callerIndex index of the caller class
         * @param nestLevel   current nesting level
         * @param startY      starting Y position
         * @return final Y position after laying out children
         */
        private int simulateLayout(List<MethodComponent> children,
                                   int callerIndex,
                                   int nestLevel,
                                   int startY) {
            // Delegate to the accurate outer measureComponents so block heights
            // match exactly what the draw methods will actually produce.
            return measureComponents(children, startY);
        }


        private void drawHighlight(Graphics2D g2d, Rectangle bounds) {
            Stroke oldStroke = g2d.getStroke();
            g2d.setColor(Color.BLUE);
            float[] dashPattern = {6, 3};
            g2d.setStroke(new BasicStroke(2, BasicStroke.CAP_BUTT,
                    BasicStroke.JOIN_BEVEL, 0, dashPattern, 0));
            g2d.drawRect(bounds.x, bounds.y, bounds.width, bounds.height);
            g2d.setStroke(oldStroke);

        }

        private String getSourceSnippet(PsiElement element) {
            if (element == null) return "";
            // Use pre-cached text — never call getText() on the EDT (threading violation)
            return psiTextCache.getOrDefault(element, "");
        }


        private void drawTooltip(Graphics2D g2d, Rectangle bounds, String code) {
            if (code == null || code.isEmpty()) return;

            Font font = new Font("Arial", Font.PLAIN, 9);
            g2d.setFont(font);
            FontMetrics fm = g2d.getFontMetrics(font);

            // Split into lines
            String[] lines = code.split("\n");
            int lineHeight = fm.getHeight();
            int tooltipWidth = Arrays.stream(lines)
                    .mapToInt(fm::stringWidth)
                    .max()
                    .orElse(100) + 10;
            int tooltipHeight = lineHeight * lines.length + 10;

            // Position tooltip near component
            int tooltipX = bounds.x + bounds.width + 10;
            int tooltipY = bounds.y;

            // Background
            g2d.setColor(new Color(255, 255, 225));
            g2d.fillRoundRect(tooltipX, tooltipY, tooltipWidth, tooltipHeight, 8, 8);
            g2d.setColor(Color.BLACK);
            g2d.drawRoundRect(tooltipX, tooltipY, tooltipWidth, tooltipHeight, 8, 8);

            // Draw each line
            int textY = tooltipY + fm.getAscent() + 5;
            for (String line : lines) {
                g2d.drawString(line, tooltipX + 5, textY);
                textY += lineHeight;
            }
        }


        /**
         * Draws an if-condition block as a green bracket with nested children.
         *
         * <h3>Visual Output:</h3>
         * <pre>
         * │ [IF]          ← Green header with condition text
         * ├── then-child1 ← Then-branch children at nestLevel+1
         * ├── then-child2
         * │               ← Green vertical bracket
         * │ [ELSE]        ← If there is an else branch (drawn separately)
         * ├── else-child1
         * │               ← Different green bracket for else
         * </pre>
         *
         * <h3>Note on Else:</h3>
         * The ELSE_BLOCK is a separate child in the parent's children list.
         * JavaParserService adds it as a sibling, not as a child of IF.
         * So when this IF is done, the parent loop naturally draws the ELSE next.
         *
         * @param g2d         Graphics context
         * @param component   The IF_CONDITION component (children = then-branch statements)
         * @param callerIndex Which class column
         * @param nestLevel   Current nesting depth
         * @param indent      Horizontal indentation
         * @return Updated Y position
         */
        private int drawIfCondition(Graphics2D g2d, MethodComponent component,
                                    int callerIndex, int nestLevel, int indent) {
            int classX = getClassCenterX(callerIndex) - (CLASS_BOX_WIDTH / 2);
            int startY = currentY;

            int methodWidth = CLASS_BOX_WIDTH - indent;
            int boxX = classX + indent;
            int stripWidth = (int) (methodWidth * 0.2);
            int headerHeight = 25;

            // --- First pass: calculate height ---
            int tempY = currentY + headerHeight + 5;
            if (component.hasChildren()) {
                // simulate layout: just advance tempY without drawing
                tempY = simulateLayout(component.getChildren(), callerIndex, nestLevel + 1, tempY);
            }
            int fullHeight = tempY - startY;

            // --- Draw background strip ---
            g2d.setColor(new Color(66, 124, 50));
            g2d.fillRect(boxX, startY, stripWidth, fullHeight);
            g2d.setColor(Color.BLACK);
            g2d.drawRect(boxX, startY, stripWidth, fullHeight);

            // Draw header text
            g2d.setFont(new Font("Arial", Font.BOLD, 10));
            g2d.setColor(Color.BLACK);
            g2d.drawString("IF", boxX + 10, startY + 17);

            // Register clickable area
            Rectangle ifRect = new Rectangle(boxX, startY, methodWidth, fullHeight);
            ComponentInfo info = new ComponentInfo("if", component.getPsiElement());
            componentBounds.put(ifRect, info);

            // Highlight border if hovered/selected
            if (hoveredKey != null && hoveredKey.equals(info.getStableKey())) {
                drawHighlight(g2d, ifRect);
                // Show tooltip with code
                String snippet = getSourceSnippet(component.getPsiElement());
                tooltipDrawers.add(() -> drawTooltip(g2d, ifRect, snippet));
            }

            // Highlight border if hovered/selected
            if (selectedKey != null && selectedKey.equals(info.getStableKey())) {
                drawHighlight(g2d, ifRect);
            }

            // --- Second pass: actually draw children ---
            currentY = startY + headerHeight + 5;
            if (component.hasChildren()) {
                currentY = drawComponents(g2d, component.getChildren(), callerIndex, nestLevel + 1);
            }

            return currentY; // No trailing padding
        }


        /**
         * Draws a loop block (for/foreach/while) as a red bracket with nested children.
         *
         * <h3>Visual Output:</h3>
         * <pre>
         * │ [LOOP]        ← Red header label
         * ├── loop-child1 ← Loop body children at nestLevel+1
         * ├── loop-child2
         * │               ← Red vertical bracket
         * </pre>
         *
         * @param g2d         Graphics context
         * @param component   The FOR_LOOP or WHILE_LOOP component (children = loop body)
         * @param callerIndex Which class column
         * @param nestLevel   Current nesting depth
         * @param indent      Horizontal indentation
         * @return Updated Y position
         */
        private int drawLoop(Graphics2D g2d, MethodComponent component, int callerIndex, int nestLevel, int indent) {
            boolean shouldHide = hiddenMethods.contains(component.getPsiElement());
            if (shouldHide) {
                if (component.hasChildren()) {
                    currentY = drawComponents(g2d, component.getChildren(), callerIndex, nestLevel);
                }
                return currentY;
            }

            String calledClass = extractClassNameSafe(component);
            int targetIndex = (calledClass != null && classPositions.containsKey(calledClass))
                    ? classPositions.get(calledClass)
                    : callerIndex;

            int classX = getClassCenterX(callerIndex) - (CLASS_BOX_WIDTH / 2);
            int startY = currentY;

            int methodWidth = CLASS_BOX_WIDTH - indent;
            int boxX = classX + indent;
            int stripWidth = (int) (methodWidth * 0.2);
            int headerHeight = 25;

            // --- First pass: calculate height ---
            int tempY = currentY + headerHeight + 5;
            if (component.hasChildren()) {
                tempY = simulateLayout(component.getChildren(), targetIndex, nestLevel + 1, tempY);
            }
            int fullHeight = tempY - startY;

            // --- Draw background strip (teal) ---
            g2d.setColor(new Color(0, 150, 136));   // Teal
            g2d.fillRect(boxX, startY, stripWidth, fullHeight);
            g2d.setColor(Color.BLACK);
            g2d.drawRect(boxX, startY, stripWidth, fullHeight);

            // Draw header text
            g2d.setFont(new Font("Arial", Font.BOLD, 10));
            g2d.setColor(Color.BLACK);
            g2d.drawString("", boxX + 10, startY + 17);

            // Register clickable area
            Rectangle loopRect = new Rectangle(boxX, startY, methodWidth, fullHeight);
            ComponentInfo info = new ComponentInfo(component.getName(), component.getPsiElement());
            componentBounds.put(loopRect, info);

            if (hoveredKey != null && hoveredKey.equals(info.getStableKey())) {
                drawHighlight(g2d, loopRect);
                // Show tooltip with code
                String snippet = getSourceSnippet(component.getPsiElement());
                tooltipDrawers.add(() -> drawTooltip(g2d, loopRect, snippet));
            }

            if (selectedKey != null && selectedKey.equals(info.getStableKey())) {
                drawHighlight(g2d, loopRect);
            }

            // --- Second pass: draw children ---
            currentY = startY + headerHeight + 5;
            if (component.hasChildren()) {
                currentY = drawComponents(g2d, component.getChildren(), targetIndex, nestLevel + 1);
            }

            return currentY; // No trailing padding
        }

        /**
         * Draws a SQL query detection block as an orange monospaced box.
         *
         * <h3>How SQL is Detected:</h3>
         * In JavaParserService.analyzeMethodCall(), when a method argument contains
         * a string literal matching the SQL regex pattern (SELECT, INSERT, UPDATE, etc.),
         * the component type is set to SQL_QUERY and metadata is set to the SQL text.
         *
         * <h3>Visual Output:</h3>
         * <pre>
         * [SQL: SELECT * FROM users WHERE...]   ← Orange box, monospaced font, truncated
         * </pre>
         *
         * <h3>How to Extend:</h3>
         * To add more SQL patterns, update SQL_PATTERN in JavaParserService.
         * The metadata field holds the raw SQL for full display if needed.
         *
         * @param g2d         Graphics context
         * @param component   The SQL_QUERY component (metadata = full SQL text)
         * @param callerIndex Which class column
         * @param indent      Horizontal indentation
         * @return Updated Y position
         */
        private int drawSqlQuery(Graphics2D g2d, MethodComponent component, int callerIndex, int indent) {
            int classX = getClassCenterX(callerIndex) - (CLASS_BOX_WIDTH / 2);

            // Draw SQL block - orange background, white text, monospaced font for code look
            g2d.setColor(new Color(255, 138, 0));   // Orange
            g2d.fillRect(classX + 10 + indent, currentY, 250, 30);
            g2d.setColor(Color.WHITE);
            g2d.drawRect(classX + 10 + indent, currentY, 250, 30);

            // Use monospaced font to look like code
            g2d.setFont(new Font("Monospaced", Font.BOLD, 10));
            // component.getMetadata() contains the actual SQL string
            g2d.drawString("SQL: " + truncate(component.getMetadata(), 30),
                    classX + 15 + indent, currentY + 20);

            // Register click area for navigation to the query in source
            Rectangle sqlRect = new Rectangle(classX + 10 + indent, currentY, 250, 30);
            ComponentInfo info = new ComponentInfo(component.getName(), component.getPsiElement());
            componentBounds.put(sqlRect, info);

            if (hoveredKey != null && hoveredKey.equals(info.getStableKey())) {
                drawHighlight(g2d, sqlRect);
            }
            if (selectedKey != null && selectedKey.equals(info.getStableKey())) {
                drawHighlight(g2d, sqlRect);
            }


            currentY += 35; // SQL blocks are slightly taller (30 height + 5 gap)
            return currentY;
        }

        /**
         * Draws a generic component (assignment, variable declaration, or unrecognized statement).
         *
         * <h3>Used For:</h3>
         * <ul>
         *   <li>ASSIGNMENT: "result = service.call()"</li>
         *   <li>STATEMENT: Any unrecognized statement</li>
         *   <li>THROW: "throw new Exception(...)"</li>
         * </ul>
         *
         * <h3>Visual Output:</h3>
         * <pre>
         * [variable = value or expression text]  ← Light gray box
         * </pre>
         *
         * <h3>Why This is a Fallback:</h3>
         * The switch statement in drawComponent() routes known types to specialized methods.
         * Unknown types fall through to this method for basic rendering.
         *
         * @param g2d         Graphics context
         * @param component   The generic component
         * @param callerIndex Which class column
         * @param indent      Horizontal indentation
         * @param nestLevel   Current nesting depth (for child indentation)
         * @return Updated Y position
         */
        private int drawGenericComponent(Graphics2D g2d, MethodComponent component,
                                         int callerIndex, int indent, int nestLevel) {
            // Get left edge of parent method box
            int parentBoxX = getClassCenterX(callerIndex) - (CLASS_BOX_WIDTH / 2);

            // Start child box at left side + padding + nesting indent
            int x = parentBoxX + 10 + indent + nestLevel * 20;
            int boxWidth = CLASS_BOX_WIDTH - 20 - indent; // keep inside parent box
            int boxHeight = 20;

            // Draw background
            g2d.setColor(Color.LIGHT_GRAY);
            g2d.fillRect(x, currentY, boxWidth, boxHeight);
            g2d.setColor(Color.BLACK);
            g2d.drawRect(x, currentY, boxWidth, boxHeight);

            // Draw label with truncation
            g2d.setFont(new Font("Arial", Font.PLAIN, 10));
            String label = truncateToFit(g2d, component.getName(), boxWidth - 10);
            g2d.drawString(label, x + 5, currentY + 14);

            // Register click area
            Rectangle genericRect = new Rectangle(x, currentY, boxWidth, boxHeight);
            ComponentInfo info = new ComponentInfo(component.getName(), component.getPsiElement());
            componentBounds.put(genericRect, info);

            if (hoveredKey != null && hoveredKey.equals(info.getStableKey())) {
                drawHighlight(g2d, genericRect);
                // Show tooltip with code
                String snippet = getSourceSnippet(component.getPsiElement());
                tooltipDrawers.add(() -> drawTooltip(g2d, genericRect, snippet));
            }
            if (selectedKey != null && selectedKey.equals(info.getStableKey())) {
                drawHighlight(g2d, genericRect);
            }


            currentY += boxHeight + 5;

            // Draw children indented further
            if (component.hasChildren()) {
                currentY = drawComponents(g2d, component.getChildren(), callerIndex, nestLevel + 1);
            }

            return currentY;
        }


        /**
         * Draws an else block as a lighter green bracket with nested children.
         *
         * <h3>How Else is Structured:</h3>
         * In JavaParserService.analyzeIfStatement(), when an else branch exists,
         * it creates an ELSE_BLOCK component and adds it as a CHILD of the IF component.
         * The IF children are: [then-statements...] + [ELSE_BLOCK]
         * So ELSE is naturally rendered after the IF's then-children.
         *
         * <h3>Visual Output:</h3>
         * <pre>
         * │ [ELSE]        ← Lighter green header
         * ├── else-child1 ← Else body children at nestLevel+1
         * │               ← Lighter green vertical bracket
         * </pre>
         *
         * @param g2d         Graphics context
         * @param component   The ELSE_BLOCK component (children = else body statements)
         * @param callerIndex Which class column
         * @param nestLevel   Current nesting depth
         * @param indent      Horizontal indentation
         * @return Updated Y position
         */
        private int drawElseBlock(Graphics2D g2d, MethodComponent component, int callerIndex, int nestLevel, int indent) {
            int classX = getClassCenterX(callerIndex) - (CLASS_BOX_WIDTH / 2);
            int startY = currentY;

            int methodWidth = CLASS_BOX_WIDTH - indent;
            int boxX = classX + indent;
            int stripWidth = (int) (methodWidth * 0.2);
            int headerHeight = 25;

            // --- First pass: calculate height ---
            int tempY = currentY + headerHeight + 5;
            if (component.hasChildren()) {
                // simulate layout: just advance tempY without drawing
                tempY = simulateLayout(component.getChildren(), callerIndex, nestLevel + 1, tempY);
            }
            int fullHeight = tempY - startY;

            // --- Draw background strip ---
            g2d.setColor(new Color(62, 158, 161));
            g2d.fillRect(boxX, startY, stripWidth, fullHeight);
            g2d.setColor(Color.BLACK);
            g2d.drawRect(boxX, startY, stripWidth, fullHeight);

            // Draw header text
            g2d.setFont(new Font("Arial", Font.BOLD, 10));
            g2d.setColor(Color.BLACK);
            g2d.drawString("ELSE", boxX + 10, startY + 17);

            // Register clickable area
            Rectangle elseRect = new Rectangle(boxX, startY, methodWidth, fullHeight);
            ComponentInfo info = new ComponentInfo("else", component.getPsiElement());
            componentBounds.put(elseRect, info);

            // Highlight border if hovered/selected
            if (hoveredKey != null && hoveredKey.equals(info.getStableKey())) {
                drawHighlight(g2d, elseRect);
                // Show tooltip with code
                String snippet = getSourceSnippet(component.getPsiElement());
                tooltipDrawers.add(() -> drawTooltip(g2d, elseRect, snippet));
            }

            // Highlight border if hovered/selected
            if (selectedKey != null && selectedKey.equals(info.getStableKey())) {
                drawHighlight(g2d, elseRect);
            }

            // --- Second pass: actually draw children ---
            currentY = startY + headerHeight + 5;
            if (component.hasChildren()) {
                currentY = drawComponents(g2d, component.getChildren(), callerIndex, nestLevel + 1);
            }

            return currentY; // No trailing padding
        }

        /**
         * Draws a return statement as a blue box with return arrow icon.
         *
         * <h3>Visual Output:</h3>
         * <pre>
         * [⏎ return someValue]   ← Blue box, return arrow icon prefix
         * </pre>
         *
         * <h3>Note:</h3>
         * Return statements are leaf nodes - they have no children in the component tree
         * because nothing can come after a return in the same scope.
         *
         * @param g2d         Graphics context
         * @param component   The RETURN component (name = "return someValue")
         * @param callerIndex Which class column
         * @param indent      Horizontal indentation
         * @return Updated Y position
         */
        private int drawReturnStatement(Graphics2D g2d, MethodComponent component, int callerIndex, int nestLevel, int indent) {
            int classX = getClassCenterX(callerIndex) - (CLASS_BOX_WIDTH / 2);
            int startY = currentY;

            int methodWidth = CLASS_BOX_WIDTH - indent;
            int boxX = classX + indent;
            int stripWidth = (int) (methodWidth * 0.2);
            int headerHeight = 25;

            // --- First pass: calculate height ---
            int tempY = currentY + headerHeight + 5;
            if (component.hasChildren()) {
                tempY = simulateLayout(component.getChildren(), callerIndex, nestLevel + 1, tempY);
            }
            int fullHeight = tempY - startY;

            // --- Draw background strip (teal) ---
            g2d.setColor(new Color(0, 150, 136));   // Teal
            g2d.fillRect(boxX, startY, stripWidth, fullHeight);
            g2d.setColor(Color.BLACK);
            g2d.drawRect(boxX, startY, stripWidth, fullHeight);

            // Draw header text
            g2d.setFont(new Font("Arial", Font.BOLD, 10));
            g2d.setColor(Color.BLACK);
            g2d.drawString("RETURN", boxX + 10, startY + 17);

            // Register clickable area
            Rectangle returnReact = new Rectangle(boxX, startY, methodWidth, fullHeight);
            ComponentInfo info = new ComponentInfo("return", component.getPsiElement());
            componentBounds.put(returnReact, info);

            // Highlight border if hovered/selected
            if (hoveredKey != null && hoveredKey.equals(info.getStableKey())) {
                drawHighlight(g2d, returnReact);
                // Show tooltip with code
                String snippet = getSourceSnippet(component.getPsiElement());
                tooltipDrawers.add(() -> drawTooltip(g2d, returnReact, snippet));
            }

            // Highlight border if hovered/selected
            if (selectedKey != null && selectedKey.equals(info.getStableKey())) {
                drawHighlight(g2d, returnReact);
            }

            // --- Second pass: actually draw children ---
            currentY = startY + headerHeight + 5;
            if (component.hasChildren()) {
                currentY = drawComponents(g2d, component.getChildren(), callerIndex, nestLevel + 1);
            }

            return currentY; // No trailing padding
        }

        /**
         * Draws a directed arrow between two points with a filled arrowhead.
         *
         * <h3>Math Explanation:</h3>
         * <pre>
         * (x1,y1) ──────────────────→ (x2,y2)
         *                           ╱
         *                         ╱  ← Two arrowhead lines at +/- 30 degrees
         *                       ╱      from the arrow direction
         * </pre>
         * Uses trigonometry:
         * - angle = atan2(dy, dx)   → direction of the arrow
         * - x3/y3 = endpoint - arrowSize * cos/sin(angle - PI/6)  → left wing
         * - x4/y4 = endpoint - arrowSize * cos/sin(angle + PI/6)  → right wing
         * - fillPolygon with 3 points forms a solid triangle arrowhead
         *
         * @param g2d Graphics context
         * @param x1  Start X
         * @param y1  Start Y
         * @param x2  End X (arrowhead tip)
         * @param y2  End Y (arrowhead tip)
         */
        private void drawArrow(Graphics2D g2d, int x1, int y1, int x2, int y2) {
            // Draw the shaft of the arrow
            g2d.drawLine(x1, y1, x2, y2);

            // Calculate direction angle of the arrow
            double angle = Math.atan2(y2 - y1, x2 - x1);
            int arrowSize = 8; // Length of arrowhead wings in pixels

            // Calculate left wing of arrowhead (angle - 30 degrees)
            int x3 = (int) (x2 - arrowSize * Math.cos(angle - Math.PI / 6));
            int y3 = (int) (y2 - arrowSize * Math.sin(angle - Math.PI / 6));

            // Calculate right wing of arrowhead (angle + 30 degrees)
            int x4 = (int) (x2 - arrowSize * Math.cos(angle + Math.PI / 6));
            int y4 = (int) (y2 - arrowSize * Math.sin(angle + Math.PI / 6));

            // Draw solid filled triangle arrowhead (tip + two wings)
            g2d.fillPolygon(new int[]{x2, x3, x4}, new int[]{y2, y3, y4}, 3);
        }

        /**
         * Calculates the X position of the LEFT edge of a class box.
         *
         * <h3>Formula:</h3>
         * <pre>
         * x = LEFT_MARGIN + (index * (CLASS_BOX_WIDTH + HORIZONTAL_GAP))
         *
         * index=0: x = 40
         * index=1: x = 40 + (160 + 150) = 350
         * index=2: x = 40 + (160 + 150)*2 = 660
         * </pre>
         *
         * @param index Column index (0=main class, 1=first external, etc.)
         * @return X pixel position of left edge of the class box
         */
        private int getClassX(int index) {
            return LEFT_MARGIN + index * (CLASS_BOX_WIDTH + HORIZONTAL_GAP);
        }

        /**
         * Reverse-looks up the class name for a given column index.
         * Used to find the owner class name from a callerIndex so we can
         * compute the correct per-class internal box key.
         *
         * @param index Column index to look up
         * @return Class name, or null if not found
         */
        private String getClassNameByIndex(int index) {
            for (Map.Entry<String, Integer> entry : classPositions.entrySet()) {
                if (entry.getValue() == index) {
                    String key = entry.getKey();
                    // Skip internal box keys themselves — we want the real class name
                    if (!key.startsWith("<<")) return key;
                }
            }
            return null;
        }

        private void drawMainClassLifelineSegment(Graphics2D g2d, int startY, int endY) {
            g2d.setColor(Color.GRAY);
            float[] dashPattern = {5, 5};
            Stroke dashed = new BasicStroke(1, BasicStroke.CAP_BUTT,
                    BasicStroke.JOIN_BEVEL, 0, dashPattern, 0);

            Stroke oldStroke = g2d.getStroke();
            g2d.setStroke(dashed);

            // Only draw for the main class (index 0)
            int centerX = getClassCenterX(0);
            g2d.drawLine(centerX, startY, centerX, endY);

            g2d.setStroke(oldStroke);
        }

        private void drawExternalClassLifelines(Graphics2D g2d, int startY, int endY) {
            g2d.setColor(Color.GRAY);
            float[] dashPattern = {5, 5};
            Stroke dashed = new BasicStroke(1, BasicStroke.CAP_BUTT,
                    BasicStroke.JOIN_BEVEL, 0, dashPattern, 0);

            Stroke oldStroke = g2d.getStroke();
            g2d.setStroke(dashed);

            // Draw for all classes except the main one
            for (Map.Entry<String, Integer> entry : classPositions.entrySet()) {
                int index = entry.getValue();
                if (index == 0) continue; // skip main class
                int centerX = getClassCenterX(index);
                g2d.drawLine(centerX, startY, centerX, endY);
            }


            g2d.setStroke(oldStroke);
        }


        /**
         * Calculates the X position of the CENTER of a class box (used for lifelines and arrows).
         *
         * <h3>Formula:</h3>
         * <pre>
         * centerX = getClassX(index) + CLASS_BOX_WIDTH / 2
         *
         * This is the center of the box, which is where:
         * - The lifeline (vertical dashed line) runs
         * - Arrows point to/from
         * - Execution boxes are centered
         * </pre>
         *
         * @param index Column index
         * @return X pixel position of center of the class box
         */
        private int getClassCenterX(int index) {
            return getClassX(index) + CLASS_BOX_WIDTH / 2;
        }

        /**
         * Draws text centered horizontally and vertically within a rectangle.
         *
         * <h3>Algorithm:</h3>
         * <pre>
         * textX = x + (width - textWidth) / 2   → horizontal center
         * textY = y + (height + ascent) / 2 - 2  → vertical center (baseline adjusted)
         * </pre>
         * FontMetrics.getAscent() is the height above the baseline.
         * Adding it to the center ensures text appears visually centered.
         *
         * @param g2d    Graphics context
         * @param text   Text to draw
         * @param x      Left edge of bounding rectangle
         * @param y      Top edge of bounding rectangle
         * @param width  Width of bounding rectangle
         * @param height Height of bounding rectangle
         */
        private void drawCenteredText(Graphics2D g2d, String text, int x, int y, int width, int height) {
            FontMetrics fm = g2d.getFontMetrics();
            String displayText = truncate(text, 18); // Truncate class names that are too long
            int textWidth = fm.stringWidth(displayText);
            int textX = x + (width - textWidth) / 2;
            int textY = y + (height + fm.getAscent()) / 2 - 2;
            g2d.drawString(displayText, textX, textY);
        }

        /**
         * Truncates text to a maximum length, adding "..." suffix if truncated.
         *
         * <h3>Example:</h3>
         * <pre>
         * truncate("calculateQCDPMetrics(String projectKey)", 20)
         *   → "calculateQCDPMetri..."
         * </pre>
         *
         * @param text      Input text (null-safe)
         * @param maxLength Maximum character length including "..."
         * @return Truncated string, or original if within limit
         */
        private String truncate(String text, int maxLength) {
            if (text == null) return "";
            if (text.length() <= maxLength) return text;
            return text.substring(0, maxLength - 3) + "...";
        }
    }

    private static class ComponentInfo {
        final String name;
        final PsiElement psiElement;
        final String stableKey;
        final MethodComponent methodComponent; // reference for expand/collapse

        ComponentInfo(String name, PsiElement psiElement) {
            this(name, psiElement, null);
        }

        ComponentInfo(String name, PsiElement psiElement, MethodComponent methodComponent) {
            this.name = name;
            this.psiElement = psiElement;
            this.methodComponent = methodComponent;
            this.stableKey = name + "@" + (psiElement != null ? System.identityHashCode(psiElement) : name.hashCode());
        }

        public String getName() { return name; }
        public String getStableKey() { return stableKey; }
    }
}

