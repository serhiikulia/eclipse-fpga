package ua.fpga;

import com.google.gson.*;
import java.util.Locale;

final class Report {
    static String render(String text) {
        var data=JsonParser.parseString(text).getAsJsonObject();
        var output=new StringBuilder("RESOURCE USAGE\n\n");
        for(var item:data.getAsJsonObject("utilization").entrySet()) {
            var values=item.getValue().getAsJsonObject();
            int used=values.get("used").getAsInt();
            int total=values.get("available").getAsInt();
            if(used>0) output.append(String.format(Locale.ROOT,"%s   %d / %d%s%n",item.getKey(),used,total,
                    total>0 ? String.format(Locale.ROOT,"  (%.1f%%)",100.0*used/total) : ""));
        }
        output.append("\nTIMING\n\n");
        var clocks=data.getAsJsonObject("fmax");
        if(clocks==null || clocks.size()==0) output.append("No clock data in report.\n");
        else for(var clock:clocks.entrySet()) {
            var values=clock.getValue().getAsJsonObject();
            double actual=values.get("achieved").getAsDouble();
            double goal=values.get("constraint").getAsDouble();
            output.append(String.format(Locale.ROOT,"%s%n%.2f MHz / %.2f MHz   %s%n",clock.getKey(),actual,goal,actual>=goal?"PASS":"FAIL"));
        }
        return output.toString();
    }
}
