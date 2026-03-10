package com.nexcore.nexcore.ui;

import com.nexcore.nexcore.actions.toolbar.*;
import com.nexcore.nexcore.callbacks.DiagramViewCallback;
import com.nexcore.nexcore.callbacks.LogoutCallback;
import com.nexcore.nexcore.model.CodeElement;
import com.nexcore.nexcore.model.FileNode;
import com.nexcore.nexcore.model.FolderNode;
import com.nexcore.nexcore.model.TreeNode;
import com.nexcore.nexcore.services.CodeAnalyzerService;
import com.nexcore.nexcore.services.PluginMessages;
import com.intellij.openapi.actionSystem.ActionManager;
import com.intellij.openapi.actionSystem.ActionToolbar;
import com.intellij.openapi.actionSystem.DefaultActionGroup;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiClass;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiJavaFile;
import com.intellij.psi.PsiMethod;
import com.intellij.psi.search.FilenameIndex;
import com.intellij.psi.search.GlobalSearchScope;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.JBPanel;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.ui.treeStructure.Tree;

import javax.swing.*;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.List;

/**
 * UI Panel displaying the project's code structure in a tree view.
 * <p>
 * This panel shows a hierarchical tree of the project's files and folders,
 * with detailed analysis of Java source files (classes, methods, fields).
 * It includes Refresh and Logout buttons for user control.
 * </p>
 *
 * <h2>Why we use this:</h2>
 * <ul>
 *   <li>Code Navigation: Visual representation of project structure</li>
 *   <li>Code Intelligence: Shows internal structure of Java files</li>
 *   <li>User Control: Refresh to update, Logout to exit</li>
 *   <li>Hierarchy Visualization: Folder/package structure clearly displayed</li>
 * </ul>
 *
 * <h2>Tree Structure:</h2>
 * <pre>
 * 📁 ProjectName
 *   📁 src
 *     📁 main
 *       📁 java
 *         📁 com
 *           📁 example
 *             ☕ Main.java
 *               📦 Package: com.example
 *               🏛️ Class: Main
 *               ⚙️ Method: main(String[] args)
 *       📁 resources
 *         📄 config.xml
 *   🔧 build.gradle
 * </pre>
 *
 * @author Your Team
 * @version 1.0
 * @since 1.0
 */
public class CodeTreePanel extends JBPanel<CodeTreePanel> {

    // Services and data
    private final Project project;
    private final CodeAnalyzerService codeAnalyzerService;
    private final LogoutCallback logoutCallback;
    private DiagramViewCallback diagramViewCallback;

    // UI Components
    private final Tree tree;
    private final DefaultMutableTreeNode rootNode;

    /**
     * Creates a new CodeTreePanel for the specified project.
     *
     * @param project The IntelliJ Project to analyze (must not be null)
     * @param logoutCallback The callback to invoke when user logs out (must not be null)
     * @throws IllegalArgumentException if any parameter is null
     */
    public CodeTreePanel(Project project, LogoutCallback logoutCallback) {
        super(new BorderLayout());

        if (project == null) {
            throw new IllegalArgumentException("Project cannot be null");
        }
        if (logoutCallback == null) {
            throw new IllegalArgumentException("LogoutCallback cannot be null");
        }

        this.project = project;
        this.logoutCallback = logoutCallback;
        this.codeAnalyzerService = new CodeAnalyzerService(project);
        this.rootNode = new DefaultMutableTreeNode("Project Structure");
        this.tree = new Tree(new DefaultTreeModel(rootNode));

        setupUI();
        loadCodeStructure();
    }

    /**
     * Sets the callback for diagram view requests.
     * This allows the tool window content to handle navigation to diagram view.
     *
     * @param callback The callback to invoke when showing a diagram
     */
    public void setDiagramViewCallback(DiagramViewCallback callback) {
        this.diagramViewCallback = callback;
    }

