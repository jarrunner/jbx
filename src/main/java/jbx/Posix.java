package jbx;

import module java.base;
import java.nio.file.attribute.PosixFilePermissions;
import jarrunner.jr.apputils.JrApp;

/** macOS and Linux: jbang quotes for bash there, so bash runs the command, as jbang's own script does. */
final class Posix {

    private Posix() { }

    static int run(String line) {
        try {
            return new ProcessBuilder("/bin/bash", "-c", "exec " + line).inheritIO().start().waitFor();
        } catch (IOException e) {
            System.err.println("[jbx] could not start: " + e.getMessage());
            return 1;
        } catch (InterruptedException e) {
            return 1;
        }
    }

    static Path command() {
        return Path.of(System.getProperty("user.home"), ".local", "bin", "jbx");
    }

    /** A command-line tool is only copied; jr's own install would turn it into an .app. */
    static int install() {
        var exe = JrApp.exe();
        if (exe.isEmpty()) {
            System.err.println("jbx: only the jbx binary can install itself");
            return 1;
        }
        try {
            var target = command();
            Files.createDirectories(target.getParent());
            if (!Files.exists(target) || !Files.isSameFile(exe.get(), target))
                Files.copy(exe.get(), target, StandardCopyOption.REPLACE_EXISTING);
            Files.setPosixFilePermissions(target, PosixFilePermissions.fromString("rwxr-xr-x"));
            System.out.println("jbx is installed as " + target + ". Make sure " + target.getParent() + " is on your PATH.");
            return 0;
        } catch (IOException e) {
            System.err.println("jbx: " + e);
            return 1;
        }
    }

    static int uninstall() {
        try {
            System.out.println(Files.deleteIfExists(command()) ? "removed " + command() : "nothing to remove");
            return 0;
        } catch (IOException e) {
            System.err.println("jbx: " + e);
            return 1;
        }
    }
}
