package com.nexcore.nexcore.model;

/**
 * Abstract base class representing a node in the project structure tree.
 * <p>
 * This is the parent class for both {@link FolderNode} and {@link FileNode}.
 * It provides the common functionality of having a name and being part of
 * a hierarchical tree structure.
 * </p>
 *
 * <h2>Why we use this:</h2>
 * <ul>
 *   <li>Polymorphism: Allows treating folders and files uniformly</li>
 *   <li>Hierarchy: Models the actual file system structure</li>
 *   <li>Type Safety: Compile-time checking of node types</li>
 * </ul>
 *
 * <h2>Design Pattern:</h2>
 * <p>
 * This implements the <strong>Composite Pattern</strong>, where:
 * <ul>
 *   <li>TreeNode is the Component</li>
 *   <li>FolderNode is the Composite (can contain children)</li>
 *   <li>FileNode is the Leaf (cannot contain children)</li>
 * </ul>
 * </p>
 *
 * @see FolderNode
 * @see FileNode
 * @author Your Team
 * @version 1.0
 * @since 1.0
 */
public abstract class TreeNode {

    /**
     * The name of this node (folder name or file name).
     * <p>
     * Examples:
     * <ul>
     *   <li>For root: "MyProject"</li>
     *   <li>For folder: "src" or "main" or "java"</li>
     *   <li>For file: "AuthenticationService.java"</li>
     * </ul>
     * </p>
     */
    protected final String name;

    /**
     * Creates a new TreeNode with the specified name.
     *
     * @param name The name of this node (must not be null or empty)
     * @throws IllegalArgumentException if name is null or empty
     */
    protected TreeNode(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Node name cannot be null or empty");
        }
        this.name = name;
    }

    /**
     * Gets the name of this node.
     *
     * @return The node name (never null or empty)
     */
    public String getName() {
        return name;
    }

    /**
     * Checks if this node is a folder.
     * <p>
     * This is a convenience method to avoid instanceof checks.
     * </p>
     *
     * @return true if this is a FolderNode, false if this is a FileNode
     */
    public abstract boolean isFolder();

    /**
     * Returns a string representation of this node.
     *
     * @return The node's name
     */
    @Override
    public String toString() {
        return name;
    }
}