    /**
     * Sets up the user interface layout and components.
     * <p>
     * Creates a panel with:
     * <ul>
     *   <li>Top panel: Title and toolbar with icon buttons</li>
     *   <li>Center panel: Scrollable tree view</li>
     * </ul>
     * </p>
     */
    private void setupUI() {
        // Top panel with title and toolbar
        JBPanel<JBPanel<?>> topPanel = new JBPanel<>(new BorderLayout());
        topPanel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        // Title label
        JBLabel titleLabel = new JBLabel("Code Structure");
        titleLabel.setFont(titleLabel.getFont().deriveFont(14f));
        topPanel.add(titleLabel, BorderLayout.WEST);

        // Create toolbar with actions
        DefaultActionGroup actionGroup = new DefaultActionGroup();

        // Refresh action
        actionGroup.add(new RefreshTreeAction(() -> loadCodeStructure()));

        // Expand all action
        actionGroup.add(new ExpandAllAction(this::expandAll));

        // Collapse all action
        actionGroup.add(new CollapseAllAction(this::collapseAll));

        actionGroup.addSeparator();

        // Export action
        actionGroup.add(new ExportTreeAction(this::exportTree));

        // Settings action
        actionGroup.add(new SettingsAction(this::showSettings));

        actionGroup.addSeparator();

        // Logout button (text button) - F03: offer both logout options
        JButton logoutButton = new JButton("Logout ▾");
        logoutButton.addActionListener(e -> {
            JPopupMenu logoutMenu = new JPopupMenu();

            JMenuItem logoutItem = new JMenuItem("Logout");
            logoutItem.setToolTipText("Logout but keep auto-login credentials");
            logoutItem.addActionListener(ev -> logoutCallback.onLogout());
            logoutMenu.add(logoutItem);

            JMenuItem logoutClearItem = new JMenuItem("Sign Out & Disable Auto Login");
            logoutClearItem.setToolTipText("Logout and clear saved credentials");
            logoutClearItem.addActionListener(ev -> {
                // Clear saved credentials before logout (F03)
                com.nexcore.nexcore.services.CredentialStorageService.getInstance().clearCredentials();
                logoutCallback.onLogout();
            });
            logoutMenu.add(logoutClearItem);

            logoutMenu.show(logoutButton, 0, logoutButton.getHeight());
        });

        // Create the toolbar
        ActionToolbar toolbar = ActionManager.getInstance()
            .createActionToolbar("CodeAnalyzerToolbar", actionGroup, true);
        toolbar.setTargetComponent(this);

        // Panel for toolbar and logout button
        JBPanel<JBPanel<?>> toolbarPanel = new JBPanel<>(new BorderLayout());
        toolbarPanel.add(toolbar.getComponent(), BorderLayout.CENTER);
        toolbarPanel.add(logoutButton, BorderLayout.EAST);

        topPanel.add(toolbarPanel, BorderLayout.EAST);
        add(topPanel, BorderLayout.NORTH);

        // Tree panel (center, scrollable)
        JBScrollPane scrollPane = new JBScrollPane(tree);
        add(scrollPane, BorderLayout.CENTER);

        // Set custom cell renderer to display CodeElement objects
        tree.setCellRenderer(new DefaultTreeCellRenderer() {
            @Override
            public Component getTreeCellRendererComponent(JTree tree, Object value,
                                                          boolean sel, boolean expanded,
                                                          boolean leaf, int row, boolean hasFocus) {
                // Get default rendering
                super.getTreeCellRendererComponent(tree, value, sel, expanded, leaf, row, hasFocus);

                // Customize for CodeElement nodes
                if (value instanceof DefaultMutableTreeNode) {
                    DefaultMutableTreeNode node = (DefaultMutableTreeNode) value;
                    Object userObject = node.getUserObject();

                    if (userObject instanceof CodeElement) {
                        CodeElement element = (CodeElement) userObject;
                        String elementIcon = getElementIcon(element.getType());
                        String displayText = elementIcon + " " + element.getType() + ": " + element.getName();
                        setText(displayText);
                    }
                }

                return this;
            }
        });

        // Add right-click context menu to tree
        tree.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (e.isPopupTrigger()) {
                    showContextMenu(e);
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (e.isPopupTrigger()) {
                    showContextMenu(e);
                }
            }
        });
    }

    /**
     * Loads (or reloads) the project code structure.
     * <p>
     * This method:
     * <ol>
     *   <li>Clears the existing tree</li>
     *   <li>Calls the CodeAnalyzerService to analyze the project (in background)</li>
     *   <li>Builds a visual tree from the analysis results</li>
     *   <li>Expands all nodes for immediate visibility</li>
     * </ol>
     * </p>
     *
     * <h3>Performance Note:</h3>
     * <p>
     * For large projects (1000+ files), this can take several seconds.
     * The operation runs in a background thread to avoid freezing the UI.
     * </p>
     */
    private void loadCodeStructure() {
        // Clear existing tree on EDT
        rootNode.removeAllChildren();
        ((DefaultTreeModel) tree.getModel()).reload();

        // Add loading indicator
        DefaultMutableTreeNode loadingNode = new DefaultMutableTreeNode("Loading project structure...");
        rootNode.add(loadingNode);
        ((DefaultTreeModel) tree.getModel()).reload();

        // Run heavy analysis in background thread with proper read action
        ApplicationManager.getApplication().executeOnPooledThread(() -> {
            try {
                // Analyze project structure (this is slow and must not run on EDT)
                // Use ReadAction to ensure PSI operations are safe
                FolderNode structure = ReadAction.compute(() ->
                    codeAnalyzerService.analyzeProjectStructure()
                );

                // Update UI on EDT
                ApplicationManager.getApplication().invokeLater(() -> {
                    // Clear existing tree including loading indicator
                    rootNode.removeAllChildren();

                    // Build visual tree from the structure
                    buildTreeFromNode(structure, rootNode);

                    // Refresh the tree display
                    ((DefaultTreeModel) tree.getModel()).reload();

                    // Expand all nodes
                    expandTree();
                });
            } catch (Exception ex) {
                // Handle any errors during analysis
                ApplicationManager.getApplication().invokeLater(() -> {
                    rootNode.removeAllChildren();
                    DefaultMutableTreeNode errorNode = new DefaultMutableTreeNode("Error loading structure: " + ex.getMessage());
                    rootNode.add(errorNode);
                    ((DefaultTreeModel) tree.getModel()).reload();
                });
            }
        });
    }

    /**
     * Recursively builds the visual tree from the model tree.
     * <p>
     * This method traverses the hierarchical TreeNode structure
     * and creates corresponding Swing tree nodes for display.
     * It handles both folders and files differently:
     * <ul>
     *   <li><strong>Folders:</strong> Show with 📁 icon and recurse into children</li>
     *   <li><strong>Files:</strong> Show with appropriate icon and add code elements</li>
     * </ul>
     * </p>
     *
     * @param treeNode The model tree node (FolderNode or FileNode)
     * @param parentNode The Swing tree node to add children to
     */
    private void buildTreeFromNode(TreeNode treeNode, DefaultMutableTreeNode parentNode) {
        if (treeNode instanceof FolderNode) {
            buildFolderNode((FolderNode) treeNode, parentNode);
        } else if (treeNode instanceof FileNode) {
            buildFileNode((FileNode) treeNode, parentNode);
        }
    }

    /**
     * Builds the tree representation of a folder node.
     * <p>
     * Creates a folder node with a 📁 icon and processes all children.
     * Children are sorted with folders first, then files, all alphabetically.
     * </p>
     *
     * @param folderNode The folder model node
     * @param parentNode The Swing parent node
     */
    private void buildFolderNode(FolderNode folderNode, DefaultMutableTreeNode parentNode) {
        // Create visual node with folder icon
        DefaultMutableTreeNode visualFolderNode =
                new DefaultMutableTreeNode("📁 " + folderNode.getName());
        parentNode.add(visualFolderNode);

        // Sort children: folders first, then files, both alphabetically
        List<TreeNode> sortedChildren = new ArrayList<>(folderNode.getChildren());
        sortedChildren.sort(new Comparator<TreeNode>() {
            @Override
            public int compare(TreeNode node1, TreeNode node2) {
                // Folders before files
                if (node1.isFolder() && !node2.isFolder()) {
                    return -1;
                }
                if (!node1.isFolder() && node2.isFolder()) {
                    return 1;
                }
                // Alphabetically within same type
                return node1.getName().compareToIgnoreCase(node2.getName());
            }
        });

        // Recursively add sorted children
        for (TreeNode child : sortedChildren) {
            buildTreeFromNode(child, visualFolderNode);
        }
    }

    /**
     * Builds the tree representation of a file node.
     * <p>
     * Creates a file node with an appropriate icon based on file extension,
     * and adds all code elements (for analyzed Java files).
     * </p>
     *
     * @param fileNode The file model node
     * @param parentNode The Swing parent node
     */
    private void buildFileNode(FileNode fileNode, DefaultMutableTreeNode parentNode) {
        // Determine icon based on file extension
        String icon = getFileIcon(fileNode.getName());

        // Create visual file node
        DefaultMutableTreeNode visualFileNode =
                new DefaultMutableTreeNode(icon + " " + fileNode.getName());
        parentNode.add(visualFileNode);

        // Add code elements (for analyzed files)
        for (CodeElement element : fileNode.getElements()) {
            // Store the CodeElement object itself, not just a display string
            DefaultMutableTreeNode elementNode = new DefaultMutableTreeNode(element);
            visualFileNode.add(elementNode);
        }
    }

    /**
     * Returns the appropriate emoji icon for a file based on its extension.
     *
     * @param fileName The name of the file
     * @return The emoji icon as a string
     */
    private String getFileIcon(String fileName) {
        String lowerName = fileName.toLowerCase();

        if (lowerName.endsWith(".java")) {
            return "☕";
        } else if (lowerName.endsWith(".kt")) {
            return "🔷";
        } else if (lowerName.endsWith(".xml")) {
            return "📄";
        } else if (lowerName.endsWith(".gradle") || lowerName.endsWith(".kts")) {
            return "🔧";
        } else if (lowerName.endsWith(".md")) {
            return "📝";
        } else if (lowerName.endsWith(".properties")) {
            return "⚙️";
        } else {
            return "📄";
        }
    }

    /**
     * Returns the appropriate emoji icon for a code element type.
     *
     * @param elementType The type of code element (e.g., "Class", "Method", "Field")
     * @return The emoji icon as a string
     */
    private String getElementIcon(String elementType) {
        switch (elementType) {
            case "Package":
                return "📦";
            case "Class":
                return "🏛️";
            case "Interface":
                return "🔌";
            case "Enum":
                return "🔢";
            case "Annotation":
                return "🏷️";
            case "Method":
                return "⚙️";
            case "Field":
                return "🔹";
            default:
                return "•";
        }
    }

    /**
     * Expands all nodes in the tree for immediate visibility.
     * <p>
     * Iterates through all rows and expands them. This provides
     * a better initial user experience by showing the full structure.
     * </p>
     */
    private void expandTree() {
        for (int i = 0; i < tree.getRowCount(); i++) {
            tree.expandRow(i);
        }
    }

    /**
     * Shows the context menu on right-click.
     */
    private void showContextMenu(MouseEvent e) {
        TreePath path = tree.getPathForLocation(e.getX(), e.getY());
        if (path == null) {
            return;
        }

        tree.setSelectionPath(path);
        DefaultMutableTreeNode node = (DefaultMutableTreeNode) path.getLastPathComponent();
        Object userObject = node.getUserObject();

        // Check if this is a Java file node (for View Diagram)
        String nodeText = userObject.toString();
        if (nodeText.contains(".java")) {
            // Extract actual filename without icon
            String actualFileName = extractFileName(nodeText);
            if (actualFileName.endsWith(".java")) {
                showFileContextMenu(e, node, actualFileName);
                return;
            }
        }

        // Check if this node contains a CodeElement
        if (userObject instanceof CodeElement) {
            CodeElement element = (CodeElement) userObject;
            String elementType = element.getType();

            if ("Class".equals(elementType) || "Interface".equals(elementType) || "Enum".equals(elementType)) {
                // Right-click on CLASS → Show class diagram with all methods
                showClassContextMenu(e, element);
            } else if (element.isMethod()) {
                // Right-click on METHOD → Show unit test option
                showMethodContextMenu(e, element);
            }
        }
    }

    /**
     * Extracts the actual filename from a tree node text that may contain icons.
     * Example: "☕ ExecutiveAccessCondition.java" → "ExecutiveAccessCondition.java"
     *
     * @param nodeText The full node text with potential icons
     * @return The cleaned filename without icons
     */
    private String extractFileName(String nodeText) {
        // Remove leading icon and spaces
        // Pattern: icon (emoji or special char) + space(s) + filename
        String cleaned = nodeText.trim();

        // Find the last occurrence of a space before the filename
        int lastSpaceIndex = cleaned.indexOf(' ');
        if (lastSpaceIndex != -1 && lastSpaceIndex < cleaned.length() - 1) {
            cleaned = cleaned.substring(lastSpaceIndex + 1).trim();
        }

        return cleaned;
    }

    /**
     * Shows the context menu for Java files.
     */
    private void showFileContextMenu(MouseEvent e, DefaultMutableTreeNode node, String fileName) {
        JPopupMenu popupMenu = new JPopupMenu();

        JMenuItem viewDiagramItem = new JMenuItem("View Diagram");
        viewDiagramItem.addActionListener(e1 -> showDiagramView(fileName));
        popupMenu.add(viewDiagramItem);

        // Open Design Editor menu item
        JMenuItem openDesignItem = new JMenuItem("Open Design Editor");
        openDesignItem.addActionListener(e1 -> openDesignEditor(fileName));
        popupMenu.add(openDesignItem);

        // Future extensions can be added here:
        // JMenuItem openInEditorItem = new JMenuItem("Open in Editor");
        // JMenuItem analyzeComplexityItem = new JMenuItem("Analyze Complexity");
        // JMenuItem generateDocsItem = new JMenuItem("Generate Documentation");

        popupMenu.show(tree, e.getX(), e.getY());
    }

    /**
     * Shows the context menu for classes.
     * Allows viewing a comprehensive diagram showing all methods in the class.
     */
    private void showClassContextMenu(MouseEvent e, CodeElement element) {
        JPopupMenu popupMenu = new JPopupMenu();

        JMenuItem showDiagramItem = new JMenuItem("Show Class Diagram");
        showDiagramItem.addActionListener(e1 -> showClassDiagram(element));
        popupMenu.add(showDiagramItem);

        // Open Design Editor for the class file
        JMenuItem openDesignItem = new JMenuItem("Open Design Editor");
        openDesignItem.addActionListener(e1 -> {
            // Get the file name from the element
            String fileName = findFileNodeForElement(element);
            if (fileName != null) {
                openDesignEditor(fileName);
            }
        });
        popupMenu.add(openDesignItem);

        // Future extensions:
        // JMenuItem showHierarchyItem = new JMenuItem("Show Type Hierarchy");
        // JMenuItem generateDocsItem = new JMenuItem("Generate Documentation");

        popupMenu.show(tree, e.getX(), e.getY());
    }

    /**
     * Shows the context menu for methods.
     */
    private void showMethodContextMenu(MouseEvent e, CodeElement element) {
        JPopupMenu popupMenu = new JPopupMenu();

        JMenuItem runTestItem = new JMenuItem("Generate Unit Test");
        runTestItem.addActionListener(e1 -> showUnitTestDialog(element));
        popupMenu.add(runTestItem);

        // Note: Diagram is now shown at class level, not method level
        // This provides a better overview of the entire class

        // Future: Add "Rename Method" option
        // JMenuItem renameItem = new JMenuItem("Rename Method");
        // renameItem.addActionListener(e1 -> showRenameDialog(element));
        // popupMenu.add(renameItem);

        // Future: Add "Find Usages" option
        // JMenuItem findUsagesItem = new JMenuItem("Find Usages");
        // findUsagesItem.addActionListener(e1 -> findMethodUsages(element));
        // popupMenu.add(findUsagesItem);

        popupMenu.show(tree, e.getX(), e.getY());
    }

    /**
     * Shows interactive diagram for a class, displaying all methods and their call graphs.
     * This replaces the entire tool window content with an interactive diagram.
     */
    private void showClassDiagram(CodeElement classElement) {
        // Run file search on background thread to avoid EDT violations
        ApplicationManager.getApplication().executeOnPooledThread(() -> {
            ApplicationManager.getApplication().runReadAction(() -> {
                try {
                    String className = extractMethodNameOnly(classElement.getName());

                    System.out.println("DEBUG: Showing diagram for class: " + className);

                    // Find the file that contains this class
                    String fileName = findFileNodeForElement(classElement);

                    System.out.println("DEBUG: Found fileName: " + fileName);

                    if (fileName == null) {
                        ApplicationManager.getApplication().invokeLater(() ->
                            Messages.showWarningDialog(
                                project,
                                PluginMessages.get("error.classNotFound", className, "unknown file"),
                                PluginMessages.get("error.title.classNotFound")
                            )
                        );
                        return;
                    }

                    // Search for the file
                    PsiFile[] files = FilenameIndex.getFilesByName(
                        project,
                        fileName,
                        GlobalSearchScope.projectScope(project)
                    );

                    System.out.println("DEBUG: Found " + files.length + " file(s)");

                    if (files.length == 0) {
                        ApplicationManager.getApplication().invokeLater(() ->
                            Messages.showWarningDialog(
                                project,
                                PluginMessages.get("error.fileNotFound", fileName),
                                PluginMessages.get("error.title.fileNotFound")
                            )
                        );
                        return;
                    }

                    if (!(files[0] instanceof PsiJavaFile)) {
                        ApplicationManager.getApplication().invokeLater(() ->
                            Messages.showWarningDialog(
                                project,
                                PluginMessages.get("error.notJavaFile", fileName),
                                PluginMessages.get("error.title.invalidFile")
                            )
                        );
                        return;
                    }

                    PsiJavaFile javaFile = (PsiJavaFile) files[0];

                    // Find the class in the file
                    PsiClass foundClass = null;
                    for (PsiClass psiClass : javaFile.getClasses()) {
                        if (psiClass.getName() != null && psiClass.getName().equals(className)) {
                            foundClass = psiClass;
                            break;
                        }
                    }

                    if (foundClass == null) {
                        ApplicationManager.getApplication().invokeLater(() ->
                            Messages.showWarningDialog(
                                project,
                                PluginMessages.get("error.classNotFound", className, fileName),
                                PluginMessages.get("error.title.classNotFound")
                            )
                        );
                        return;
                    }

                    // Show diagram for the entire class
                    PsiClass finalClass = foundClass;
                    ApplicationManager.getApplication().invokeLater(() -> {
                        System.out.println("DEBUG: Showing class diagram for: " + finalClass.getName());
                        if (diagramViewCallback != null) {
                            // Use callback to show class diagram
                            diagramViewCallback.onShowClassDiagram(finalClass);
                        } else {
                            Messages.showWarningDialog(
                                project,
                                PluginMessages.get("error.callbackNotSet"),
                                PluginMessages.get("error.title.config")
                            );
                        }
                    });

                } catch (Exception ex) {
                    ex.printStackTrace();
                    String errorDetails = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
                    ApplicationManager.getApplication().invokeLater(() ->
                        Messages.showErrorDialog(
                            project,
                            PluginMessages.get("error.diagramError", errorDetails),
                            PluginMessages.get("error.title.diagram")
                        )
                    );
                }
            });
        });
    }

    /**
     * Shows interactive diagram for a method using the new panel-based view.
     * This replaces the entire tool window content with an interactive diagram.
     */
    private void showSequenceDiagram(CodeElement methodElement) {
        ApplicationManager.getApplication().runReadAction(() -> {
            try {
                // Find the PSI method
                // Extract just the method name (without parameters if present)
                String fullName = methodElement.getName();
                String methodName = extractMethodNameOnly(fullName);

                // Debug: Log method signature to help with matching
                System.out.println("DEBUG: Full name from element: " + fullName);
                System.out.println("DEBUG: Extracted method name: " + methodName);

                // First, find the file that contains this element
                String fileName = findFileNodeForElement(methodElement);

                System.out.println("DEBUG: Found fileName: " + fileName);

                if (fileName == null) {
                    ApplicationManager.getApplication().invokeLater(() ->
                        Messages.showWarningDialog(
                            project,
                            "Could not determine which file contains method: " + methodName + "\n\n" +
                            "Try refreshing the code tree and try again.",
                            "File Not Found"
                        )
                    );
                    return;
                }

                // Search for the file by name in the project scope
                PsiFile[] files = FilenameIndex.getFilesByName(
                    project,
                    fileName,
                    GlobalSearchScope.projectScope(project)
                );

                System.out.println("DEBUG: Found " + files.length + " file(s) with name: " + fileName);

                if (files.length == 0) {
                    ApplicationManager.getApplication().invokeLater(() ->
                        Messages.showWarningDialog(
                            project,
                            "Could not find file: " + fileName + "\n\n" +
                            "Method: " + methodName,
                            "File Not Found"
                        )
                    );
                    return;
                }

                if (!(files[0] instanceof PsiJavaFile)) {
                    ApplicationManager.getApplication().invokeLater(() ->
                        Messages.showWarningDialog(
                            project,
                            "File is not a Java source file: " + fileName,
                            "Invalid File Type"
                        )
                    );
                    return;
                }

                PsiJavaFile javaFile = (PsiJavaFile) files[0];
                System.out.println("DEBUG: Java file classes count: " + javaFile.getClasses().length);

                // Find the specific method in the file
                PsiMethod foundMethod = null;
                for (PsiClass psiClass : javaFile.getClasses()) {
                    System.out.println("DEBUG: Searching in class: " + psiClass.getName());
                    System.out.println("DEBUG: Class methods count: " + psiClass.getMethods().length);

                    for (PsiMethod method : psiClass.getMethods()) {
                        System.out.println("DEBUG: Checking method: " + method.getName());
                        if (method.getName().equals(methodName)) {
                            foundMethod = method;
                            System.out.println("DEBUG: Found matching method!");
                            break;
                        }
                    }
                    if (foundMethod != null) break;
                }

                if (foundMethod == null) {
                    System.out.println("DEBUG: Method not found after searching all classes");
                    ApplicationManager.getApplication().invokeLater(() ->
                        Messages.showWarningDialog(
                            project,
                            "Could not find method: " + methodName + "\n\n" +
                            "File: " + fileName + "\n" +
                            "The method may have been renamed or deleted.",
                            "Method Not Found"
                        )
                    );
                    return;
                }

                // Success! Show the diagram
                PsiMethod finalMethod = foundMethod;
                ApplicationManager.getApplication().invokeLater(() -> {
                    System.out.println("DEBUG: Showing diagram for method: " + finalMethod.getName());
                    if (diagramViewCallback != null) {
                        // Use callback to show diagram panel (replaces tool window content)
                        diagramViewCallback.onShowDiagram(finalMethod);
                    }
                });

            } catch (Exception ex) {
                ex.printStackTrace(); // Print full stack trace for debugging
                String errorDetails = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
                ApplicationManager.getApplication().invokeLater(() ->
                    Messages.showErrorDialog(
                        project,
                        "Error showing diagram for method: " + methodElement.getName() + "\n\n" +
                        "Error: " + errorDetails,
                        "Diagram Error"
                    )
                );
            }
        });
    }

    /**
     * Finds the file node that contains this element by searching the tree.
     * Walks through the tree to find which .java file contains this CodeElement.
     *
     * @param element The CodeElement to find the parent file for
     * @return The filename (without icon) of the parent .java file, or null if not found
     */
    private String findFileNodeForElement(CodeElement element) {
        // Search the entire tree to find this element
        return findFileNodeRecursive(rootNode, element);
    }

    /**
     * Recursively searches tree nodes to find the file containing the given element.
     *
     * @param node The current tree node to search
     * @param targetElement The CodeElement we're looking for
     * @return The filename if found, null otherwise
     */
    private String findFileNodeRecursive(DefaultMutableTreeNode node, CodeElement targetElement) {
        // Check if this node contains the target element
        Object userObject = node.getUserObject();
        
        if (userObject instanceof CodeElement) {
            CodeElement nodeElement = (CodeElement) userObject;
            if (nodeElement == targetElement || nodeElement.getName().equals(targetElement.getName())) {
                // Found the element! Now find its parent file node
                javax.swing.tree.TreeNode parentNode = node.getParent();
                if (parentNode instanceof DefaultMutableTreeNode) {
                    DefaultMutableTreeNode parent = (DefaultMutableTreeNode) parentNode;
                    Object parentUserObject = parent.getUserObject();
                    String parentText = parentUserObject.toString();
                    
                    // Check if parent is a .java file
                    if (parentText.contains(".java")) {
                        return extractFileName(parentText);
                    }
                }
            }
        }
        
        // Recursively search children
        for (int i = 0; i < node.getChildCount(); i++) {
            javax.swing.tree.TreeNode childNode = node.getChildAt(i);
            if (childNode instanceof DefaultMutableTreeNode) {
                String result = findFileNodeRecursive((DefaultMutableTreeNode) childNode, targetElement);
                if (result != null) {
                    return result;
                }
            }
        }
        
        return null;
    }

    /**
     * Shows the unit test dialog for a method.
     */
    private void showUnitTestDialog(CodeElement methodElement) {
        UnitTestDialog dialog = new UnitTestDialog(project, methodElement);
        dialog.show();
    }

    /**
     * Shows the diagram view for a Java file.
     * This method searches for the file and displays a flowchart-style diagram.
     *
     * @param fileName The name of the Java file (without icons)
     */
    private void showDiagramView(String fileName) {
        // Run file search on background thread to avoid EDT violations
        ApplicationManager.getApplication().executeOnPooledThread(() -> {
            ApplicationManager.getApplication().runReadAction(() -> {
                try {
                    // Search for the file by name in the project scope
                    PsiFile[] files = FilenameIndex.getFilesByName(
                        project,
                        fileName,
                        GlobalSearchScope.projectScope(project)
                    );

                    if (files.length > 0) {
                        // Found at least one file - use the first match
                        PsiFile psiFile = files[0];

                        if (psiFile instanceof PsiJavaFile) {
                            PsiJavaFile javaFile = (PsiJavaFile) psiFile;

                            // Get the first class in the file to show its diagram
                            PsiClass[] classes = javaFile.getClasses();
                            if (classes.length > 0) {
                                PsiClass firstClass = classes[0];
                                // Show diagram in UI thread (EDT) via callback (opens as editor tab)
                                ApplicationManager.getApplication().invokeLater(() -> {
                                    if (diagramViewCallback != null) {
                                        diagramViewCallback.onShowClassDiagram(firstClass);
                                    } else {
                                        Messages.showWarningDialog(
                                            project,
                                            PluginMessages.get("error.callbackNotSet"),
                                            PluginMessages.get("error.title.config")
                                        );
                                    }
                                });
                            } else {
                                ApplicationManager.getApplication().invokeLater(() ->
                                    Messages.showWarningDialog(
                                        project,
                                        PluginMessages.get("error.noClassInFile", fileName),
                                        PluginMessages.get("error.title.noClass")
                                    )
                                );
                            }
                        } else {
                            // File found but it's not a Java file
                            ApplicationManager.getApplication().invokeLater(() ->
                                Messages.showWarningDialog(
                                    project,
                                    PluginMessages.get("error.notJavaFile", fileName),
                                    PluginMessages.get("error.title.invalidFile")
                                )
                            );
                        }
                    } else {
                        ApplicationManager.getApplication().invokeLater(() ->
                            Messages.showWarningDialog(
                                project,
                                PluginMessages.get("error.fileNotFound", fileName),
                                PluginMessages.get("error.title.fileNotFound")
                            )
                        );
                    }
                } catch (Exception ex) {
                    ApplicationManager.getApplication().invokeLater(() ->
                        Messages.showErrorDialog(
                            project,
                            PluginMessages.get("error.fileSearchError", fileName),
                            PluginMessages.get("error.title.diagram")
                        )
                    );
                }
            });
        });
    }

    /**
     * Opens the Design Editor for a Java file.
     * This method creates a DesignEditorVirtualFile and opens it in a new tab.
     *
     * @param fileName The name of the Java file (without icons)
     */
    private void openDesignEditor(String fileName) {
        // Run file search on background thread to avoid EDT violations
        ApplicationManager.getApplication().executeOnPooledThread(() -> {
            ApplicationManager.getApplication().runReadAction(() -> {
                try {
                    // Clean the filename (remove icons)
                    String cleanFileName = extractFileName(fileName);

                    // Search for the file by name in the project scope
                    PsiFile[] files = FilenameIndex.getFilesByName(
                        project,
                        cleanFileName,
                        GlobalSearchScope.projectScope(project)
                    );

                    if (files.length > 0) {
                        // Found at least one file - use the first match
                        PsiFile psiFile = files[0];
                        VirtualFile sourceFile = psiFile.getVirtualFile();

                        if (sourceFile != null) {
                            // Create a DesignEditorVirtualFile (like ClassDiagramVirtualFile)
                            DesignEditorVirtualFile designFile = new DesignEditorVirtualFile(sourceFile);

                            // Open the design file in a new editor tab (on EDT)
                            ApplicationManager.getApplication().invokeLater(() -> {
                                com.intellij.openapi.fileEditor.FileEditorManager editorManager =
                                    com.intellij.openapi.fileEditor.FileEditorManager.getInstance(project);

                                // Open the virtual file - DesignEditorProvider will handle it
                                editorManager.openFile(designFile, true);
                            });
                        }
                    } else {
                        ApplicationManager.getApplication().invokeLater(() ->
                            Messages.showWarningDialog(
                                project,
                                "Could not find Java file: " + cleanFileName,
                                "File Not Found"
                            )
                        );
                    }
                } catch (Exception ex) {
                    ApplicationManager.getApplication().invokeLater(() ->
                        Messages.showErrorDialog(
                            project,
                            "Error opening design editor: " + ex.getMessage(),
                            "Error"
                        )
                    );
                }
            });
        });
    }

    /**
     * Extracts just the method name from a string that may contain parameters.
     *
     * Examples:
     * - "methodName" → "methodName"
     * - "methodName(String param)" → "methodName"
     * - "methodName(ApplicationUser user)" → "methodName"
     *
     * @param fullName The full method name/signature
     * @return Just the method name without parameters
     */
    private String extractMethodNameOnly(String fullName) {
        if (fullName == null || fullName.isEmpty()) {
            return fullName;
        }

        // Check if contains parameters (has opening parenthesis)
        int parenIndex = fullName.indexOf('(');
        if (parenIndex != -1) {
            return fullName.substring(0, parenIndex).trim();
        }

        return fullName;
    }

    /**
     * Shows an error dialog with exception details.
     * Helper method for consistent error handling.
     *
     * @param message The error message to display
     * @param exception The exception that occurred
     */
    private void showError(String message, Exception exception) {
        ApplicationManager.getApplication().invokeLater(() ->
            Messages.showErrorDialog(
                project,
                message + "\n\n" +
                "Error: " + exception.getMessage() + "\n" +
                "Type: " + exception.getClass().getSimpleName(),
                "Error"
            )
        );
    }

    /**
     * Expands all nodes in the tree.
     * Toolbar action callback.
     */
    private void expandAll() {
        for (int i = 0; i < tree.getRowCount(); i++) {
            tree.expandRow(i);
        }
    }

    /**
     * Collapses all nodes in the tree except the root.
     * Toolbar action callback.
     */
    private void collapseAll() {
        for (int i = tree.getRowCount() - 1; i >= 1; i--) {
            tree.collapseRow(i);
        }
    }

    /**
     * Exports the tree structure to a file.
     * Toolbar action callback.
     */
    private void exportTree() {
        ApplicationManager.getApplication().invokeLater(() ->
            Messages.showInfoMessage(
                project,
                "Export tree structure to JSON, XML, or text file.\n\n" +
                "This feature will allow you to save the code structure\n" +
                "for documentation or sharing purposes.",
                "Export Tree Structure"
            )
        );
    }

    /**
     * Shows plugin settings dialog.
     * Toolbar action callback.
     */
    private void showSettings() {
        ApplicationManager.getApplication().invokeLater(() ->
            Messages.showInfoMessage(
                project,
                "Plugin settings:\n" +
                "- Tree display options\n" +
                "- Export format preferences\n" +
                "- Authentication settings\n" +
                "- Diagram generation options",
                "Plugin Settings"
            )
        );
    }
}

