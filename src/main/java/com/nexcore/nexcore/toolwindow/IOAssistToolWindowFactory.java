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
 * Factory for IO Assist tool window.
 */
public class IOAssistToolWindowFactory implements ToolWindowFactory {

    @Override
    public void createToolWindowContent(@NotNull Project project, @NotNull ToolWindow toolWindow) {
        IOAssistContent ioAssistContent = new IOAssistContent(project);
        ContentFactory contentFactory = ContentFactory.getInstance();
        Content content = contentFactory.createContent(ioAssistContent.getContentPanel(), "", false);
        toolWindow.getContentManager().addContent(content);
    }

    private static class IOAssistContent {
        private final JPanel contentPanel;

        public IOAssistContent(Project project) {
            contentPanel = new JPanel(new BorderLayout());

            // Title panel
            JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
            titlePanel.add(new JLabel("IO Assist - Input/Output Management"));
            contentPanel.add(titlePanel, BorderLayout.NORTH);

            // Main content area
            JTextArea textArea = new JTextArea();
            textArea.setText("IO Assist Tool Window\n\n" +
                    "Features:\n" +
                    "- File I/O operations\n" +
                    "- Stream management\n" +
                    "- Data transfer utilities\n" +
                    "- Configuration tools\n\n" +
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

