package ua.fpga;

import java.io.IOException;
import java.nio.file.*;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.*;

final class Testbench extends MessageDialog {
    private final String[] files;
    private String selected;

    private Testbench(Shell shell, Path root, String[] files) {
        super(shell, "Simulate Testbench", null,
            root + "\n\nRun make sim TB=<module> using this Makefile.\nChoose a file named after its top module.",
            QUESTION, new String[]{"Run", "Cancel"}, 0);
        this.files = files;
    }

    protected Control createCustomArea(Composite parent) {
        var combo = new Combo(parent, SWT.READ_ONLY | SWT.DROP_DOWN);
        combo.setLayoutData(new GridData(SWT.FILL,SWT.CENTER,true,false));
        combo.setItems(files);
        combo.select(0);
        selected = files[0];
        combo.addListener(SWT.Selection, event -> selected = combo.getText());
        return combo;
    }

    static String choose(Shell shell, Path root) {
        Path dir = root.resolve("tb");
        String[] files = {};
        if (Files.isDirectory(dir)) {
            try (var paths = Files.list(dir)) {
                files = paths.filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .filter(name -> name.matches("[A-Za-z_][A-Za-z0-9_]*\\.s?v"))
                    .sorted().toArray(String[]::new);
            } catch (IOException | java.io.UncheckedIOException ex) {
                MessageDialog.openError(shell,"Simulate Testbench",ex.toString());
                return null;
            }
        }
        if (files.length == 0) {
            MessageDialog.openInformation(shell,"Simulate Testbench",
                "Add a file such as tb_clock.v or tb_clock.sv in " + dir + "\nUse Simulate for the default testbench.");
            return null;
        }
        var dialog = new Testbench(shell,root,files);
        if (dialog.open()!=0) return null;
        String module = dialog.selected.split("\\.")[0];
        if (Files.exists(dir.resolve(module+".v")) && Files.exists(dir.resolve(module+".sv"))) {
            MessageDialog.openError(shell,"Simulate Testbench","Both .v and .sv files use TB="+module+". Give them distinct names.");
            return null;
        }
        return module;
    }
}
