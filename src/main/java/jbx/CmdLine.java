package jbx;

import module java.base;

/** jbang quotes for cmd.exe: undoing one level of ^ leaves an ordinary Windows command line. */
final class CmdLine {

    private CmdLine() { }

    static String unescape(String line) {
        var out = new StringBuilder(line.length());
        for (var i = 0; i < line.length(); i++) {
            var c = line.charAt(i);
            if (c == '^' && i + 1 < line.length()) {
                c = line.charAt(++i);
                if (c == '"') repairBackslashes(out, i + 1 == line.length() || line.charAt(i + 1) == ' ');
            }
            out.append(c);
        }
        return out.toString();
    }

    /**
     * jbang does not double the backslashes in front of a quote, as Windows requires. A closing quote (followed by a
     * real space or the end) has k of them for k wanted; a literal quote has the wanted ones plus jbang's escape.
     */
    static void repairBackslashes(StringBuilder out, boolean closing) {
        var k = 0;
        while (k < out.length() && out.charAt(out.length() - 1 - k) == '\\') k++;
        var missing = closing ? k : k - 1;
        if (missing > 0) out.append("\\".repeat(missing));
    }

    /** A single program to start directly, as opposed to shell syntax such as "set X=y && ...". */
    static boolean isProgram(String plain) {
        var first = plain.startsWith("\"")
            ? plain.substring(1, Math.max(1, plain.indexOf('"', 1)))
            : plain.split(" ", 2)[0];
        var name = first.substring(Math.max(first.lastIndexOf('\\'), first.lastIndexOf('/')) + 1).toLowerCase(Locale.ROOT);
        return name.endsWith(".exe") || name.equals("java") || name.equals("javaw") || name.equals("jshell");
    }
}
