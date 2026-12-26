package ua.fpga;

import java.util.*;
import java.util.regex.*;
import org.eclipse.jface.text.*;
import org.eclipse.jface.text.contentassist.*;

/** Local proposals complement Verible's diagnostics and formatting. */
public final class HdlCompletion implements IContentAssistProcessor {
    private static final String TRIGGERS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ_$`";
    private static final String WORDS =
        "always assign automatic begin buf case casex casez default defparam disable else end endcase " +
        "endfunction endgenerate endmodule endtask for forever fork function generate genvar if initial " +
        "inout input integer join localparam module negedge or output parameter posedge real reg repeat " +
        "signed task time tri unsigned wait while wire and nand nor not xor xnor " +
        "always_comb always_ff always_latch assert assume bit break byte class clocking const continue " +
        "cover covergroup coverpoint do endclass endinterface endpackage endproperty endsequence enum " +
        "export extends final foreach import int interface logic longint modport package packed priority " +
        "property rand return sequence shortint static string struct typedef union unique virtual void " +
        "$bits $clog2 $display $dumpfile $dumpvars $error $fatal $finish $monitor $readmemb $readmemh " +
        "$signed $stop $time $unsigned $warning $write `define `else `endif `ifdef `ifndef `include `timescale";
    private static final Map<String,String> SNIPPETS = Map.of(
        "module", "module | (\n    input wire clk\n);\n\nendmodule",
        "always", "always @(posedge |) begin\n    \nend",
        "always_ff", "always_ff @(posedge |) begin\n    \nend",
        "always_comb", "always_comb begin\n    |\nend",
        "initial", "initial begin\n    |\nend",
        "if", "if (|) begin\n    \nend",
        "assign", "assign | = ;",
        "case", "case (|)\n    default: ;\nendcase");
    private static final Pattern TOKEN = Pattern.compile(
        "//[^\\r\\n]*|/\\*(?s:.*?)(?:\\*/|\\z)|\"(?:\\\\.|[^\"\\\\])*+\"?|([$`]?[a-zA-Z_][a-zA-Z0-9_$]*)");

    public ICompletionProposal[] computeCompletionProposals(ITextViewer viewer, int offset) {
        return proposals(viewer.getDocument(), offset);
    }

    static ICompletionProposal[] proposals(IDocument doc, int offset) {
        if(offset<0 || offset>doc.getLength()) return new ICompletionProposal[0];
        try {
            int start=offset;
            while(start>0 && Character.isJavaIdentifierPart(doc.getChar(start-1))) start--;
            if(start>0 && doc.getChar(start-1)=='`') start--;
            String prefix=doc.get(start,offset-start);
            if(!prefix.isEmpty() && Character.isDigit(prefix.charAt(0))) return new ICompletionProposal[0];
            int line=doc.getLineOfOffset(offset);
            int base=doc.getLineOffset(line);
            String before=doc.get(base,start-base);
            String indent=before.substring(0,before.length()-before.stripLeading().length());
            String sep=TextUtilities.getDefaultLineDelimiter(doc);
            Set<String> candidates=new LinkedHashSet<>();
            var matcher=TOKEN.matcher(doc.get());
            while(matcher.find()) {
                if(matcher.group(1)==null) {
                    if(matcher.start()<offset && offset<=matcher.end()) return new ICompletionProposal[0];
                } else if(matcher.start()!=start && matcher.group().startsWith(prefix)) {
                    candidates.add(matcher.group());
                }
            }
            Collections.addAll(candidates, WORDS.split(" "));
            var result=new ArrayList<ICompletionProposal>();
            for(String word:candidates) {
                if(!word.startsWith(prefix)) continue;
                if(!word.equals(prefix)) result.add(new CompletionProposal(word,start,prefix.length(),word.length()));
                String snippet=SNIPPETS.get(word);
                if(snippet!=null) {
                    String body=snippet.replace("\n",sep+indent);
                    result.add(new CompletionProposal(body.replace("|",""),start,prefix.length(),
                        body.indexOf('|'),null,word+" — template",null,body.replace("|","")));
                }
            }
            return result.toArray(ICompletionProposal[]::new);
        } catch(BadLocationException ex) { return new ICompletionProposal[0]; }
    }
    public char[] getCompletionProposalAutoActivationCharacters(){return TRIGGERS.toCharArray();}
    public char[] getContextInformationAutoActivationCharacters(){return null;}
    public IContextInformation[] computeContextInformation(ITextViewer viewer,int offset){return null;}
    public IContextInformationValidator getContextInformationValidator(){return null;}
    public String getErrorMessage(){return null;}
}
