package fr.traqueur.morebees.hooks;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.Handle;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.jar.JarFile;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * The hooks are compiled with one version of each plugin, and the servers have others. Here everything they use is looked
 * for in several versions, listed in {@code build.gradle.kts}. The files are only read, so the Java they need does not matter.
 */
class HookCompatibilityTest {

    private static final String VERSION = "hooks.version.";
    private static final Map<String, List<String>> PACKAGES = Map.of(
            "BetterModel", List.of("kr/toxicity/model/api/"),
            "CraftEngine", List.of("net/momirealms/craftengine/"),
            "ItemsAdder", List.of("dev/lone/itemsadder/"),
            "Jobs", List.of("com/gamingmesh/jobs/"),
            "ModelEngine", List.of("com/ticxo/modelengine/"),
            "Nexo", List.of("com/nexomc/nexo/"),
            "Oraxen", List.of("io/th0rgal/oraxen/"),
            "WorldGuard", List.of("com/sk89q/worldguard/"));

    private record Member(String owner, String name, String descriptor, boolean isStatic) {

        @Override
        public String toString() {
            return (this.isStatic ? "static " : "") + this.owner + "#" + this.name + this.descriptor;
        }
    }

    /** A class of a plugin. Its members are written with their name and their descriptor. */
    private record Declared(List<String> parents, Map<String, Boolean> members) {}

    @TestFactory
    Stream<DynamicTest> theHooksWorkWithEveryListedVersion() throws IOException {
        Set<String> classes = new HashSet<>();
        Set<Member> members = new HashSet<>();
        for (String folder : System.getProperty("hooks.classes").split(File.pathSeparator)) {
            try (Stream<Path> files = Files.walk(Path.of(folder))) {
                for (Path file : files.filter(path -> path.toString().endsWith(".class")).toList()) {
                    new ClassReader(Files.readAllBytes(file)).accept(new Uses(classes, members), ClassReader.SKIP_DEBUG);
                }
            }
        }
        return System.getProperties().stringPropertyNames().stream().filter(name -> name.startsWith(VERSION)).sorted()
                .map(name -> DynamicTest.dynamicTest(name.substring(VERSION.length()),
                        () -> check(name.substring(VERSION.length()), System.getProperty(name), classes, members)));
    }

    private static void check(String version, String jars, Set<String> classes, Set<Member> members) throws IOException {
        List<String> packages = PACKAGES.get(version.substring(0, version.indexOf('-')));
        Map<String, Declared> plugin = read(jars);
        List<String> used = classes.stream().filter(name -> packages.stream().anyMatch(name::startsWith)).toList();
        assertFalse(used.isEmpty(), "no class of this plugin is used");

        Set<String> missing = new TreeSet<>();
        used.stream().filter(name -> !plugin.containsKey(name)).forEach(missing::add);
        for (Member member : members) {
            if (plugin.containsKey(member.owner()) && !has(plugin, member.owner(), member)) {
                missing.add(member.toString());
            }
        }
        assertEquals(Set.of(), missing);
    }

    /** A member can come from a parent. One that is not in the jars, such as a Bukkit event, is trusted. */
    private static boolean has(Map<String, Declared> plugin, String owner, Member member) {
        Declared declared = plugin.get(owner);
        if (declared == null) {
            return !owner.equals("java/lang/Object");
        }
        Boolean isStatic = declared.members().get(member.name() + member.descriptor());
        if (isStatic != null) {
            return isStatic == member.isStatic();
        }
        return !member.name().equals("<init>") && declared.parents().stream().anyMatch(parent -> has(plugin, parent, member));
    }

    private static Map<String, Declared> read(String jars) throws IOException {
        Map<String, Declared> classes = new HashMap<>();
        for (String jar : jars.split(File.pathSeparator)) {
            try (JarFile file = new JarFile(jar)) {
                for (var entry : file.stream().filter(entry -> entry.getName().endsWith(".class") && !entry.getName().startsWith("META-INF/")).toList()) {
                    try (InputStream content = file.getInputStream(entry)) {
                        new ClassReader(content).accept(new Declarations(classes), ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG);
                    }
                }
            }
        }
        return classes;
    }

    private static final class Declarations extends ClassVisitor {

        private final Map<String, Declared> classes;
        private Declared current;

        private Declarations(Map<String, Declared> classes) {
            super(Opcodes.ASM9);
            this.classes = classes;
        }

        @Override
        public void visit(int version, int access, String name, String signature, String parent, String[] interfaces) {
            List<String> parents = new ArrayList<>(Arrays.asList(interfaces));
            if (parent != null) {
                parents.add(parent);
            }
            this.current = new Declared(parents, new HashMap<>());
            this.classes.put(name, this.current);
        }

        @Override
        public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
            this.add(access, name, descriptor);
            return null;
        }

        @Override
        public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value) {
            this.add(access, name, descriptor);
            return null;
        }

        private void add(int access, String name, String descriptor) {
            if ((access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) != 0) {
                this.current.members().put(name + descriptor, (access & Opcodes.ACC_STATIC) != 0);
            }
        }
    }

    private static final class Uses extends ClassVisitor {

        private final Set<String> classes;
        private final Set<Member> members;

        private Uses(Set<String> classes, Set<Member> members) {
            super(Opcodes.ASM9);
            this.classes = classes;
            this.members = members;
        }

        @Override
        public void visit(int version, int access, String name, String signature, String parent, String[] interfaces) {
            this.classes.add(parent);
            this.classes.addAll(List.of(interfaces));
        }

        @Override
        public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
            this.types(Type.getMethodType(descriptor));
            return new MethodVisitor(Opcodes.ASM9) {
                @Override
                public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
                    use(owner, name, descriptor, opcode == Opcodes.INVOKESTATIC);
                }

                @Override
                public void visitFieldInsn(int opcode, String owner, String name, String descriptor) {
                    use(owner, name, descriptor, opcode == Opcodes.GETSTATIC || opcode == Opcodes.PUTSTATIC);
                }

                @Override
                public void visitTypeInsn(int opcode, String type) {
                    types(Type.getObjectType(type));
                }

                @Override
                public void visitLdcInsn(Object value) {
                    if (value instanceof Type type) {
                        types(type);
                    }
                }

                @Override
                public void visitInvokeDynamicInsn(String name, String descriptor, Handle bootstrap, Object... arguments) {
                    types(Type.getMethodType(descriptor));
                    for (Object argument : arguments) {
                        if (argument instanceof Handle handle) {
                            use(handle.getOwner(), handle.getName(), handle.getDesc(), handle.getTag() == Opcodes.H_INVOKESTATIC);
                        } else {
                            this.visitLdcInsn(argument);
                        }
                    }
                }
            };
        }

        private void use(String owner, String name, String descriptor, boolean isStatic) {
            this.types(Type.getObjectType(owner));
            this.types(Type.getType(descriptor));
            this.members.add(new Member(owner, name, descriptor, isStatic));
        }

        private void types(Type type) {
            switch (type.getSort()) {
                case Type.METHOD -> {
                    this.types(type.getReturnType());
                    Arrays.stream(type.getArgumentTypes()).forEach(this::types);
                }
                case Type.ARRAY -> this.types(type.getElementType());
                case Type.OBJECT -> this.classes.add(type.getInternalName());
                default -> { }
            }
        }
    }
}
