import module java.base;
import java.lang.classfile.*;
import java.lang.classfile.instruction.FieldInstruction;

/**
 * jbang's Run prints the command through its own stream on FileDescriptor.out, which System.setOut cannot catch.
 * Every read of Run.realOut becomes a read of System.out. Fails the build if jbang no longer has that field.
 * Usage: java PatchRun.java <jbang.jar> <classes dir>
 */
void main(String[] args) throws IOException {
    var entry = "dev/jbang/cli/Run.class";
    byte[] original;
    try (var jar = new JarFile(args[0]); var in = jar.getInputStream(jar.getEntry(entry))) {
        original = in.readAllBytes();
    }
    var reads = new AtomicInteger();
    CodeTransform redirect = (code, element) -> {
        if (element instanceof FieldInstruction f && f.opcode() == Opcode.GETFIELD && f.name().equalsString("realOut")) {
            reads.incrementAndGet();
            code.pop().getstatic(java.lang.constant.ClassDesc.of("java.lang.System"), "out",
                java.lang.constant.ClassDesc.of("java.io.PrintStream"));
        } else {
            code.with(element);
        }
    };
    var classFile = ClassFile.of();
    var patched = classFile.transformClass(classFile.parse(original), ClassTransform.transformingMethodBodies(redirect));
    if (reads.get() == 0) throw new IllegalStateException("Run.realOut is not read any more: check jbang's Run");
    var target = Path.of(args[1], entry);
    Files.createDirectories(target.getParent());
    Files.write(target, patched);
    System.out.println("patched " + reads.get() + " read(s) of Run.realOut");
}
