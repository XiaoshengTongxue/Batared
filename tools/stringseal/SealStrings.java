import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Build-time string sealer.
 *
 * Replaces every String constant in compiled app classes with
 *   Strings.get(<id>)
 * and stores all literals in a single blob (native mix + AES-256-GCM) inside
 * a generated StringTable.blob() method. Static final String constants lose
 * their ConstantValue attribute and are assigned at the top of <clinit>.
 *
 * Usage: java SealStrings --classes <javac output dir> --map <persistent id map>
 */
public final class SealStrings {
    private static final String OWNER = "com/codex/xhsweb/Strings";
    private static final String TABLE = "com/codex/xhsweb/StringTable";
    private static final String PKG_PATH = "com/codex/xhsweb";
    private static final int SALT = 97;
    private static final Set<String> EXCLUDES = new HashSet<>(java.util.Arrays.asList(
            "Armor", "Vault", "Strings", "StringTable"));

    private SealStrings() {
    }

    public static void main(String[] args) throws Exception {
        File classes = null;
        File map = null;
        for (int i = 0; i < args.length; i++) {
            if ("--classes".equals(args[i]) && i + 1 < args.length) classes = new File(args[++i]);
            else if ("--map".equals(args[i]) && i + 1 < args.length) map = new File(args[++i]);
        }
        if (classes == null || map == null) {
            throw new IllegalArgumentException("--classes and --map are required");
        }
        Map<String, Integer> ids = new HashMap<>();
        List<String> values = new ArrayList<>();
        if (map.isFile()) {
            for (String line : Files.readAllLines(map.toPath(), StandardCharsets.UTF_8)) {
                if (line.isEmpty()) continue;
                int tab = line.indexOf('\t');
                if (tab <= 0) continue;
                int id = Integer.parseInt(line.substring(0, tab));
                String val = new String(Base64.getDecoder().decode(line.substring(tab + 1)), StandardCharsets.UTF_8);
                while (values.size() <= id) values.add(null);
                values.set(id, val);
                if (!ids.containsKey(val)) ids.put(val, id);
            }
        }
        Context ctx = new Context(values, ids);

        Path pkgDir = classes.toPath().resolve(PKG_PATH);
        List<Path> files = new ArrayList<>();
        if (Files.isDirectory(pkgDir)) {
            Files.walk(pkgDir).filter(p -> p.toString().endsWith(".class")).forEach(files::add);
        }
        Collections.sort(files);
        int changed = 0;
        for (Path path : files) {
            String simple = path.getFileName().toString();
            String base = simple.substring(0, simple.length() - 6);
            int dollar = base.indexOf('$');
            String top = dollar >= 0 ? base.substring(0, dollar) : base;
            if (EXCLUDES.contains(top)) continue;
            byte[] input = Files.readAllBytes(path);
            ClassReader reader = new ClassReader(input);
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            ClassVisitor visitor = new SealVisitor(writer, ctx);
            reader.accept(visitor, 0);
            byte[] output = writer.toByteArray();
            if (!java.util.Arrays.equals(input, output)) {
                Files.write(path, output);
                changed++;
            }
        }

        StringBuilder mapOut = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            mapOut.append(i).append('\t')
                    .append(Base64.getEncoder().encodeToString(values.get(i).getBytes(StandardCharsets.UTF_8)))
                    .append('\n');
        }
        File parent = map.getAbsoluteFile().getParentFile();
        if (parent != null) parent.mkdirs();
        Files.write(map.toPath(), mapOut.toString().getBytes(StandardCharsets.UTF_8));

