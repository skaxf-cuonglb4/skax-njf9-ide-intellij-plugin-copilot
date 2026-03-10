package com.nexcore.nexcore.actions;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

/**
 * Action to open a file in Design view.
 * Shows up in right-click context menu on Java files.
 */
public class OpenDesignViewAction extends AnAction {

    private static final Logger LOG = Logger.getInstance(OpenDesignViewAction.class);

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.EDT;
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        VirtualFile file = e.getData(CommonDataKeys.VIRTUAL_FILE);

        LOG.info("OpenDesignViewAction triggered - Project: " + project + ", File: " + (file != null ? file.getName() : "null"));

        if (project != null && file != null) {
            LOG.info("Opening file in editor: " + file.getPath());
            // Open the file in the editor - IntelliJ will use our DesignEditorProvider
            FileEditorManager.getInstance(project).openFile(file, true);
        } else {
            LOG.warn("Cannot open design view - project or file is null");
        }
    }

    @Override
    public void update(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        VirtualFile file = e.getData(CommonDataKeys.VIRTUAL_FILE);

        // Only show this action for Java files
        boolean enabled = project != null && file != null && file.getName().endsWith(".java");

        LOG.info("OpenDesignViewAction.update() - enabled: " + enabled + ", file: " + (file != null ? file.getName() : "null"));

        e.getPresentation().setEnabledAndVisible(enabled);
        e.getPresentation().setText("Open Design View");
        e.getPresentation().setDescription("Open this file in design editor");
    }
}

