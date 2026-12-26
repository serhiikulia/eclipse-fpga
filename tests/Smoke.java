package ua.fpga;

import java.nio.file.*;

public final class Smoke {
    public static void main(String[] args) throws Exception {
        Path root=Path.of(args[0]);
        for(String bad:new String[]{"../tmp","-bad","a b",""}) {
            if(ProjectCreator.validate(root,bad)==null)throw new AssertionError(bad);
        }
        ProjectCreator.create(root,"demo",null);
        if(ProjectCreator.validate(root,"demo")==null)throw new AssertionError("duplicate");
        String data="""
            {"utilization":{"LUT":{"used":4,"available":16}},
             "fmax":{"clk":{"achieved":30,"constraint":27},"slow":{"achieved":80,"constraint":100}}}
            """;
        String result=Report.render(data);
        if(!result.contains("25.0%") || !result.contains("PASS") || !result.contains("FAIL"))
            throw new AssertionError(result);
        System.out.println(result);
    }
}
