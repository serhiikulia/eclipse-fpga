package ua.fpga;
import org.eclipse.core.resources.*;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.wizard.*;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.*;
import org.eclipse.swt.widgets.*;
import org.eclipse.ui.*;
import org.eclipse.ui.ide.IDE;
import java.lang.reflect.InvocationTargetException;

public final class ProjectWizard extends Wizard implements INewWizard {
    private IWorkbench workbench;
    private Text name;
    private Button external;
    private java.nio.file.Path root;
    private final IWorkspace workspace = ResourcesPlugin.getWorkspace();
    private IProject created;
    public ProjectWizard() {
        setWindowTitle("New FPGA Project");
        setNeedsProgressMonitor(true);
    }
    public void init(IWorkbench w, IStructuredSelection selection) { workbench = w; }
    @Override public void addPages() {
        addPage(new WizardPage("fpga") {
            public void createControl(Composite parent) {
                root=Settings.path("root");
                setTitle("FPGA Project — Tang Nano 9K");
                setDescription("Select the external generator only if you trust it and it writes to the location below.");
                var panel = new Composite(parent, SWT.NONE);
                panel.setLayout(new GridLayout(2,false));
                new Label(panel,SWT.NONE).setText("Project name:");
                name = new Text(panel,SWT.BORDER);
                name.setLayoutData(new GridData(SWT.FILL,SWT.CENTER,true,false));
                new Label(panel,SWT.NONE).setText("Location:");
                var location = new Text(panel,SWT.READ_ONLY);
                location.setLayoutData(new GridData(SWT.FILL,SWT.CENTER,true,false));
                location.setText(root.toString());
                external=new Button(panel,SWT.CHECK);
                external.setLayoutData(new GridData(SWT.FILL,SWT.CENTER,true,false,2,1));
                external.setText("Use external generator: "+Settings.get("script"));
                var script=java.nio.file.Path.of(Settings.get("script"));
                boolean available=script.isAbsolute() && java.nio.file.Files.isRegularFile(script) && java.nio.file.Files.isExecutable(script);
                external.setEnabled(available);
                external.setSelection(available);
                setControl(panel);
                setPageComplete(false);
                name.addModifyListener(e -> {
                    String n = name.getText();
                    String error = ProjectCreator.validate(root,n);
                    if (error==null && workspace.getRoot().getProject(n).exists())
                        error="This project already exists in Eclipse.";
                    location.setText(error==null ? root.resolve(n).toString() : root.toString());
                    setErrorMessage(n.isEmpty()?null:error);
                    setPageComplete(error==null);
                });
                name.setFocus();
            }
        });
    }
    @Override public boolean performFinish() {
        String n = name.getText();
        var script=external.getSelection()?Settings.path("script"):null;
        var project = workspace.getRoot().getProject(n);
        try {
            getContainer().run(true,false, monitor -> {
                try {
                    var desc = workspace.newProjectDescription(n);
                    desc.setLocationURI(root.resolve(n).toUri());
                    var status=workspace.validateProjectLocationURI(project,desc.getLocationURI());
                    if (!status.isOK()) throw new CoreException(status);
                    ProjectCreator.create(root,n,script);
                    project.create(desc, monitor);
                    project.open(monitor);
                    created=project;
                } catch(Exception e) { throw new InvocationTargetException(e); }
            });
        } catch(Exception e) {
            ((WizardPage)getPages()[0]).setErrorMessage((e.getCause()==null?e:e.getCause()).getMessage());
            return false;
        }
        try {
            var page=workbench.showPerspective("ua.fpga.perspective",workbench.getActiveWorkbenchWindow());
            var view=page.showView("org.eclipse.ui.navigator.ProjectExplorer");
            if(view instanceof org.eclipse.ui.part.ISetSelectionTarget target)
                target.selectReveal(new org.eclipse.jface.viewers.StructuredSelection(created));
            IDE.openEditor(page,created.getFile("top.v"));
        } catch(CoreException e) {
            org.eclipse.jface.dialogs.MessageDialog.openError(getShell(),"FPGA — "+n,e.getMessage());
        }
        return true;
    }
}
