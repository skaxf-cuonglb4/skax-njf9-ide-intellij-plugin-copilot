package com.nexcore.nexcore.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents a folder (directory) node in the project structure tree.
 * <p>
 * A FolderNode can contain multiple children, which can be either other folders
 * or files. This class models the hierarchical directory structure of a project.
 * </p>
 *
 * <h2>Why we use this:</h2>
 * <ul>
 *   <li>Hierarchy Modeling: Accurately represents nested folder structures</li>
 *   <li>Container Pattern: Acts as a container for other nodes (Composite Pattern)</li>
 *   <li>Navigation: Allows traversing the entire project structure</li>
 * </ul>
 *
 * <h2>Example Structure:</h2>
 * <pre>
 * FolderNode("src")
 *   ├─ FolderNode("main")
 *   │    ├─ FolderNode("java")
 *   │    │    └─ FileNode("Main.java")
 *   │    └─ FolderNode("resources")
 *   └─ FolderNode("test")
 * </pre>
 *
 * @author Your Team
 * @version 1.0
 * @since 1.0
 */
public class FolderNode extends TreeNode {

    /**
     * The list of child nodes (folders and files) contained in this folder.
     * <p>
     * This list is mutable to allow building the tree incrementally.
     * Use {@link #getChildren()} to get an unmodifiable view.
     * </p>
     */
    private final List<TreeNode> children;

    /**
     * Creates a new FolderNode with the specified name and no children.
     *
     * @param name The name of this folder (e.g., "src", "main", "java")
     * @throws IllegalArgumentException if name is null or empty
     */
    public FolderNode(String name) {
        super(name);
        this.children = new ArrayList<>();
    }

    /**
     * Creates a new FolderNode with the specified name and initial children.
     * <p>
     * This constructor is useful when building the tree in one pass.
     * </p>
     *
     * @param name The name of this folder
     * @param children The initial list of children (can be empty, but not null)
     * @throws IllegalArgumentException if name is null/empty or children is null
     */
    public FolderNode(String name, List<TreeNode> children) {
        super(name);
        if (children == null) {
            throw new IllegalArgumentException("Children list cannot be null");
        }
        this.children = new ArrayList<>(children);
    }

    /**
     * Adds a child node (folder or file) to this folder.
     * <p>
     * This method is used when building the tree structure incrementally.
     * </p>
     *
     * @param child The node to add (must not be null)
     * @throws IllegalArgumentException if child is null
     */
    public void addChild(TreeNode child) {
        if (child == null) {
            throw new IllegalArgumentException("Child node cannot be null");
        }
        children.add(child);
    }

    /**
     * Returns an unmodifiable view of this folder's children.
     * <p>
     * This prevents external modification of the internal list while still
     * allowing read access for tree traversal and display.
     * </p>
     *
     * @return An unmodifiable list of child nodes (never null, but may be empty)
     */
    public List<TreeNode> getChildren() {
        return Collections.unmodifiableList(children);
    }

    /**
     * Returns the mutable children list for internal use.
     * <p>
     * This method is package-private and should only be used by classes
     * in the model package that need to build the tree structure.
     * </p>
     *
     * @return The mutable children list
     */
    List<TreeNode> getMutableChildren() {
        return children;
    }

    /**
     * Gets the number of children in this folder.
     *
     * @return The number of child nodes (0 or more)
     */
    public int getChildCount() {
        return children.size();
    }

    /**
     * Checks if this folder has any children.
     *
     * @return true if this folder contains at least one child, false if empty
     */
    public boolean hasChildren() {
        return !children.isEmpty();
    }

    /**
     * Always returns true because this is a folder node.
     *
     * @return true
     */
    @Override
    public boolean isFolder() {
        return true;
    }

    /**
     * Finds a child folder with the specified name.
     * <p>
     * This is a convenience method for navigating the tree structure.
     * </p>
     *
     * @param folderName The name of the folder to find
     * @return The FolderNode with the matching name, or null if not found
     */
    public FolderNode findChildFolder(String folderName) {
        for (TreeNode child : children) {
            if (child instanceof FolderNode && child.getName().equals(folderName)) {
                return (FolderNode) child;
            }
        }
        return null;
    }

    /**
     * Returns a string representation of this folder.
     * <p>
     * Format: "FolderNode[name, childCount]"
     * </p>
     *
     * @return A formatted string
     */
    @Override
    public String toString() {
        return "FolderNode[" + name + ", " + children.size() + " children]";
    }
}

