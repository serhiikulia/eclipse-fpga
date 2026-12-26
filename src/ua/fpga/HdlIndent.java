package ua.fpga;

import org.eclipse.jface.text.*;

public class HdlIndent implements IAutoEditStrategy {
    public void customizeDocumentCommand(IDocument doc, DocumentCommand cmd) {
        if (!cmd.doit || cmd.text == null || cmd.length != 0) return;
        try {
            var line = doc.getLineInformationOfOffset(cmd.offset);
            String before = doc.get(line.getOffset(), cmd.offset - line.getOffset());
            String indent = before.substring(0, before.length() - before.stripLeading().length());
            if (cmd.text.equals("\t") && before.isBlank()) {
                cmd.text = "    ";
                return;
            }
            if (!cmd.text.matches("(?:\\r\\n?|\\n)[ \\t]*")) return;
            String code = before.replaceFirst("//.*$", "").strip();
            boolean portsEnd = code.matches("\\)\\s*;");
            if (portsEnd) indent = less(indent);
            if (portsEnd || code.matches(".*\\bbegin(?:\\s*:\\s*\\w+)?$")
                    || code.matches(".*\\b(?:case[xz]?|fork|generate)\\b(?:\\s*\\(.*\\))?")
                    || code.matches("(?:module|interface|package|function|task|class)\\b.*;")
                    || code.endsWith("(")) indent += "    ";
            String after = doc.get(cmd.offset, line.getOffset()+line.getLength()-cmd.offset).stripLeading();
            if (after.matches("(?:end\\w*\\b|join\\w*\\b|\\)).*")) indent = less(indent);
            cmd.text = cmd.text.replaceFirst("[ \\t]+$", "") + indent;
        } catch (BadLocationException ignored) {
            // Leave the original edit intact.
        }
    }

    private static String less(String s) {
        return s.replaceFirst("(?: {1,4}|\\t)$", "");
    }
}
