package ua.fpga;

import java.io.IOException;
import java.nio.file.*;

final class ProjectCreator {
    static String validate(Path root,String name) {
        if (!name.matches("[a-zA-Z0-9][a-zA-Z0-9_-]*"))
            return "Start with a letter or digit. Use ASCII letters, digits, hyphens and underscores.";
        if (Files.exists(root.resolve(name),LinkOption.NOFOLLOW_LINKS))
            return "A file or directory already exists at this location.";
        return null;
    }
    static void create(Path root,String name,Path script) throws IOException,InterruptedException {
        String error=validate(root,name);
        if(error!=null) throw new IOException(error);
        Files.createDirectories(root);
        Path dest=root.resolve(name);
        if(script!=null) {
            var pb=new ProcessBuilder(script.toString(),name).directory(root.toFile()).redirectErrorStream(true);
            Process process=pb.start();
            process.getOutputStream().close();
            String output=new String(process.getInputStream().readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);
            if(process.waitFor()!=0) throw new IOException(output.strip());
        } else {
            Files.createDirectory(dest);
            for(String file:new String[]{"top.v","tb.v","Makefile","tangnano9k.cst","README.md",".gitignore"}) {
                try(var in=ProjectCreator.class.getResourceAsStream("/templates/tangnano9k/"+file)) {
                    if(in==null) throw new IOException("Missing template file "+file);
                    Files.copy(in,dest.resolve(file));
                }
            }
        }
        if(!Files.isRegularFile(dest.resolve("top.v"))) throw new IOException("Expected top.v in "+dest);
    }
}
