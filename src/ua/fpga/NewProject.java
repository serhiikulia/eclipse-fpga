package ua.fpga;
import org.eclipse.core.commands.*;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.wizard.WizardDialog;
import org.eclipse.ui.handlers.HandlerUtil;
public final class NewProject extends AbstractHandler {
    public Object execute(ExecutionEvent event) throws ExecutionException {
        var window=HandlerUtil.getActiveWorkbenchWindowChecked(event);
        var wizard=new ProjectWizard();
        wizard.init(window.getWorkbench(),StructuredSelection.EMPTY);
        new WizardDialog(window.getShell(),wizard).open();
        return null;
    }
}
