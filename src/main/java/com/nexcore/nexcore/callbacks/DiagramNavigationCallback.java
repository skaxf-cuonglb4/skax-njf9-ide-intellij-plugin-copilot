package com.nexcore.nexcore.callbacks;

import com.nexcore.nexcore.model.DiagramNode;

/**
 * Callback interface for diagram navigation events.
 * Allows the diagram panel to communicate with the tool window content manager.
 */
public interface DiagramNavigationCallback {
    /**
     * Called when user wants to return from diagram view to code tree.
     */
    void onBackToCodeTree();

    /**
     * Called when user clicks on a diagram node.
     */
    void onNodeSelected(DiagramNode node);
}

