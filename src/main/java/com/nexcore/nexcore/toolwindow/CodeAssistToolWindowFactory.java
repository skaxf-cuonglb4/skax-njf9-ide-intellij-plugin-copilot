package com.nexcore.nexcore.toolwindow;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowFactory;
import com.intellij.ui.content.Content;
import com.intellij.ui.content.ContentFactory;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import java.awt.*;

/**
 * Factory for Code Assist tool window.
 */
public class CodeAssistToolWindowFactory implements ToolWindowFactory {

    @Override
    public void createToolWindowContent(@NotNull Project project, @NotNull ToolWindow toolWindow) {
        CodeAssistContent codeAssistContent = new CodeAssistContent(project);
        ContentFactory contentFactory = ContentFactory.getInstance();
        Content content = contentFactory.createContent(codeAssistContent.getContentPanel(), "", false);
        toolWindow.getContentManager().addContent(content);
    }

    private static class CodeAssistContent {
        private final JPanel contentPanel;

        public CodeAssistContent(Project project) {
            contentPanel = new JPanel(new BorderLayout());

            // Title panel
            JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
            titlePanel.add(new JLabel("Code Assist - Code Generation Tools"));
            contentPanel.add(titlePanel, BorderLayout.NORTH);

            // Main content area
            JTextArea textArea = new JTextArea();
            textArea.setText("Code Assist Tool Window\n\n" +
                    "Features:\n" +
                    "- Code templates\n" +
                    "- Boilerplate generation\n" +
                    "- Refactoring tools\n" +
                    "- Code quality checks\n\n" +
                    "Project: " + (project != null ? project.getName() : "N/A"));
            textArea.setEditable(false);
            JScrollPane scrollPane = new JScrollPane(textArea);
            contentPanel.add(scrollPane, BorderLayout.CENTER);
        }

        public JPanel getContentPanel() {
            return contentPanel;
        }
    }
}

