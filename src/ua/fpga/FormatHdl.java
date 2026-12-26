package ua.fpga;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.nio.charset.StandardCharsets;
import org.eclipse.core.commands.*;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.dialogs.ProgressMonitorDialog;
import org.eclipse.jface.text.*;
import org.eclipse.ui.handlers.HandlerUtil;
import org.eclipse.ui.texteditor.ITextEditor;

public class FormatHdl extends AbstractHandler {
    public Object execute(ExecutionEvent event) {
        var shell = HandlerUtil.getActiveShell(event);
        if (!(HandlerUtil.getActiveEditor(event) instanceof ITextEditor editor)
                || !editor.getEditorInput().getName().matches("(?i).*\\.s?vh?")
                || !editor.isEditable()) {
            MessageDialog.openInformation(shell,"Format HDL","Open an editable Verilog or SystemVerilog file.");
            return null;
        }
        var doc = editor.getDocumentProvider().getDocument(editor.getEditorInput());
        String source = doc.get();
        if (source.isBlank()) return null;
        var selection = (ITextSelection)editor.getSelectionProvider().getSelection();
        var result = new AtomicReference<String>();
        try {
            String exe = Settings.tool("verible-verilog-format");
            new ProgressMonitorDialog(shell).run(true,false,monitor -> {
                monitor.beginTask("Formatting HDL", -1);
                try {
                    result.set(format(exe, source));
                } catch (Exception ex) {
                    throw new java.lang.reflect.InvocationTargetException(ex);
                } finally {
                    monitor.done();
                }
            });
            if (!source.equals(doc.get())) throw new IllegalStateException("Document changed during formatting.");
            String formatted = result.get().replace("\n", TextUtilities.getDefaultLineDelimiter(doc));
            if (!source.equals(formatted)) {
                int line = selection.getStartLine();
                int col = selection.getOffset() - doc.getLineOffset(line);
                doc.replace(0,source.length(),formatted);
                var target = doc.getLineInformation(Math.min(line,doc.getNumberOfLines()-1));
                editor.selectAndReveal(target.getOffset()+Math.min(col,target.getLength()),0);
            }
        } catch (Exception ex) {
            var cause = ex.getCause()==null ? ex : ex.getCause();
            MessageDialog.openError(shell,"Format HDL",cause.toString());
        }
        return null;
    }

    static String format(String exe, String source) throws Exception {
        var p = new ProcessBuilder(exe,"--indentation_spaces=4","--wrap_spaces=4",
            "--column_limit=100","--failsafe_success=false","-").start();
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            try {
                var out = pool.submit(() -> p.getInputStream().readAllBytes());
                var err = pool.submit(() -> p.getErrorStream().readAllBytes());
                var input = pool.submit(() -> {
                    try (var stream = p.getOutputStream()) {
                        stream.write(source.replace("\r\n","\n").getBytes(StandardCharsets.UTF_8));
                    }
                    return null;
                });
                if (!p.waitFor(10,TimeUnit.SECONDS)) throw new TimeoutException("Verible timed out");
                if (p.exitValue()!=0) throw new java.io.IOException(new String(err.get(),StandardCharsets.UTF_8));
                input.get();
                String text = new String(out.get(),StandardCharsets.UTF_8).replace("\r\n","\n");
                if (text.isBlank()) throw new java.io.IOException("Empty Verible output");
                return !source.endsWith("\n") && text.endsWith("\n") ? text.substring(0,text.length()-1) : text;
            } finally {
                p.destroyForcibly();
            }
        }
    }
}
