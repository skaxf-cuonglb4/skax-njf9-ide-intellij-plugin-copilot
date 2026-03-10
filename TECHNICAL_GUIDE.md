# NEXCORE Plugin - Technical Architecture Guide

## Table of Contents
1. [Application Flow](#application-flow)
2. [Class Relationships](#class-relationships)
3. [Data Flow](#data-flow)
4. [Component Interaction](#component-interaction)
5. [Extension Guide](#extension-guide)

---

## Application Flow

### 1. Plugin Initialization

```
IntelliJ Starts
    ↓
plugin.xml loaded
    ↓
Services registered (AuthStateService)
    ↓
Tool windows registered
    ↓
Actions registered
    ↓
File editor providers registered
```

### 2. User Login Flow

```
CodeAnalyzerToolWindowFactory.createToolWindowContent()
    ↓
CodeAnalyzerToolWindowContent created
    ↓
showLoginPanel()
    ↓
LoginPanel displayed
    ↓
User enters credentials
    ↓
LoginCallback.onLogin()
    ↓
handleLogin() → showLoadingPanel()
    ↓
AuthenticationService.authenticate() (background thread)
    ↓
AuthenticationCallback.onAuthenticationComplete() (EDT)
    ↓
If success: AuthStateService.setAuthenticated() → showSuccessPanel()
    ↓
User clicks "Start Using Extension"
    ↓
showCodeTreePanel()
```

### 3. Code Analysis Flow

```
showCodeTreePanel()
    ↓
CodeTreePanel created
    ↓
CodeAnalyzerService.analyzeProjectStructure() (background)
    ↓
ProjectFileIndex.iterateContent()
    ↓
For each file:
    VirtualFile → PsiFile (ReadAction)
    ↓
    If Java file: analyzeJavaFile()
        ↓
        Extract package, classes, methods, fields
        ↓
        Create CodeElement objects
    ↓
Build TreeNode hierarchy (FolderNode/FileNode)
    ↓
Update JTree on EDT
```

### 4. Diagram Generation Flow

```
User right-clicks on Java class in tree
    ↓
Context menu shows "Show Diagram"
    ↓
showClassDiagramView(PsiClass)
    ↓
Background thread:
    ReadAction {
        JavaParserService.analyzeClass()
        ↓
        For each method:
            analyzeMethod() → build MethodComponent tree
            ↓
            Analyze statements (if, try-catch, loops, method calls)
            ↓
            Detect external class calls (Service, DAO, etc.)
        ↓
        Create ClassDiagramData
    }
    ↓
EDT thread:
    ClassDiagramFileEditorProvider.setDiagramData()
    ↓
    Create ClassDiagramVirtualFile
    ↓
    FileEditorManager.openFile()
    ↓
    ClassDiagramFileEditor created
    ↓
    ClassDiagramPanel renders diagram (UML sequence style)
```

---

## Class Relationships

### Core Components

```
CodeAnalyzerToolWindowFactory (ToolWindowFactory)
    └── creates CodeAnalyzerToolWindowContent
            ├── uses AuthenticationService
            ├── uses AuthStateService
            ├── creates LoginPanel
            ├── creates LoadingPanel
            ├── creates SuccessPanel
            └── creates CodeTreePanel
                    ├── uses CodeAnalyzerService
                    └── uses DiagramViewCallback
```

### Model Hierarchy

```
TreeNode (abstract)
    ├── FolderNode
    │       └── children: List<TreeNode>
    └── FileNode
            └── elements: List<CodeElement>

MethodComponent
    ├── type: ComponentType (METHOD, IF, TRY_CATCH, etc.)
    ├── name: String
    ├── psiElement: PsiElement
    └── children: List<MethodComponent>

ClassDiagramData
    ├── className: String
    ├── psiClass: PsiClass
    └── methods: List<MethodComponent>
```

### Service Layer

```
AuthenticationService
    └── authenticate(username, password, callback)

AuthStateService (Singleton)
    ├── isAuthenticated(): boolean
    ├── setAuthenticated(username)
    └── setUnauthenticated()

CodeAnalyzerService
    ├── analyzeProjectStructure(): TreeNode
    └── analyzeJavaFile(PsiJavaFile): List<CodeElement>

JavaParserService
    ├── analyzeClass(PsiClass): ClassDiagramData
    └── analyzeMethod(PsiMethod): MethodComponent
```

---

## Data Flow

### PSI (Program Structure Interface) Access

```
RULE: All PSI operations must run in ReadAction or WriteCommandAction

Read PSI:
    ApplicationManager.getApplication().runReadAction(() -> {
        PsiClass psiClass = ...;
        PsiMethod method = psiClass.getMethods()[0];
        // Safe to access PSI here
    });

Write PSI:
    WriteCommandAction.runWriteCommandAction(project, () -> {
        PsiElement element = ...;
        element.delete(); // Modify PSI
    });
```

### Thread Switching

```
Background → EDT:
    ApplicationManager.getApplication().invokeLater(() -> {
        // Update UI components
        panel.revalidate();
    });

EDT → Background:
    ApplicationManager.getApplication().executeOnPooledThread(() -> {
        // Long-running operation
        ReadAction.run(() -> {
            // Access PSI
        });
    });
```

---

## Component Interaction

### 1. Callbacks Pattern

```java
// Define callback interface
public interface LoginCallback {
    void onLogin(String username, String password);
}

// UI component uses callback
public class LoginPanel {
    private final LoginCallback callback;
    
    public LoginPanel(LoginCallback callback) {
        this.callback = callback;
        loginButton.addActionListener(e -> {
            callback.onLogin(usernameField.getText(), passwordField.getPassword());
        });
    }
}

// Controller implements callback
public class CodeAnalyzerToolWindowContent {
    private void showLoginPanel() {
        LoginPanel panel = new LoginPanel((username, password) -> {
            handleLogin(username, password);
        });
    }
}
```

### 2. Virtual File System

```java
// Create virtual file
ClassDiagramVirtualFile virtualFile = new ClassDiagramVirtualFile(className);

// Register file type
public class ClassDiagramFileType implements FileType {
    // Define file type
}

// Provide custom editor
public class ClassDiagramFileEditorProvider implements FileEditorProvider {
    @Override
    public boolean accept(Project project, VirtualFile file) {
        return file instanceof ClassDiagramVirtualFile;
    }
    
    @Override
    public FileEditor createEditor(Project project, VirtualFile file) {
        return new ClassDiagramFileEditor(project, file, diagramData);
    }
}
```

### 3. Action System

```java
// Define action
public class OpenDesignViewAction extends AnAction {
    @Override
    public void actionPerformed(AnActionEvent e) {
        Project project = e.getProject();
        VirtualFile file = e.getData(CommonDataKeys.VIRTUAL_FILE);
        // Open design view
    }
    
    @Override
    public void update(AnActionEvent e) {
        // Enable only for Java files
        boolean enabled = file != null && file.getName().endsWith(".java");
        e.getPresentation().setEnabledAndVisible(enabled);
    }
}

// Register in plugin.xml
<action id="Nexcore.OpenDesignView"
        class="com.nexcore.nexcore.actions.OpenDesignViewAction"
        text="Open Design View">
    <add-to-group group-id="EditorPopupMenu" anchor="first"/>
</action>
```

---

## Extension Guide

### Add New Code Analysis Feature

1. **Create Service**
```java
package com.nexcore.nexcore.services;

public class MyAnalyzerService {
    private final Project project;
    
    public MyAnalyzerService(Project project) {
        this.project = project;
    }
    
    public AnalysisResult analyze(PsiFile file) {
        return ReadAction.compute(() -> {
            // Analyze PSI
            return new AnalysisResult();
        });
    }
}
```

2. **Create UI Component**
```java
package com.nexcore.nexcore.ui;

public class MyAnalysisPanel extends JBPanel {
    public MyAnalysisPanel(Project project, AnalysisResult result) {
        setLayout(new BorderLayout());
        // Build UI
    }
}
```

3. **Integrate with CodeTreePanel**
```java
// In CodeTreePanel, add context menu item
JMenuItem analyzeItem = new JMenuItem("My Analysis");
analyzeItem.addActionListener(e -> {
    MyAnalyzerService service = new MyAnalyzerService(project);
    AnalysisResult result = service.analyze(psiFile);
    MyAnalysisPanel panel = new MyAnalysisPanel(project, result);
    // Show panel
});
```

### Add New Tool Window

1. **Create Content Class**
```java
public class MyToolWindowContent {
    private final JPanel contentPanel;
    
    public MyToolWindowContent(Project project) {
        contentPanel = new JBPanel<>(new BorderLayout());
        // Build UI
    }
    
    public JPanel getContentPanel() {
        return contentPanel;
    }
}
```

2. **Create Factory**
```java
public class MyToolWindowFactory implements ToolWindowFactory {
    @Override
    public void createToolWindowContent(Project project, ToolWindow toolWindow) {
        MyToolWindowContent content = new MyToolWindowContent(project);
        Content tabContent = ContentFactory.getInstance()
            .createContent(content.getContentPanel(), "", false);
        toolWindow.getContentManager().addContent(tabContent);
    }
}
```

3. **Register in plugin.xml**
```xml
<extensions defaultExtensionNs="com.intellij">
    <toolWindow id="My Tool Window"
                anchor="bottom"
                icon="com.nexcore.nexcore.icons.PluginIcons.TOOL_WINDOW"
                factoryClass="com.nexcore.nexcore.toolwindow.MyToolWindowFactory"/>
</extensions>
```

### Add New Diagram Type

1. **Create Generator**
```java
public class MyDiagramGenerator {
    public DiagramData generate(PsiMethod method) {
        return ReadAction.compute(() -> {
            // Analyze method
            return new DiagramData();
        });
    }
}
```

2. **Create Renderer**
```java
public class MyDiagramPanel extends JPanel {
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        // Draw diagram
    }
}
```

3. **Create Dialog**
```java
public class MyDiagramDialog extends DialogWrapper {
    public MyDiagramDialog(Project project, PsiMethod method) {
        super(project);
        init();
    }
    
    @Override
    protected JComponent createCenterPanel() {
        return new MyDiagramPanel(diagramData);
    }
}
```

---

## Best Practices

### 1. PSI Access
- Always use ReadAction for reading PSI
- Always use WriteCommandAction for modifying PSI
- Never access PSI on EDT without ReadAction

### 2. Threading
- UI updates on EDT only
- Long operations on background threads
- Use invokeLater to switch to EDT

### 3. Resource Management
- Dispose resources in dispose() methods
- Close streams and connections
- Shutdown thread pools

### 4. Error Handling
- Use try-catch for PSI operations
- Show user-friendly error messages
- Log errors with Logger.getInstance()

### 5. Performance
- Cache analysis results when possible
- Use lazy initialization
- Limit recursion depth in analyzers

---

## Debugging Tips

### Enable Debug Logging
```java
private static final Logger LOG = Logger.getInstance(MyClass.class);

LOG.debug("Debug message");
LOG.info("Info message");
LOG.warn("Warning message");
LOG.error("Error message", exception);
```

### Common Issues

1. **"Slow operations on EDT"**
   - Move PSI access to background thread with ReadAction

2. **"Read access is allowed from EDT only"**
   - Wrap PSI access in ReadAction

3. **"Cannot find symbol" in diagram**
   - Ensure PSI operations are in ReadAction
   - Check if PsiElement.resolve() returns null

4. **UI not updating**
   - Use invokeLater to update on EDT
   - Call revalidate() and repaint()

---

Generated: March 2, 2026

