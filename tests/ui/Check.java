package verify;

import org.eclipse.ui.*;
import org.eclipse.jface.wizard.*;
import org.eclipse.jface.viewers.*;
import org.eclipse.swt.widgets.*;

public class Check implements IStartup {
    private boolean hasProposal(Control control,String prefix) {
        if(control instanceof Table t && t.isVisible()) {
            for(var item:t.getItems()) if(item.getText().startsWith(prefix)) return true;
        }
        if(control instanceof Composite parent)
            for(var child:parent.getChildren()) if(hasProposal(child,prefix)) return true;
        return false;
    }
    private Combo findCombo(Composite parent) {
        for(Control c:parent.getChildren()) {
            if(c instanceof Combo combo) return combo;
            if(c instanceof Composite child) {
                var result=findCombo(child);
                if(result!=null)return result;
            }
        }
        return null;
    }
    private void checkSimulation(IWorkbench w) throws Exception {
        var root=java.nio.file.Path.of(System.getProperty("fpga.project"));
        var tb=java.nio.file.Files.createDirectories(root.resolve("tb"));
        java.nio.file.Files.writeString(tb.resolve("other.v"),"module other; endmodule\n");
        java.nio.file.Files.writeString(tb.resolve("tb_clock.sv"),
            "module tb_clock; initial begin integer f; f=$fopen(\"selected.txt\",\"w\"); $fclose(f); end endmodule\n");
        var display=w.getDisplay();
        display.timerExec(300,()->{
            for(var shell:display.getShells()) if(shell.getText().equals("Simulate Testbench")) {
                var combo=findCombo(shell);
                if(combo==null || combo.getItemCount()!=2) {shell.close();return;}
                combo.select(1);
                combo.notifyListeners(org.eclipse.swt.SWT.Selection,new Event());
                shell.getDefaultButton().notifyListeners(org.eclipse.swt.SWT.Selection,new Event());
                return;
            }
        });
        w.getActiveWorkbenchWindow().getService(org.eclipse.ui.handlers.IHandlerService.class).executeCommand("ua.fpga.testbench",null);
        long until=System.currentTimeMillis()+12000;
        while(!java.nio.file.Files.exists(root.resolve("selected.txt"))) {
            if(System.currentTimeMillis()>until)throw new AssertionError("Testbench did not run");
            if(!display.readAndDispatch())Thread.sleep(10);
        }
    }
    private static class TerminalCheck {
        static org.eclipse.terminal.control.ITerminalViewControl find(Composite parent) {
            if(parent instanceof org.eclipse.swt.custom.CTabFolder tabs)
                for(var item:tabs.getItems())
                    if(item.getData() instanceof org.eclipse.terminal.control.ITerminalViewControl t)return t;
            for(var child:parent.getChildren())if(child instanceof Composite c) {
                var terminal=find(c);
                if(terminal!=null)return terminal;
            }
            return null;
        }
        static void run(IWorkbench w) throws Exception {
            var window=w.getActiveWorkbenchWindow();
            window.getService(org.eclipse.ui.handlers.IHandlerService.class).executeCommand("ua.fpga.terminal",null);
            var marker=java.nio.file.Path.of(System.getProperty("fpga.project"),"terminal-ok");
            long until=System.currentTimeMillis()+15000;
            boolean sent=false;
            while(!java.nio.file.Files.exists(marker)) {
                if(System.currentTimeMillis()>until)throw new AssertionError("Terminal command failed, sent="+sent);
                if(!w.getDisplay().readAndDispatch())Thread.sleep(10);
                var terminal=find(window.getShell());
                if(!sent && terminal!=null && terminal.isConnected()) {
                    for(char c:"command -v iverilog && command -v make && touch terminal-ok\r".toCharArray())terminal.sendKey(c);
                    sent=true;
                }
            }
            System.err.println("FPGA_TERMINAL_PASS");
        }
    }
    public void earlyStartup() {
        if(!Boolean.getBoolean("fpga.check")) return;
        var w=PlatformUI.getWorkbench();
        w.getDisplay().asyncExec(()->{
            try {
                var d=w.getNewWizardRegistry().findWizard("ua.fpga.project");
                var wizard=d.createWizard();
                wizard.init(w,StructuredSelection.EMPTY);
                var dialog=new WizardDialog(w.getActiveWorkbenchWindow().getShell(),wizard);
                dialog.create();
                var page=(WizardPage)wizard.getPages()[0];
                for(Control c:((Composite)page.getControl()).getChildren()) {
                    if(c instanceof Button b) b.setSelection(false);
                    if(c instanceof Text t && t.getEditable()) {
                        t.setText("../bad");
                        if(wizard.canFinish())throw new AssertionError("Unsafe name");
                        t.setText("test_FPGA-9");
                    }
                }
                if(!wizard.canFinish() || !wizard.performFinish())throw new AssertionError(page.getErrorMessage());
                dialog.close();
                var active=w.getActiveWorkbenchWindow().getActivePage();
                if(!active.getPerspective().getId().equals("ua.fpga.perspective"))throw new AssertionError("Perspective");
                if(!active.getActiveEditor().getTitle().equals("top.v"))throw new AssertionError("Editor");
                var view=active.findView("ua.fpga.tasks");
                if(view==null || !view.getClass().getName().equals("ua.fpga.Tasks"))throw new AssertionError("Tasks "+view);
                var editor=(org.eclipse.ui.texteditor.ITextEditor)active.getActiveEditor();
                var doc=editor.getDocumentProvider().getDocument(editor.getEditorInput());
                checkSimulation(w);
                String original=doc.get();
                try {
                    doc.set("module test;\ninitial begin\na = 1;\nend\nendmodule\n");
                    w.getActiveWorkbenchWindow().getService(org.eclipse.ui.handlers.IHandlerService.class).executeCommand("ua.fpga.format",null);
                    if(!doc.get().contains("\n        a = 1;")) throw new AssertionError("Format "+doc.get());
                    var widget=(org.eclipse.swt.custom.StyledText)editor.getAdapter(Control.class);
                    editor.selectAndReveal(doc.get().indexOf("begin")+5,0);
                    widget.insert("\n");
                    if(!doc.get().contains("begin\n        \n")) throw new AssertionError("Indent "+doc.get().replace(" ","."));
                    doc.set(original);
                    int pos=original.indexOf("endmodule");
                    doc.replace(pos,0,"alw");
                    editor.selectAndReveal(pos+3,0);
                    editor.setFocus();
                    var assist=editor.getAction("ContentAssistProposal");
                    if(assist==null)throw new AssertionError("No completion action");
                    assist.run();
                    var display=w.getDisplay();
                    long until=System.currentTimeMillis()+5000;
                    boolean found=false;
                    while(!found && System.currentTimeMillis()<until) {
                        if(!display.readAndDispatch()) Thread.sleep(10);
                        for(var shell:display.getShells())
                            if(hasProposal(shell,"always")) {found=true;break;}
                    }
                    if(!found)throw new AssertionError("No always proposal in editor popup");
                    if(Boolean.getBoolean("fpga.terminalTest"))TerminalCheck.run(w);
                    System.err.println("FPGA_UI_PASS Testbench selection, formatting, indentation, Verilog completion "+d.getLabel()+" "+view.getTitle());
                } finally {
                    doc.set(original);
                    editor.doSave(null);
                }
            } catch(Throwable ex){ex.printStackTrace();}
            w.getDisplay().timerExec(2500,()->w.close());
        });
    }
}
