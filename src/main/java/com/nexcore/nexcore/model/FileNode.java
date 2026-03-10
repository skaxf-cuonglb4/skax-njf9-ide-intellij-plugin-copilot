package com.nexcore.nexcore.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents a file node in the project structure tree.
 * <p>
 * A FileNode is a leaf node that cannot contain children. It represents
 * an actual file in the project and may contain code elements (for analyzed
 * source files like Java files).
 * </p>
 *
 * <h2>Why we use this:</h2>
 * <ul>
 *   <li>Leaf Pattern: Terminal node in the tree structure (Composite Pattern)</li>
 *   <li>Code Analysis: Stores analyzed code elements for source files</li>
 *   <li>Type Safety: Distinguishes files from folders at compile time</li>
 * </ul>
 *
 * <h2>Examples:</h2>
 * <pre>
 * // Simple file with no analysis
 * FileNode readme = new FileNode("README.md");
 *
 * // Java file with code elements
 * List&lt;CodeElement&gt; elements = Arrays.asList(
 *     new CodeElement("Package", "com.example.demo1"),
 *     new CodeElement("Class", "Main"),
 *     new CodeElement("Method", "main(String[] args)")
 * );
 * FileNode javaFile = new FileNode("Main.java", elements);
 * </pre>
 *
 * @author Your Team
 * @version 1.0
 * @since 1.0
 */
public class FileNode extends TreeNode {

    /**
     * The list of code elements within this file.
     * <p>
     * For non-source files (like README.md, config files), this will be empty.
     * For analyzed Java files, this contains packages, classes, methods, and fields.
     * </p>
     */
    private final List<CodeElement> elements;

    /**
     * Creates a new FileNode with the specified name and no code elements.
     * <p>
     * This constructor is used for non-source files that don't need analysis
     * (e.g., configuration files, documentation, build files).
     * </p>
     *
     * @param name The file name (e.g., "README.md", "build.gradle")
     * @throws IllegalArgumentException if name is null or empty
     */
    public FileNode(String name) {
        super(name);
        this.elements = new ArrayList<>();
    }

    /**
     * Creates a new FileNode with the specified name and code elements.
     * <p>
     * This constructor is used for analyzed source files (like Java files)
     * where we want to display the internal structure (classes, methods, fields).
     * </p>
     *
     * @param name The file name (e.g., "AuthenticationService.java")
     * @param elements The list of code elements found in this file (can be empty, but not null)
     * @throws IllegalArgumentException if name is null/empty or elements is null
     */
    public FileNode(String name, List<CodeElement> elements) {
        super(name);
        if (elements == null) {
            throw new IllegalArgumentException("Elements list cannot be null");
        }
        this.elements = new ArrayList<>(elements);
    }

    /**
     * Returns an unmodifiable view of the code elements in this file.
     * <p>
     * For non-source files, this will return an empty list.
     * For analyzed Java files, this contains the code structure.
     * </p>
     *
     * @return An unmodifiable list of code elements (never null, but may be empty)
     */
    public List<CodeElement> getElements() {
        return Collections.unmodifiableList(elements);
    }

    /**
     * Gets the number of code elements in this file.
     *
     * @return The number of elements (0 for non-analyzed files)
     */
    public int getElementCount() {
        return elements.size();
    }

    /**
     * Checks if this file has any code elements.
     *
     * @return true if this file has been analyzed and contains elements, false otherwise
     */
    public boolean hasElements() {
        return !elements.isEmpty();
    }

    /**
     * Always returns false because this is a file node (leaf), not a folder.
     *
     * @return false
     */
    @Override
    public boolean isFolder() {
        return false;
    }

    /**
     * Gets the file extension from the filename.
     * <p>
     * Examples:
     * <ul>
     *   <li>"Main.java" → "java"</li>
     *   <li>"build.gradle.kts" → "kts"</li>
     *   <li>"README" → "" (empty string)</li>
     * </ul>
     * </p>
     *
     * @return The file extension (lowercase), or empty string if no extension
     */
    public String getExtension() {
        int lastDot = name.lastIndexOf('.');
        if (lastDot > 0 && lastDot < name.length() - 1) {
            return name.substring(lastDot + 1).toLowerCase();
        }
        return "";
    }

    /**
     * Checks if this is a Java source file.
     *
     * @return true if the filename ends with ".java"
     */
    public boolean isJavaFile() {
        return "java".equals(getExtension());
    }

    /**
     * Checks if this is a Kotlin source file.
     *
     * @return true if the filename ends with ".kt"
     */
    public boolean isKotlinFile() {
        return "kt".equals(getExtension());
    }

    /**
     * Returns a string representation of this file.
     * <p>
     * Format: "FileNode[name, elementCount]"
     * </p>
     *
     * @return A formatted string
     */
    @Override
    public String toString() {
        return "FileNode[" + name + ", " + elements.size() + " elements]";
    }
}

