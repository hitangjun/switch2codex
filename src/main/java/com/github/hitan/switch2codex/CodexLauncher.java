package com.github.hitan.switch2codex;

import com.intellij.notification.Notification;
import com.intellij.notification.NotificationType;
import com.intellij.notification.Notifications;
import com.intellij.openapi.project.Project;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

/**
 * Bridges IDEA to the Codex desktop app.
 *
 * <p>Codex's one reliable deep link is {@code codex://threads/new?path=<dir>&prompt=<text>}: it opens
 * a new chat bound to {@code path} and prefills {@code prompt} into the composer, ready to send.
 *
 * <p><b>Why not attachments:</b> the "open desktop files" channel only feeds a projectless chat, and
 * while a project is selected Codex navigates back to that project and drops the attachment. The
 * file never reaches {@code thread_attachments}, so the snippet travels as a path inside the prompt.
 */
public final class CodexLauncher {

    private static final String NOTIFICATION_GROUP = "Switch2Codex";
    private static final int MAX_PROMPT_CHARS = 6000;

    private CodexLauncher() {
    }

    /** Opens a new Codex chat in {@code workspaceDir} with {@code prompt} prefilled. */
    public static void openInCodex(Project project, Path workspaceDir, String prompt) {
        Path dir = workspaceDir != null ? workspaceDir : Path.of(System.getProperty("user.home"));
        String encodedDir = URLEncoder.encode(dir.toAbsolutePath().toString(), StandardCharsets.UTF_8);
        String encodedPrompt = URLEncoder.encode(truncate(prompt), StandardCharsets.UTF_8);
        String uri = "codex://threads/new?path=" + encodedDir + "&prompt=" + encodedPrompt;
        try {
            launchCodex(uri);
        } catch (Exception ex) {
            notifyError(project, "Could not hand off to Codex", ex);
        }
    }

    /**
     * Hands the deep link to the Windows URL handler.
     *
     * <p>{@code codex://} is registered by the Codex MSIX package, not by a classic
     * {@code HKCR\<scheme>\shell\open\command} key. {@code BrowserUtil.browse} opens the
     * configured browser instead, and {@code Desktop.browse} does not resolve this MSIX protocol
     * either, so the link goes through {@code url.dll,FileProtocolHandler}, which follows the
     * same ShellExecute path as {@code Start-Process}.
     */
    private static void launchCodex(String uri) throws IOException, InterruptedException {
        Process process = new ProcessBuilder("rundll32.exe", "url.dll,FileProtocolHandler", uri)
                .redirectErrorStream(true)
                .start();
        boolean finished = process.waitFor(5, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            return;
        }
        if (process.exitValue() != 0) {
            throw new IOException("rundll32 exited with code " + process.exitValue());
        }
    }

    /** Prompt for a selection: an {@code @} followed by the source path and line range. */
    public static String selectionPrompt(Path sourceFile, int startLine, int endLine) {
        String range = endLine > startLine ? startLine + "-" + endLine : String.valueOf(startLine);
        return "@" + sourceFile.toAbsolutePath() + ":" + range;
    }

    /** Prompt for a whole file: an {@code @} followed by its absolute path. */
    public static String filePrompt(Path sourceFile) {
        return "@" + sourceFile.toAbsolutePath();
    }


    private static String truncate(String prompt) {
        return prompt.length() <= MAX_PROMPT_CHARS ? prompt : prompt.substring(0, MAX_PROMPT_CHARS);
    }

    static void reportError(Project project, String title, Exception ex) {
        Notification notification = new Notification(
                NOTIFICATION_GROUP,
                title,
                ex.getClass().getSimpleName() + ": " + ex.getMessage(),
                NotificationType.ERROR);
        Notifications.Bus.notify(notification, project);
    }

    private static void notifyError(Project project, String title, Exception ex) {
        reportError(project, title, ex);
    }
}
