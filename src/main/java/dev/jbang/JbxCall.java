package dev.jbang;

import module java.base;
import java.util.logging.LogManager;

import org.aesh.AeshRuntimeRunner;
import org.aesh.command.validator.OptionValidatorException;

import dev.jbang.cli.JBang;
import dev.jbang.cli.JBangDefaultValueProvider;
import dev.jbang.util.Util;
import dev.jbang.util.VersionChecker;

/** {@link Main#main} of jbang 0.145.0, returning the exit code instead of calling System.exit. Recheck on every upgrade. */
public final class JbxCall {

    private JbxCall() { }

    public static int call(String[] args) {
        Main.applyJavaOptionsFromEnv();
        try {
            LogManager.getLogManager().readConfiguration(Main.class.getResourceAsStream("/logging.properties"));
        } catch (IOException e) {
            // as in jbang
        }
        if (AeshRuntimeRunner.handleDynamicCompletion(args, JBang.class)) return 0;
        try {
            var newArgs = Main.handleDefaultRun(args);
            Util.verboseMsg("jbang version " + Util.getJBangVersion());
            var versionCheck = VersionChecker.newerVersionAsync();
            try {
                var result = AeshRuntimeRunner.builder()
                    .helpDefaults(JBang.HELP_DEFAULTS)
                    .argumentsSectionDefault(JBang.ARGUMENTS_SECTION)
                    .command(JBang.class)
                    .args(newArgs)
                    .defaultValueProvider(new JBangDefaultValueProvider())
                    .execute();
                return result == null ? 0 : result.getResultValue();
            } finally {
                VersionChecker.informOrCancel(versionCheck);
            }
        } catch (Exception e) {
            return failed(e);
        }
    }

    static int failed(Exception e) {
        if (e instanceof ExitException x) {
            if (x.getStatus() != 0 && x.getStatus() != ExitException.EXIT_EXECUTE) Util.errorMsg(null, x);
            return x.getStatus();
        }
        Throwable cause = e;
        while (cause.getCause() != null) cause = cause.getCause();
        if (cause instanceof IllegalArgumentException || cause instanceof OptionValidatorException) {
            Util.errorMsg(cause.getMessage());
            return ExitException.EXIT_INVALID_INPUT;
        }
        if (cause instanceof ExitException x) {
            if (x.getStatus() != 0) Util.errorMsg(null, e);
            return x.getStatus();
        }
        Util.errorMsg(null, e);
        return ExitException.EXIT_INTERNAL_ERROR;
    }
}
