package jbx;

import module java.base;
import dev.jbang.JbxCall;

/** What jbang.cmd does around jbang, inside one process: set its environment, collect stdout, run what it hands back. */
public final class Jbx {

    static final int EXECUTE = 255;
    static final boolean WINDOWS = System.getProperty("os.name").startsWith("Windows");

    private Jbx() { }

    public static void main(String[] args) {
        System.exit(run(args));
    }

    public static int run(String[] args) {
        var own = Own.handle(args);
        if (own.isPresent()) return own.getAsInt();
        if (WINDOWS) prepareEnvironment();
        var real = System.out;
        var captured = new ByteArrayOutputStream();
        var capture = new PrintStream(captured, true, StandardCharsets.UTF_8);
        System.setOut(capture);
        int code;
        try {
            code = JbxCall.call(args);
        } finally {
            capture.flush();
            System.setOut(real);
        }
        if (code != EXECUTE) {
            real.writeBytes(captured.toByteArray());
            real.flush();
            return code;
        }
        return captured.toString(StandardCharsets.UTF_8).lines()
            .filter(l -> !l.isBlank()).findFirst()
            .map(Jbx::execute).orElse(1);
    }

    /** Must run before the first System.getenv: a native image reads the environment lazily. */
    static void prepareEnvironment() {
        Win.setEnv("JBANG_RUNTIME_SHELL", "cmd");
        Win.setEnv("JBANG_NO_VERSION_CHECK", "true"); // jbx carries its own jbang; "jbx update" is the update
        Win.setEnv("JBANG_STDIN_NOTTY", String.valueOf(!Win.stdinIsConsole()));
        var exe = System.getProperty("io.github.jarrunner.jr.exe");
        if (exe != null) Win.setEnv("JBANG_LAUNCH_CMD", exe);
    }

    static int execute(String line) {
        if (!WINDOWS) return Posix.run(line);
        var plain = CmdLine.unescape(line);
        return Win.run(CmdLine.isProgram(plain) ? plain : "cmd.exe /d /s /c \"" + line + "\"");
    }
}
