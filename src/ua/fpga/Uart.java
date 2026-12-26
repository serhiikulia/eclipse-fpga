package ua.fpga;

import org.eclipse.core.commands.*;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.ui.handlers.HandlerUtil;

public final class Uart extends AbstractHandler {
    public Object execute(ExecutionEvent event) throws ExecutionException {
        var shell=HandlerUtil.getActiveShellChecked(event);
        String port=Settings.get("uart"), baud=Settings.get("baud");
        if(!port.startsWith("/dev/") || !baud.matches("[0-9]+")) {
            MessageDialog.openError(shell,"UART","Check device and speed under Preferences → FPGA.");
        } else if(MessageDialog.openConfirm(shell,"UART","Open "+port+" at "+baud+" baud with kitty and picocom?")) {
            try {new ProcessBuilder("kitty","-e","picocom","-b",baud,port).start();}
            catch(java.io.IOException e){MessageDialog.openError(shell,"UART",e.getMessage());}
        }
        return null;
    }
}
