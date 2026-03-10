package com.nexcore.nexcore.model;

import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiMethod;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a structured component within a method's code flow.
 * This model represents the AST (Abstract Syntax Tree) of a method,
 * where each block (try/catch, if, loop, etc.) is a component.
 *
 * <p>This is used for detailed method-level diagrams showing internal structure.</p>
 *
 * @author Your Team
 * @version 1.0
 * @since 1.0
 */
public class MethodComponent {

    /**
     * Type of component (method, try_catch, if, for, while, etc.)
     */
    private final ComponentType type;

    /**
     * Name or description of the component
     */
    private final String name;

    /**
     * Child components (for nested structures)
     */
    private final List<MethodComponent> children;

    /**
     * PSI element reference (for navigation)
     */
    private PsiElement psiElement;

    /**
     * Additional metadata (SQL queries, API calls, etc.)
     */
    private String metadata;

    /**
     * The class that owns / declares this component.
     * For MAIN components, this is the main class name.
     * For EXTERNAL components (METHOD_CALL), this is the external class name.
     */
    private String owningClass;

    /**
     * Ownership type: whether this component belongs to the main class or an external class.
     */
    public enum OwnershipType {
        MAIN,       // Belongs to the main class being analyzed
        EXTERNAL    // Belongs to an external class (service, DAO, etc.)
    }

    /** Ownership type of this component. Default is MAIN. */
    private OwnershipType ownershipType = OwnershipType.MAIN;

    /**
     * Whether this external METHOD_CALL has been expanded (body parsed and added as children).
     * Only meaningful for EXTERNAL ownershipType METHOD_CALL nodes.
     */
    private boolean expanded = false;

    /**
     * Component type enumeration
     */
    public enum ComponentType {
        METHOD,              // Method declaration
        TRY_BLOCK,           // Try block (code inside try {})
        CATCH_BLOCK,         // Catch block (per catch clause)
        FINALLY_BLOCK,       // Finally block
        IF_CONDITION,        // If statement
        ELSE_IF_CONDITION,   // Else-if statement (same level as IF, not nested)
        ELSE_BLOCK,          // Else block (same level as IF, not nested)
        FOR_LOOP,            // For loop
        WHILE_LOOP,          // While loop
        SWITCH,              // Switch statement
        METHOD_CALL,         // Method invocation (external class call)
        SQL_QUERY,           // Database query
        ASSIGNMENT,          // Variable assignment
        RETURN,              // Return statement
        THROW,               // Throw statement
        STATEMENT,            // Generic statement
        INTERNAL_METHOD_CALL
    }

    /**
     * Creates a new MethodComponent.
     *
     * @param type The component type
     * @param name The component name/description
     */
    public MethodComponent(ComponentType type, String name) {
        this.type = type;
        this.name = name;
        this.children = new ArrayList<>();
    }

    /**
     * Creates a new MethodComponent with PSI element.
     *
     * @param type The component type
     * @param name The component name/description
     * @param psiElement The PSI element reference
     */
    public MethodComponent(ComponentType type, String name, PsiElement psiElement) {
        this(type, name);
        this.psiElement = psiElement;
    }

    /**
     * Adds a child component.
     *
     * @param child The child component to add
     */
    public void addChild(MethodComponent child) {
        this.children.add(child);
    }

    /**
     * Gets the component type.
     *
     * @return The component type
     */
    public ComponentType getType() {
        return type;
    }

    /**
     * Gets the component name.
     *
     * @return The component name
     */
    public String getName() {
        return name;
    }

    /**
     * Gets the child components.
     *
     * @return List of child components
     */
    public List<MethodComponent> getChildren() {
        return children;
    }

    /**
     * Gets the PSI element reference.
     *
     * @return The PSI element, or null if not set
     */
    public PsiElement getPsiElement() {
        return psiElement;
    }

    /**
     * Sets the PSI element reference.
     *
     * @param psiElement The PSI element
     */
    public void setPsiElement(PsiElement psiElement) {
        this.psiElement = psiElement;
    }

    /**
     * Gets the metadata.
     *
     * @return The metadata string
     */
    public String getMetadata() {
        return metadata;
    }

    /**
     * Sets the metadata (SQL, API endpoint, etc.).
     *
     * @param metadata The metadata string
     */
    public void setMetadata(String metadata) {
        this.metadata = metadata;
    }

    /**
     * Checks if this component has children.
     *
     * @return true if has children
     */
    public boolean hasChildren() {
        return !children.isEmpty();
    }

    /** Gets the owning class name. */
    public String getOwningClass() { return owningClass; }

    /** Sets the owning class name. */
    public void setOwningClass(String owningClass) { this.owningClass = owningClass; }

    /** Gets the ownership type. */
    public OwnershipType getOwnershipType() { return ownershipType; }

    /** Sets the ownership type. */
    public void setOwnershipType(OwnershipType ownershipType) { this.ownershipType = ownershipType; }

    /** Returns true if this external METHOD_CALL has been expanded. */
    public boolean isExpanded() { return expanded; }

    /** Sets the expanded flag. */
    public void setExpanded(boolean expanded) { this.expanded = expanded; }

    public int getEstimatedHeight(int callerIndex, int nestLevel) {
        // Base height for a simple statement
        int height = 35;

        // If this component has children (like IF, TRY, LOOP), add header + children
        if (hasChildren()) {
            height += 5; // spacing after header
            for (MethodComponent child : getChildren()) {
                height += child.getEstimatedHeight(callerIndex, nestLevel + 1);
            }
        }

        return height;
    }


    @Override
    public String toString() {
        return type + ": " + name + (metadata != null ? " [" + metadata + "]" : "");
    }
}

