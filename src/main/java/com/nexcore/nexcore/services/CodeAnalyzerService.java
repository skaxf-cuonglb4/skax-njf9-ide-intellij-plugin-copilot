package com.nexcore.nexcore.services;

import com.nexcore.nexcore.model.CodeElement;
import com.nexcore.nexcore.model.FileNode;
import com.nexcore.nexcore.model.FolderNode;
import com.nexcore.nexcore.model.TreeNode;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.roots.ProjectFileIndex;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Service responsible for analyzing the project's code structure.
 * <p>
 * This service scans the project's file system, analyzes source files
 * (particularly Java files), and builds a hierarchical tree structure
 * representing the project's organization. It uses IntelliJ's PSI
 * (Program Structure Interface) API for code analysis.
 * </p>
 *
 * <h2>Why we use this:</h2>
 * <ul>
 *   <li>Code Intelligence: Extracts semantic information from source code</li>
 *   <li>Project Navigation: Provides structured view of the codebase</li>
 *   <li>Language Agnostic: Can be extended to support multiple languages</li>
 *   <li>PSI Integration: Leverages IntelliJ's powerful code analysis capabilities</li>
 * </ul>
 *
 * <h2>What is PSI?</h2>
 * <p>
 * PSI (Program Structure Interface) is IntelliJ's core API for parsing
 * and analyzing source code. It provides:
 * <ul>
 *   <li>Syntax tree representation of source files</li>
 *   <li>Semantic analysis (resolve references, find usages, etc.)</li>
 *   <li>Language-specific extensions (PsiJavaFile, PsiClass, etc.)</li>
 *   <li>Safe read/write access with proper locking</li>
 * </ul>
 * </p>
 *
 * <h2>Supported File Types:</h2>
 * <ul>
 *   <li><strong>Java (.java)</strong> - Full analysis (classes, methods, fields)</li>
 *   <li><strong>Kotlin (.kt)</strong> - Listed (analysis can be added)</li>
 *   <li><strong>XML (.xml)</strong> - Listed</li>
 *   <li><strong>Gradle (.gradle, .kts)</strong> - Listed</li>
 *   <li><strong>Markdown (.md)</strong> - Listed</li>
 *   <li><strong>Properties (.properties)</strong> - Listed</li>
 * </ul>
 *
 * @author Your Team
 * @version 1.0
 * @since 1.0
 */
public class CodeAnalyzerService {

    /**
     * The IntelliJ Project instance being analyzed.
     * <p>
     * This provides access to:
     * <ul>
     *   <li>Project name</li>
     *   <li>Base path (root directory)</li>
     *   <li>PSI manager</li>
     *   <li>File index</li>
     * </ul>
     * </p>
     */
    private final Project project;

    /**
     * Set of file extensions to include in the analysis.
     * <p>
     * Using a Set for O(1) lookup performance when filtering files.
     * </p>
     */
    private static final Set<String> INCLUDED_EXTENSIONS = new HashSet<>(Arrays.asList(
            "java",        // Java source files
            "kt",          // Kotlin source files
            "xml",         // XML configuration files
            "properties",  // Properties files
            "gradle",      // Gradle build files
            "kts",         // Kotlin script files (Gradle)
            "md"           // Markdown documentation
    ));

    /**
     * Set of filenames to include even if they have no extension.
     * <p>
     * Some important files like build scripts don't have extensions.
     * </p>
     */
    private static final Set<String> INCLUDED_NO_EXTENSION = new HashSet<>(Arrays.asList(
            "gradlew",
            "gradlew.bat"
    ));

    /**
     * Creates a new CodeAnalyzerService for the specified project.
     *
     * @param project The IntelliJ Project to analyze (must not be null)
     * @throws IllegalArgumentException if project is null
     */
    public CodeAnalyzerService(Project project) {
        if (project == null) {
            throw new IllegalArgumentException("Project cannot be null");
        }
        this.project = project;
    }

