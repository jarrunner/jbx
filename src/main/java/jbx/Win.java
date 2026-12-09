package jbx;

import module java.base;
import static java.lang.foreign.ValueLayout.*;

/** The few kernel32 calls jbx needs. Each signature is also listed in reachability-metadata.json. */
final class Win {

    static final SymbolLookup KERNEL32 = SymbolLookup.libraryLookup("kernel32", Arena.global());

    static final MethodHandle
        GET_STD_HANDLE = fn("GetStdHandle", ADDRESS, JAVA_INT),
        GET_CONSOLE_MODE = fn("GetConsoleMode", JAVA_INT, ADDRESS, ADDRESS),
        SET_ENV = fn("SetEnvironmentVariableW", JAVA_INT, ADDRESS, ADDRESS),
        SET_HANDLE_INFO = fn("SetHandleInformation", JAVA_INT, ADDRESS, JAVA_INT, JAVA_INT),
        CREATE_PROCESS = fn("CreateProcessW", JAVA_INT,
            ADDRESS, ADDRESS, ADDRESS, ADDRESS, JAVA_INT, JAVA_INT, ADDRESS, ADDRESS, ADDRESS, ADDRESS),
        WAIT = fn("WaitForSingleObject", JAVA_INT, ADDRESS, JAVA_INT),
        EXIT_CODE = fn("GetExitCodeProcess", JAVA_INT, ADDRESS, ADDRESS),
        CTRL_HANDLER = fn("SetConsoleCtrlHandler", JAVA_INT, ADDRESS, JAVA_INT),
        CLOSE = fn("CloseHandle", JAVA_INT, ADDRESS);

    private Win() { }

    static MethodHandle fn(String name, MemoryLayout result, MemoryLayout... args) {
        return Linker.nativeLinker().downcallHandle(KERNEL32.find(name).orElseThrow(), FunctionDescriptor.of(result, args));
    }

    static MemorySegment wide(Arena arena, String s) {
        return arena.allocateFrom(s, StandardCharsets.UTF_16LE);
    }

    static MemorySegment stdHandle(int which) throws Throwable {
        return (MemorySegment) GET_STD_HANDLE.invokeExact(which);
    }

    static void setEnv(String name, String value) {
        try (var arena = Arena.ofConfined()) {
            var ok = (int) SET_ENV.invokeExact(wide(arena, name), wide(arena, value));
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    static boolean stdinIsConsole() {
        try (var arena = Arena.ofConfined()) {
            return (int) GET_CONSOLE_MODE.invokeExact(stdHandle(-10), arena.allocate(JAVA_INT)) != 0;
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }

    /** Starts the command line on this process's console and standard handles, waits, returns its exit code. */
    static int run(String commandLine) {
        try (var arena = Arena.ofConfined()) {
            var startup = arena.allocate(104, 8);
            startup.set(JAVA_INT, 0, 104);
            startup.set(JAVA_INT, 60, 0x100); // STARTF_USESTDHANDLES
            for (var i = 0; i < 3; i++) {
                var h = stdHandle(-10 - i);
                var inherit = (int) SET_HANDLE_INFO.invokeExact(h, 1, 1);
                startup.set(ADDRESS, 80 + 8L * i, h);
            }
            var process = arena.allocate(24, 8);
            var nil = MemorySegment.NULL;
            if ((int) CREATE_PROCESS.invokeExact(nil, wide(arena, commandLine), nil, nil, 1, 0, nil, nil, startup, process) == 0) {
                System.err.println("[jbx] could not start: " + commandLine);
                return 1;
            }
            // only after the child exists: it would inherit "ignore Ctrl+C", and Ctrl+C is the child's to handle
            var ignored = (int) CTRL_HANDLER.invokeExact(nil, 1);
            var handle = process.get(ADDRESS, 0);
            var waited = (int) WAIT.invokeExact(handle, -1);
            var code = arena.allocate(JAVA_INT);
            var got = (int) EXIT_CODE.invokeExact(handle, code);
            var closed = (int) CLOSE.invokeExact(handle) + (int) CLOSE.invokeExact(process.get(ADDRESS, 8));
            return code.get(JAVA_INT, 0);
        } catch (Throwable t) {
            throw new IllegalStateException(t);
        }
    }
}
