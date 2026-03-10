package com.nexcore.nexcore.model;

import com.intellij.psi.PsiClass;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents diagram data for an entire class.
 * Contains all methods with their internal component structures.
 *
 * @author Your Team
 * @version 1.0
 * @since 1.0
 */
public class ClassDiagramData {

    /**
     * The class name
     */
    private final String className;

    /**
     * The PSI class reference
     */
    private final PsiClass psiClass;

    /**
     * List of method components (each method is a top-level component)
     */
    private final List<MethodComponent> methods;

    /**
     * Creates a new ClassDiagramData.
     *
     * @param className The class name
     * @param psiClass The PSI class reference
     */
    public ClassDiagramData(String className, PsiClass psiClass) {
        this.className = className;
        this.psiClass = psiClass;
        this.methods = new ArrayList<>();
    }

    /**
     * Adds a method component.
     *
     * @param methodComponent The method component to add
     */
    public void addMethod(MethodComponent methodComponent) {
        this.methods.add(methodComponent);
    }

    /**
     * Gets the class name.
     *
     * @return The class name
     */
    public String getClassName() {
        return className;
    }

    /**
     * Gets the PSI class reference.
     *
     * @return The PSI class
     */
    public PsiClass getPsiClass() {
        return psiClass;
    }

    /**
     * Gets all method components.
     *
     * @return List of method components
     */
    public List<MethodComponent> getMethods() {
        return methods;
    }
}

