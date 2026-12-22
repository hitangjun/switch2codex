package com.github.hitan.switch2codex;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.vfs.VirtualFile;

import java.nio.file.Path;

/**
 * Sends the current editor selection to Codex.
 *
 * <p>The prefilled prompt is just the source path and line range; the agent reads the file itself.
 */
public final class SendSelectionToCodexAction extends AnAction {

    @Override
    public void actionPerformed(AnActionEvent event) {
        var project = event.getProject();
        Editor editor = event.getData(CommonDataKeys.EDITOR);
        VirtualFile file = event.getData(CommonDataKeys.VIRTUAL_FILE);
        if (project == null || editor == null || file == null) {
            return;
        }
        int startLine = editor.getSelectionModel().getSelectionStartPosition().line + 1;
        int endLine = editor.getSelectionModel().getSelectionEndPosition().line + 1;
        Path source = Path.of(file.getPath());

        Path workspace = project.getBasePath() == null
                ? source.getParent()
                : Path.of(project.getBasePath());
        CodexLauncher.openInCodex(
                project, workspace, CodexLauncher.selectionPrompt(source, startLine, endLine));
    }

    @Override
    public void update(AnActionEvent event) {
        Editor editor = event.getData(CommonDataKeys.EDITOR);
        boolean hasSelection = editor != null
                && editor.getSelectionModel().hasSelection()
                && editor.getSelectionModel().getSelectedText() != null
                && !editor.getSelectionModel().getSelectedText().isBlank();
        event.getPresentation().setEnabledAndVisible(hasSelection);
    }

}
