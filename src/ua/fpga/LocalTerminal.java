package ua.fpga;

import java.nio.file.Path;
import java.util.HashMap;
import org.eclipse.core.commands.*;
import org.eclipse.core.runtime.Platform;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.ui.handlers.HandlerUtil;
import org.eclipse.ui.IFileEditorInput;
import org.eclipse.terminal.view.core.ITerminalService;
import static org.eclipse.terminal.view.core.ITerminalsConnectorConstants.*;
import org.osgi.framework.FrameworkUtil;

public final class LocalTerminal extends AbstractHandler {
    public Object execute(ExecutionEvent event) throws ExecutionException {
        var shell = HandlerUtil.getActiveWorkbenchWindowChecked(event).getShell();
        var editor = HandlerUtil.getActiveEditor(event);
        Path cwd = Make.root(editor);
        if (cwd == null && editor != null && editor.getEditorInput() instanceof IFileEditorInput input) {
            var location = input.getFile().getProject().getLocation();
            if (location != null) cwd = location.toFile().toPath();
        }
        if (cwd == null) cwd = Path.of(System.getProperty("user.home"));
        if (Platform.getBundle("org.eclipse.terminal.connector.local") == null ||
                Platform.getBundle("org.eclipse.terminal.view.ui") == null) {
            MessageDialog.openInformation(shell,"Local Terminal","Install Eclipse Terminal with the Local connector and restart Eclipse.");
            return null;
        }
        try {
            Launcher.open(cwd, shell);
        } catch (RuntimeException | LinkageError ex) {
            Platform.getLog(LocalTerminal.class).error("Cannot open local terminal",ex);
            MessageDialog.openError(shell,"Local Terminal",ex.toString());
        }
        return null;
    }

    private static class Launcher {
        static void open(Path cwd, org.eclipse.swt.widgets.Shell shell) {
            var context = FrameworkUtil.getBundle(LocalTerminal.class).getBundleContext();
            var ref = context.getServiceReference(ITerminalService.class);
            var service = ref == null ? null : context.getService(ref);
            if (service == null) throw new IllegalStateException("Eclipse Terminal service is unavailable.");
            var display = shell.getDisplay();
            try {
                var props = new HashMap<String,Object>();
                props.put(PROP_DELEGATE_ID, "org.eclipse.terminal.connector.local.launcher.local");
                props.put(PROP_PROCESS_WORKING_DIR, cwd.toString());
                props.put(PROP_TITLE, "Local • " + cwd.getFileName());
                props.put(PROP_FORCE_NEW, true);
                var env = new ProcessBuilder();
                Settings.configure(env);
                props.put(PROP_PROCESS_ENVIRONMENT,new String[]{"PATH="+env.environment().get("PATH")});
                props.put(PROP_PROCESS_MERGE_ENVIRONMENT,true);
                service.openConsole(props).whenComplete((result,error) -> {
                    if (error != null && !display.isDisposed()) display.asyncExec(() -> {
                        if (!shell.isDisposed()) MessageDialog.openError(shell,"Local Terminal",error.toString());
                    });
                });
            } finally {
                context.ungetService(ref);
            }
        }
    }
}
