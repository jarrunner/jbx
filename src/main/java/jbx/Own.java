package jbx;

import module java.base;
import jarrunner.jr.apputils.Install;
import jarrunner.jr.apputils.UpdateResult;
import jarrunner.jr.apputils.Updater;

/** The commands that are about jbx itself; everything else goes to jbang. */
final class Own {

    private Own() { }

    static OptionalInt handle(String[] args) {
        var line = String.join(" ", args);
        return switch (line) {
            case "install" -> OptionalInt.of(Jbx.WINDOWS ? install() : Posix.install());
            case "uninstall" -> OptionalInt.of(Jbx.WINDOWS ? report(Install.uninstall("jbx")) : Posix.uninstall());
            case "update", "version --update" -> OptionalInt.of(update(Updater.update()));
            case "update --check" -> OptionalInt.of(update(Updater.check()));
            default -> OptionalInt.empty();
        };
    }

    static int install() {
        var result = Install.app("jbx").description("JBang as one executable").menuShortcut(false).run();
        var code = report(result);
        if (code == 0 && result.command() != null)
            System.out.println("jbx is installed in " + result.command().getParent() + ". Open a new terminal to use it.");
        return code;
    }

    static int report(Install.Result result) {
        result.problems().forEach(p -> System.err.println("jbx: " + p));
        return result.ok() ? 0 : 1;
    }

    static int update(UpdateResult result) {
        System.out.println(result.message());
        return result.ok() ? 0 : 1;
    }
}
