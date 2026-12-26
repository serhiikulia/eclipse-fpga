package ua.fpga;

import java.io.File;
import java.nio.file.*;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.jface.preference.*;
import org.eclipse.ui.*;
import org.eclipse.ui.preferences.ScopedPreferenceStore;

public final class Settings extends FieldEditorPreferencePage implements IWorkbenchPreferencePage {
    private static final ScopedPreferenceStore STORE = new ScopedPreferenceStore(InstanceScope.INSTANCE,"ua.fpga");
    static {
        Path home = Path.of(System.getProperty("user.home"));
        STORE.setDefault("root", home.resolve("Projects/FPGA").toString());
        STORE.setDefault("script", home.resolve(".local/bin/fpga-new").toString());
        STORE.setDefault("suite", home.resolve("opt/oss-cad-suite/bin").toString());
        STORE.setDefault("verible", home.resolve("opt/verible/bin").toString());
        STORE.setDefault("uart", "/dev/ttyUSB0");
        STORE.setDefault("baud", 115200);
    }
    public Settings() { super(GRID); setPreferenceStore(STORE); }
    public void init(IWorkbench workbench) {}
    @Override public boolean performOk() {
        for (var field : paths) {
            String value=field.getStringValue().strip();
            if (value.isEmpty() && !field.getPreferenceName().equals("root")) continue;
            try { if (Path.of(value).isAbsolute()) continue; }
            catch (InvalidPathException ignored) {}
            setErrorMessage("Enter an absolute path for " + field.getLabelText());
            return false;
        }
        return super.performOk();
    }
    private final java.util.List<StringFieldEditor> paths=new java.util.ArrayList<>();
    private void pathField(String key,String label) {
        var field=new StringFieldEditor(key,label,getFieldEditorParent());
        paths.add(field);
        addField(field);
    }
    protected void createFieldEditors() {
        setDescription("Absolute paths. Missing binaries fall back to PATH. Restart Eclipse after changing Verible.");
        pathField("root","Project directory");
        pathField("script","Optional fpga-new executable");
        pathField("suite","OSS CAD Suite bin");
        pathField("verible","Verible bin");
        addField(new StringFieldEditor("uart","Serial device",getFieldEditorParent()));
        var speed=new IntegerFieldEditor("baud","Baud rate",getFieldEditorParent());
        speed.setValidRange(1,12000000);
        addField(speed);
    }
    static String get(String key) { return STORE.getString(key).strip(); }
    static Path path(String key) {
        Path p=Path.of(get(key));
        if(!p.isAbsolute()) throw new IllegalArgumentException("Set an absolute "+key+" path in Preferences → FPGA.");
        return p;
    }
    static String verible() {
        return tool("verible-verilog-ls");
    }
    static String tool(String cmd) {
        if(!get("verible").isEmpty()) {
            Path file=path("verible").resolve(cmd);
            if(Files.isExecutable(file)) return file.toString();
        }
        return cmd;
    }
    static void configure(ProcessBuilder pb) {
        var env=pb.environment();
        for(String key:new String[]{"verible","suite"}) {
            if(!get(key).isEmpty() && Files.isDirectory(path(key)))
                env.put("PATH",path(key)+File.pathSeparator+env.getOrDefault("PATH","/usr/bin:/bin"));
        }
    }
}
