package ua.fpga;
import java.util.List;
public class Verible extends org.eclipse.lsp4e.server.ProcessStreamConnectionProvider {
 public Verible(){
  super(List.of(Settings.verible(),"--indentation_spaces=4","--column_limit=100"), System.getProperty("user.home"));
 }
}