        StringBuilder plain = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) plain.append('\n');
            plain.append(Base64.getEncoder().encodeToString(values.get(i).getBytes(StandardCharsets.UTF_8)));
        }
        byte[] sealed = seal(plain.toString().getBytes(StandardCharsets.UTF_8), SALT);
        String blob = Base64.getEncoder().encodeToString(sealed);
        Files.write(classes.toPath().resolve(TABLE + ".class"), tableClass(blob));

        System.out.println("[string-seal] scanned=" + files.size() + " rewritten=" + changed
                + " strings=" + values.size() + " blobChars=" + blob.length()
                + " tableBytes=" + sealed.length);
    }

    private static final class Context {
        final List<String> values;
        final Map<String, Integer> ids;

        Context(List<String> values, Map<String, Integer> ids) {
            this.values = values;
            this.ids = ids;
        }

        int idOf(String value) {
            Integer id = ids.get(value);
            if (id == null) {
                id = values.size();
                values.add(value);
                ids.put(value, id);
            }
            return id;
        }
    }

    private static final class SealVisitor extends ClassVisitor {
        private final Context ctx;
        private final LinkedHashMap<String, String> staticFields = new LinkedHashMap<>();
        private String owner;
        private boolean hasClinit;

        SealVisitor(ClassVisitor cv, Context ctx) {
            super(Opcodes.ASM9, cv);
            this.ctx = ctx;
        }

        @Override
        public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
            this.owner = name;
            super.visit(version, access, name, signature, superName, interfaces);
        }

        @Override
        public FieldVisitor visitField(int access, String name, String descriptor, String signature, Object value) {
            if ((access & Opcodes.ACC_STATIC) != 0 && "Ljava/lang/String;".equals(descriptor) && value instanceof String) {
                // Drop ConstantValue so the literal never reaches the dex string pool.
                staticFields.put(name, (String) value);
                return super.visitField(access, name, descriptor, signature, null);
            }
            return super.visitField(access, name, descriptor, signature, value);
        }

        @Override
        public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
            MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
            if ("<clinit>".equals(name) && "()V".equals(descriptor)) {
                hasClinit = true;
                return new ClinitVisitor(mv, owner, staticFields, ctx);
            }
            return new LiteralVisitor(mv, ctx);
        }

        @Override
        public void visitEnd() {
            if (!hasClinit && !staticFields.isEmpty()) {
                MethodVisitor mv = super.visitMethod(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
                mv.visitCode();
                for (Map.Entry<String, String> entry : staticFields.entrySet()) {
                    assign(mv, owner, entry.getKey(), ctx.idOf(entry.getValue()));
                }
                mv.visitInsn(Opcodes.RETURN);
                mv.visitMaxs(0, 0);
                mv.visitEnd();
            }
            super.visitEnd();
        }
    }

    private static final class ClinitVisitor extends MethodVisitor {
        private final String owner;
        private final LinkedHashMap<String, String> fields;
        private final Context ctx;

        ClinitVisitor(MethodVisitor mv, String owner, LinkedHashMap<String, String> fields, Context ctx) {
            super(Opcodes.ASM9, mv);
            this.owner = owner;
            this.fields = fields;
            this.ctx = ctx;
        }

        @Override
        public void visitCode() {
            mv.visitCode();
            for (Map.Entry<String, String> entry : fields.entrySet()) {
                assign(mv, owner, entry.getKey(), ctx.idOf(entry.getValue()));
            }
        }

        @Override
        public void visitLdcInsn(Object value) {
            if (value instanceof String) {
                pushString(mv, ctx.idOf((String) value));
            } else {
                super.visitLdcInsn(value);
            }
        }
    }

    private static final class LiteralVisitor extends MethodVisitor {
        private final Context ctx;

        LiteralVisitor(MethodVisitor mv, Context ctx) {
            super(Opcodes.ASM9, mv);
            this.ctx = ctx;
        }

        @Override
        public void visitLdcInsn(Object value) {
            if (value instanceof String) {
                pushString(mv, ctx.idOf((String) value));
            } else {
                super.visitLdcInsn(value);
            }
        }
    }

    private static void pushString(MethodVisitor mv, int id) {
        mv.visitLdcInsn(id);
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, OWNER, "get", "(I)Ljava/lang/String;", false);
    }

    private static void assign(MethodVisitor mv, String owner, String field, int id) {
        pushString(mv, id);
        mv.visitFieldInsn(Opcodes.PUTSTATIC, owner, field, "Ljava/lang/String;");
    }

    private static byte[] tableClass(String blob) {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_FINAL, TABLE, null, "java/lang/Object", null);
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_STATIC, "blob", "()Ljava/lang/String;", null, null);
        mv.visitCode();
        // The generated table is opaque here. A classfile's CONSTANT_Utf8 is limited
        // to 65535 modified-UTF8 bytes. Chunk only its JVM representation, not its data.
        final int limit = 16000; // at most 48000 modified-UTF8 bytes per literal
        if (blob.length() <= limit) {
            mv.visitLdcInsn(blob);
        } else {
            mv.visitTypeInsn(Opcodes.NEW, "java/lang/StringBuilder");
            mv.visitInsn(Opcodes.DUP);
            mv.visitMethodInsn(Opcodes.INVOKESPECIAL,"java/lang/StringBuilder","<init>","()V",false);
            for (int i=0; i<blob.length(); i+=limit) {
                mv.visitLdcInsn(blob.substring(i,Math.min(blob.length(),i+limit)));
                mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL,"java/lang/StringBuilder","append","(Ljava/lang/String;)Ljava/lang/StringBuilder;",false);
            }
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL,"java/lang/StringBuilder","toString","()Ljava/lang/String;",false);
        }
        mv.visitInsn(Opcodes.ARETURN);
        mv.visitMaxs(2, 0);
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static byte[] mix(byte[] data, int salt) {
        byte[] out = data.clone();
        int s = 0x9E3779B9 ^ (salt * 0x85EBCA6B) ^ 0xA3C59AC3;
        for (int i = 0; i < out.length; i++) {
            s ^= s << 13;
            s ^= s >>> 17;
            s ^= s << 5;
            int k = s ^ (s >>> 8) ^ (s >>> 16) ^ (s >>> 24);
            out[i] = (byte) (out[i] ^ (byte) (k + i * 0x3D));
        }
        return out;
    }

    private static byte[] seal(byte[] plain, int salt) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        md.update("Batared".getBytes(StandardCharsets.UTF_8));
        md.update((byte) (salt & 0xff));
        md.update((byte) ((salt >>> 8) & 0xff));
        md.update((byte) 0x7f);
        byte[] key = md.digest();
        byte[] iv = new byte[12];
        new SecureRandom().nextBytes(iv);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
        byte[] body = cipher.doFinal(mix(plain, salt));
        byte[] out = new byte[iv.length + body.length];
        System.arraycopy(iv, 0, out, 0, iv.length);
        System.arraycopy(body, 0, out, iv.length, body.length);
        return out;
    }
}
