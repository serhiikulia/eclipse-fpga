package ua.fpga;
import java.nio.file.*;
import java.util.*;
import org.eclipse.core.commands.*;
import org.eclipse.core.runtime.*;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.ui.handlers.HandlerUtil;
import org.eclipse.ui.console.*;
import org.eclipse.ui.ide.FileStoreEditorInput;
import org.eclipse.ui.IFileEditorInput;
public class Make extends AbstractHandler {
 static java.nio.file.Path root(org.eclipse.ui.IEditorPart editor) {
  var input=editor==null?null:editor.getEditorInput();
  java.nio.file.Path file=null;
  if(input instanceof IFileEditorInput f && f.getFile().getLocation()!=null) file=f.getFile().getLocation().toFile().toPath();
  if(input instanceof FileStoreEditorInput f && "file".equals(f.getURI().getScheme())) file=java.nio.file.Path.of(f.getURI());
  var dir=file==null?null:file.getParent();
  while(dir!=null && !Files.isRegularFile(dir.resolve("Makefile")))dir=dir.getParent();
  return dir;
 }
 public Object execute(ExecutionEvent e) throws ExecutionException {
  var shell=HandlerUtil.getActiveShellChecked(e);
  var editor=HandlerUtil.getActiveEditor(e);
  var dir=root(editor);
  if(dir==null){ MessageDialog.openInformation(shell,"FPGA","Open a project file under a Makefile.");return null; }
  String target=e.getCommand().getId().substring("ua.fpga.".length());
  boolean choose=target.equals("testbench");
  String module=choose?Testbench.choose(shell,dir):null;
  if(choose && module==null)return null;
  var command=choose?List.of("make","sim","TB="+module):List.of("make",target);
  final String label=choose?"sim TB="+module:target;
  if(!choose && !Set.of("all","lint","sim","wave","clean","detect","load","flash").contains(target))return null;
  if(!choose && !MessageDialog.openConfirm(shell,"FPGA — make "+target,dir+"\n\n"+switch(target){
    case "flash" -> "Write the bitstream to nonvolatile flash?";
    case "load" -> "Program the device SRAM?";
    case "clean" -> "Remove build outputs?";
    default -> "Run make "+target+" using this Makefile?";
  }))return null;
  if(!editor.getSite().getWorkbenchWindow().getWorkbench().saveAllEditors(true))return null;
  final var root=dir;
  var manager=ConsolePlugin.getDefault().getConsoleManager();
  var console=new MessageConsole("FPGA • "+root.getFileName()+" • "+label,null);
  manager.addConsoles(new IConsole[]{console});
  manager.showConsoleView(console);
  var display=shell.getDisplay();
  var page=editor.getSite().getPage();
  Job.create("FPGA make "+label,(ICoreRunnable) monitor->{
   try(var out=console.newMessageStream()){
    out.println(root+" $ make "+label);
    var pb=new ProcessBuilder(command).directory(root.toFile()).redirectErrorStream(true);
    Settings.configure(pb);
    Process p=pb.start();
    p.getOutputStream().close();
    p.getInputStream().transferTo(out);
    int code=p.waitFor();
    out.println("Exit: "+code);
    display.asyncExec(()->{
     if(!shell.isDisposed() && page.findView("ua.fpga.tasks") instanceof Tasks view) view.refresh();
    });
    if(code!=0)throw new CoreException(Status.error("make "+label+" failed ("+code+")"));
   } catch(java.io.IOException|InterruptedException ex){throw new CoreException(Status.error(ex.getMessage(),ex));}
  }).schedule();
  return null;
 }
}
