package jbx;

import module java.base;
import org.graalvm.nativeimage.IsolateThread;
import org.graalvm.nativeimage.c.function.CEntryPoint;
import org.graalvm.nativeimage.c.type.CCharPointer;
import org.graalvm.nativeimage.c.type.CCharPointerPointer;
import org.graalvm.nativeimage.c.type.CTypeConversion;
import org.graalvm.word.WordFactory;

/** The entry points jr calls in the --shared library. */
public final class JrEntry {

    private JrEntry() { }

    @CEntryPoint(name = "jr_main")
    static int jrMain(IsolateThread thread, int argc, CCharPointerPointer argv) {
        var args = new String[argc];
        for (var i = 0; i < argc; i++) args[i] = utf8(argv.read(i));
        try {
            var code = Jbx.run(args);
            System.out.flush();
            return code;
        } catch (Throwable t) {
            t.printStackTrace();
            return 1;
        }
    }

    @CEntryPoint(name = "jr_set_property")
    static void setProperty(IsolateThread thread, CCharPointer key, CCharPointer value) {
        System.setProperty(utf8(key), utf8(value));
    }

    static String utf8(CCharPointer p) {
        var n = 0;
        while (p.read(n) != 0) n++;
        return CTypeConversion.toJavaString(p, WordFactory.unsigned(n), StandardCharsets.UTF_8);
    }
}
