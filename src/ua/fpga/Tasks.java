package ua.fpga;

import java.nio.file.Files;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.*;
import org.eclipse.swt.widgets.*;
import org.eclipse.ui.*;
import org.eclipse.ui.handlers.IHandlerService;
import org.eclipse.ui.part.ViewPart;

public final class Tasks extends ViewPart {
    private Text report;
    private final IPartListener2 listener=new IPartListener2() {
        public void partActivated(IWorkbenchPartReference part) {
            if(part instanceof IEditorReference || part.getPart(false)==Tasks.this) refresh();
        }
    };
    public void createPartControl(Composite parent) {
        parent.setLayout(new GridLayout(2,true));
        for(var spec:new String[][]{{"new","New project…"},{"all","Build"},{"lint","Lint"},{"sim","Simulate"},
            {"testbench","Simulate Testbench…"},{"wave","Waves"},{"detect","Detect"},{"load","Load SRAM…"},{"flash","Flash…"},{"clean","Clean…"},{"terminal","Local Terminal"},{"uart","UART…"}}) {
            var button=new Button(parent,SWT.PUSH);
            button.setText(spec[1]);
            button.setLayoutData(new GridData(SWT.FILL,SWT.CENTER,true,false));
            if(spec[0].equals("testbench") || spec[0].equals("uart")) ((GridData)button.getLayoutData()).horizontalSpan=2;
            button.addListener(SWT.Selection,e -> {
                try {
                    getSite().getService(IHandlerService.class).executeCommand("ua.fpga."+spec[0],null);
                } catch(Exception ex) {
                    MessageDialog.openError(parent.getShell(),"FPGA",ex.toString());
                }
            });
        }
        var reload=new Button(parent,SWT.PUSH);
        reload.setText("Refresh nextpnr report");
        reload.setLayoutData(new GridData(SWT.FILL,SWT.CENTER,true,false,2,1));
        reload.addListener(SWT.Selection,e->refresh());
        report=new Text(parent,SWT.MULTI|SWT.V_SCROLL|SWT.WRAP|SWT.READ_ONLY|SWT.BORDER);
        report.setLayoutData(new GridData(SWT.FILL,SWT.FILL,true,true,2,1));
        getSite().getPage().addPartListener(listener);
        refresh();
    }
    void refresh() {
        if(report==null || report.isDisposed())return;
        var dir=Make.root(getSite().getPage().getActiveEditor());
        if(dir==null){report.setText("Open a source file in a project with a Makefile.");return;}
        var file=dir.resolve("build/report.json");
        String header=dir.getFileName()+"\n\n";
        try {
            if(!Files.isRegularFile(file)) report.setText(header+"No build/report.json yet. Add --report build/report.json to nextpnr and rebuild.");
            else if(Files.size(file)>8388608) report.setText(header+"Report exceeds 8 MiB.");
            else report.setText(header+Report.render(Files.readString(file)));
        } catch(Exception e){report.setText(header+"Cannot read report: "+e.getMessage());}
    }
    public void setFocus(){report.setFocus();}
    public void dispose(){getSite().getPage().removePartListener(listener);super.dispose();}
}