    /**
     * Analyzes the entire project structure and returns a hierarchical tree.
     * <p>
     * This method:
     * <ol>
     *   <li>Creates a root folder node named after the project</li>
     *   <li>Iterates through all files in the project</li>
     *   <li>Filters files based on extension and relevance</li>
     *   <li>Builds a folder hierarchy matching the file system</li>
     *   <li>Analyzes Java files to extract code elements</li>
     *   <li>Returns the complete tree structure</li>
     * </ol>
     * </p>
     *
     * <h3>Performance:</h3>
     * <p>
     * This operation can be slow for large projects (1000+ files) because it:
     * <ul>
     *   <li>Scans the entire file system</li>
     *   <li>Parses all Java files using PSI</li>
     *   <li>Extracts detailed code structure</li>
     * </ul>
     * Consider running this in a background task for large projects.
     * </p>
     *
     * @return The root FolderNode containing the entire project structure
     */
    public FolderNode analyzeProjectStructure() {
        // Execute the entire analysis in a read action to avoid EDT violations
        return ReadAction.compute(() -> {
            // Create root node named after the project
            String projectName = project.getName() != null ? project.getName() : "Project";
            FolderNode rootNode = new FolderNode(projectName);

            // Get IntelliJ services for file access and PSI
            PsiManager psiManager = PsiManager.getInstance(project);
            ProjectFileIndex fileIndex = ProjectFileIndex.getInstance(project);
            String projectBasePath = project.getBasePath();

            // If we can't determine the project path, return empty root
            if (projectBasePath == null) {
                return rootNode;
            }

            // Iterate through all project files
            fileIndex.iterateContent(virtualFile -> {
                // Skip library files (external dependencies)
                if (fileIndex.isInLibrary(virtualFile)) {
                    return true; // Continue iteration
                }

                // Get relative path from project root
                String relativePath = getRelativePath(virtualFile, projectBasePath);

                // If file should be included, add it to the tree
                if (relativePath != null && shouldIncludeFile(virtualFile)) {
                    addFileToTree(rootNode, relativePath, virtualFile, psiManager);
                }

                return true; // Continue iteration
            });

            return rootNode;
        });
    }

    /**
     * Determines whether a file should be included in the analysis.
     * <p>
     * Inclusion criteria:
     * <ul>
     *   <li>Must not be a directory</li>
     *   <li>Must have a supported extension OR be a special file (like gradlew)</li>
     * </ul>
     * </p>
     *
     * @param file The file to check
     * @return true if the file should be included, false otherwise
     */
    private boolean shouldIncludeFile(VirtualFile file) {
        // Directories are handled separately
        if (file.isDirectory()) {
            return false;
        }

        String extension = file.getExtension();
        String fileName = file.getName();

        // Check if extension is in our included list
        if (extension != null && INCLUDED_EXTENSIONS.contains(extension.toLowerCase())) {
            return true;
        }

        // Check if it's a special file without extension
        if (extension == null && INCLUDED_NO_EXTENSION.contains(fileName.toLowerCase())) {
            return true;
        }

        return false;
    }

    /**
     * Calculates the relative path of a file from the project base path.
     * <p>
     * Example:
     * <ul>
     *   <li>Project base: C:/Projects/MyApp</li>
     *   <li>File path: C:/Projects/MyApp/src/main/java/Main.java</li>
     *   <li>Result: src/main/java/Main.java</li>
     * </ul>
     * </p>
     *
     * @param file The file to get the relative path for
     * @param basePath The project base path
     * @return The relative path, or null if the file is not under the base path
     */
    private String getRelativePath(VirtualFile file, String basePath) {
        String filePath = file.getPath();

        if (filePath.startsWith(basePath)) {
            // Remove base path and leading separators
            String relative = filePath.substring(basePath.length());
            relative = relative.replaceFirst("^[/\\\\]+", "");
            return relative;
        }

        return null;
    }

    /**
     * Adds a file to the tree structure, creating intermediate folders as needed.
     * <p>
     * This method:
     * <ol>
     *   <li>Splits the relative path into parts (folders and filename)</li>
     *   <li>Navigates/creates the folder hierarchy</li>
     *   <li>Analyzes the file (if it's a Java file)</li>
     *   <li>Adds the file node to its parent folder</li>
     * </ol>
     * </p>
     *
     * <h3>Example:</h3>
     * <pre>
     * Path: "src/main/java/Main.java"
     * 1. Find or create folder "src"
     * 2. Find or create folder "main" under "src"
     * 3. Find or create folder "java" under "main"
     * 4. Analyze Main.java and add it under "java"
     * </pre>
     *
     * @param root The root folder node
     * @param relativePath The relative path of the file
     * @param virtualFile The IntelliJ VirtualFile object
     * @param psiManager The PSI manager for code analysis
     */
    private void addFileToTree(
            FolderNode root,
            String relativePath,
            VirtualFile virtualFile,
            PsiManager psiManager
    ) {
        // Split path into parts (e.g., "src/main/java/Main.java" → ["src", "main", "java", "Main.java"])
        String[] pathParts = relativePath.split("[/\\\\]");

        if (pathParts.length == 0) {
            return;
        }

        FolderNode currentFolder = root;

        // Navigate/create folder structure (all parts except the last one, which is the filename)
        for (int i = 0; i < pathParts.length - 1; i++) {
            String folderName = pathParts[i];

            // Try to find existing folder
            FolderNode childFolder = currentFolder.findChildFolder(folderName);

            // If not found, create it
            if (childFolder == null) {
                childFolder = new FolderNode(folderName);
                currentFolder.addChild(childFolder);
            }

            currentFolder = childFolder;
        }

        // Add the file (last part of the path)
        String fileName = pathParts[pathParts.length - 1];
        List<CodeElement> elements;

        // Analyze Java files to extract code structure
        if ("java".equals(virtualFile.getExtension())) {
            elements = analyzeJavaFile(virtualFile, psiManager);
        } else {
            // Other file types: just list them without analysis
            elements = new ArrayList<>();
        }

        FileNode fileNode = new FileNode(fileName, elements);
        currentFolder.addChild(fileNode);
    }

