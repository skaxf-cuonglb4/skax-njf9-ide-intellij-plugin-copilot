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
 * Factory for Service Assist tool window.
 */
public class ServiceAssistToolWindowFactory implements ToolWindowFactory {

    @Override
    public void createToolWindowContent(@NotNull Project project, @NotNull ToolWindow toolWindow) {
        ServiceAssistContent serviceAssistContent = new ServiceAssistContent(project);
        ContentFactory contentFactory = ContentFactory.getInstance();
        Content content = contentFactory.createContent(serviceAssistContent.getContentPanel(), "", false);
        toolWindow.getContentManager().addContent(content);
    }

    private static class ServiceAssistContent {
        private final JPanel contentPanel;

        public ServiceAssistContent(Project project) {
            contentPanel = new JPanel(new BorderLayout());

            // Title panel
            JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
            titlePanel.add(new JLabel("Service Assist - Service Layer Tools"));
            contentPanel.add(titlePanel, BorderLayout.NORTH);

            // Main content area
            JTextArea textArea = new JTextArea();
            textArea.setText("Service Assist Tool Window\n\n" +
                    "Features:\n" +
                    "- Service layer code generation\n" +
                    "- Business logic templates\n" +
                    "- Transaction management\n" +
                    "- Service testing tools\n\n" +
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

