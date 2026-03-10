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
 * Factory for DB Assist tool window.
 */
public class DBAssistToolWindowFactory implements ToolWindowFactory {

    @Override
    public void createToolWindowContent(@NotNull Project project, @NotNull ToolWindow toolWindow) {
        DBAssistContent dbAssistContent = new DBAssistContent(project);
        ContentFactory contentFactory = ContentFactory.getInstance();
        Content content = contentFactory.createContent(dbAssistContent.getContentPanel(), "", false);
        toolWindow.getContentManager().addContent(content);
    }

    private static class DBAssistContent {
        private final JPanel contentPanel;

        public DBAssistContent(Project project) {
            contentPanel = new JPanel(new BorderLayout());

            // Title panel
            JPanel titlePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
            titlePanel.add(new JLabel("DB Assist - Database Management"));
            contentPanel.add(titlePanel, BorderLayout.NORTH);

            // Main content area
            JTextArea textArea = new JTextArea();
            textArea.setText("DB Assist Tool Window\n\n" +
                    "Features:\n" +
                    "- Database table browser\n" +
                    "- Table/Column Name management\n" +
                    "- Parameter Name configuration\n" +
                    "- SQL query tools\n\n" +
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