    /**
     * Analyzes a Java source file and extracts its code structure.
     * <p>
     * This method uses IntelliJ's PSI API to parse the Java file and extract:
     * <ul>
     *   <li>Package declaration</li>
     *   <li>Classes (including inner classes)</li>
     *   <li>Interfaces</li>
     *   <li>Enums</li>
     *   <li>Annotations</li>
     *   <li>Methods (with parameters)</li>
     *   <li>Fields</li>
     * </ul>
     * </p>
     *
     * @param virtualFile The Java file to analyze
     * @param psiManager The PSI manager
     * @return List of code elements found in the file (never null, but may be empty)
     */
    private List<CodeElement> analyzeJavaFile(VirtualFile virtualFile, PsiManager psiManager) {
        List<CodeElement> elements = new ArrayList<>();

        // Parse file using PSI
        PsiFile psiFile = psiManager.findFile(virtualFile);

        // Check if it's actually a Java file
        if (!(psiFile instanceof PsiJavaFile)) {
            return elements;
        }

        PsiJavaFile javaFile = (PsiJavaFile) psiFile;

        // Add package declaration
        String packageName = javaFile.getPackageName();
        if (packageName != null && !packageName.isEmpty()) {
            elements.add(new CodeElement("Package", packageName));
        }

        // Analyze all top-level classes in the file
        PsiClass[] classes = javaFile.getClasses();
        for (PsiClass psiClass : classes) {
            analyzeClass(psiClass, elements);
        }

        return elements;
    }

    /**
     * Analyzes a single class (or interface/enum) and adds its elements to the list.
     * <p>
     * This method recursively processes:
     * <ul>
     *   <li>The class itself</li>
     *   <li>All fields</li>
     *   <li>All methods</li>
     *   <li>All inner classes (recursively)</li>
     * </ul>
     * </p>
     *
     * @param psiClass The class to analyze
     * @param elements The list to add code elements to
     */
    private void analyzeClass(PsiClass psiClass, List<CodeElement> elements) {
        // Determine class type
        String classType;
        if (psiClass.isInterface()) {
            classType = "Interface";
        } else if (psiClass.isEnum()) {
            classType = "Enum";
        } else if (psiClass.isAnnotationType()) {
            classType = "Annotation";
        } else {
            classType = "Class";
        }

        // Add class element
        String className = psiClass.getName() != null ? psiClass.getName() : "Anonymous";
        elements.add(new CodeElement(classType, className));

        // Add all fields
        PsiField[] fields = psiClass.getFields();
        for (PsiField field : fields) {
            elements.add(new CodeElement("Field", field.getName()));
        }

        // Add all methods
        PsiMethod[] methods = psiClass.getMethods();
        for (PsiMethod method : methods) {
            String methodSignature = buildMethodSignature(method);
            elements.add(new CodeElement("Method", methodSignature, method));
        }

        // Recursively process inner classes
        PsiClass[] innerClasses = psiClass.getInnerClasses();
        for (PsiClass innerClass : innerClasses) {
            analyzeClass(innerClass, elements);
        }
    }

    /**
     * Builds a readable method signature including parameters.
     * <p>
     * Examples:
     * <ul>
     *   <li>main(String[] args)</li>
     *   <li>authenticate(String username, String password)</li>
     *   <li>getUserById(int id)</li>
     * </ul>
     * </p>
     *
     * @param method The PSI method
     * @return The method signature as a string
     */
    private String buildMethodSignature(PsiMethod method) {
        StringBuilder signature = new StringBuilder();
        signature.append(method.getName());
        signature.append("(");

        PsiParameter[] parameters = method.getParameterList().getParameters();
        for (int i = 0; i < parameters.length; i++) {
            if (i > 0) {
                signature.append(", ");
            }

            PsiParameter param = parameters[i];
            String typeName = param.getType().getPresentableText();
            String paramName = param.getName();

            signature.append(typeName).append(" ").append(paramName);
        }

        signature.append(")");
        return signature.toString();
    }
}

