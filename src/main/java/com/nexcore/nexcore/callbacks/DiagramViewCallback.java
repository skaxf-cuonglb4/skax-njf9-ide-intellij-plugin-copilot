package com.nexcore.nexcore.callbacks;

import com.intellij.psi.PsiClass;
import com.intellij.psi.PsiMethod;

/**
 * Callback interface for diagram view requests from CodeTreePanel.
 */
public interface DiagramViewCallback {
    /**
     * Called when user wants to view a diagram for a method.
     */
    void onShowDiagram(PsiMethod method);

    /**
     * Called when user wants to view a diagram for an entire class.
     */
    void onShowClassDiagram(PsiClass psiClass);
}

