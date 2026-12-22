package com.github.hitan.switch2codex;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.vfs.VirtualFile;

import java.nio.file.Path;

/**
 * "Open in Codex" for the editor context menu and the project view.
 *
 * <p>Starts a new Codex chat in the containing project and prefills a prompt pointing at the file,
 * so the agent opens it with its own file tools.
 */
public final class OpenFileInCodexAction extends AnAction {

    @Override
    public void actionPerformed(AnActionEvent event) {
        var project = event.getProject();
        VirtualFile file = resolveFile(event);
        if (project == null || file == null) {
            return;
        }
        Path workspace = project.getBasePath() == null
                ? Path.of(file.getParent().getPath())
                : Path.of(project.getBasePath());
        CodexLauncher.openInCodex(
                project, workspace, CodexLauncher.filePrompt(Path.of(file.getPath())));
    }

    @Override
    public void update(AnActionEvent event) {
        event.getPresentation().setEnabledAndVisible(resolveFile(event) != null);
    }

    private static VirtualFile resolveFile(AnActionEvent event) {
        VirtualFile[] files = event.getData(CommonDataKeys.VIRTUAL_FILE_ARRAY);
        if (files != null) {
            for (VirtualFile file : files) {
                if (file != null && !file.isDirectory()) {
                    return file;
                }
            }
        }
        VirtualFile single = event.getData(CommonDataKeys.VIRTUAL_FILE);
        return single != null && !single.isDirectory() ? single : null;
    }
}
