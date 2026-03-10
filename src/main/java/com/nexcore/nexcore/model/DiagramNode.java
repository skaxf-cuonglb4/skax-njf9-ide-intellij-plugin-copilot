package com.nexcore.nexcore.model;

import com.intellij.psi.PsiMethod;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a node in the interactive diagram.
 * Each node represents a method, class, or operation in the call graph.
 */
public class DiagramNode {
    private String title;
    private String signature;
    private NodeType type;
    private List<String> details;
    private List<DiagramNode> children;
    private PsiMethod psiMethod;

    // Position and size
    private int x, y;
    private int width = 200;
    private int height = 80;

    // State
    private boolean expanded = true;
    private boolean hasSqlQuery = false;
    private boolean hasNetworkCall = false;

    public enum NodeType {
        ENTRY_POINT,      // Starting method
        METHOD_CALL,      // Called method
        SQL_OPERATION,    // Database operation
        EXTERNAL_CALL,    // External API/service
        CONDITION,        // If/else logic
        LOOP,             // Loop operation
        EXCEPTION         // Exception handling
    }

    public DiagramNode(String title, String signature, NodeType type) {
        this.title = title;
        this.signature = signature;
        this.type = type;
        this.details = new ArrayList<>();
        this.children = new ArrayList<>();
    }

    public void addDetail(String detail) {
        details.add(detail);
        updateHeight();
    }

    public void addChild(DiagramNode child) {
        children.add(child);
    }

    private void updateHeight() {
        if (expanded) {
            height = 80 + (details.size() * 18);
        } else {
            height = 80;
        }
    }

    public boolean containsPoint(int px, int py) {
        return px >= x && px <= x + width && py >= y && py <= y + height;
    }

    // Getters and setters
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getSignature() { return signature; }
    public void setSignature(String signature) { this.signature = signature; }

    public NodeType getType() { return type; }
    public void setType(NodeType type) { this.type = type; }

    public List<String> getDetails() { return details; }
    public List<DiagramNode> getChildren() { return children; }

    public int getX() { return x; }
    public int getY() { return y; }
    public void setPosition(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public int getWidth() { return width; }
    public void setWidth(int width) { this.width = width; }

    public int getHeight() { return height; }
    public void setHeight(int height) { this.height = height; }

    public boolean isExpanded() { return expanded; }
    public void setExpanded(boolean expanded) {
        this.expanded = expanded;
        updateHeight();
    }

    public boolean hasSqlQuery() { return hasSqlQuery; }
    public void setHasSqlQuery(boolean hasSqlQuery) { this.hasSqlQuery = hasSqlQuery; }

    public boolean hasNetworkCall() { return hasNetworkCall; }
    public void setHasNetworkCall(boolean hasNetworkCall) { this.hasNetworkCall = hasNetworkCall; }

    public PsiMethod getPsiMethod() { return psiMethod; }
    public void setPsiMethod(PsiMethod psiMethod) { this.psiMethod = psiMethod; }
}

