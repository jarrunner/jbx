///usr/bin/env jbang "$0" "$@" ; exit $?
//JAVA 25+

import module java.base;

void main(String[] args) throws IOException {
    var out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
    if (args.length == 1 && args[0].equals("--stdin")) {
        out.println("stdin=" + new String(System.in.readAllBytes(), StandardCharsets.UTF_8).strip());
        return;
    }
    if (args.length == 2 && args[0].equals("--exit")) System.exit(Integer.parseInt(args[1]));
    for (var a : args) out.println("[" + a + "]");
}
