import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * The bundled Astolfo mixins dereference AstolfoclientClient.moduleManager without a null check in a
 * few HUD/render handlers. Astolfo's own client entrypoint never runs inside OctoClient, so the field
 * stays null and the game crashes as soon as a world renders. This tool adds a null guard at the
 * start of those handlers and writes the fixed classes into the build output, where they override the
 * copies from the base jar.
 */
public class PatchAstolfoMixins {
   private static final String DIR = "xyz/angames/astolfoclient/client/mixin/";
   private static final String MODULE_DIR = "xyz/angames/astolfoclient/client/module/modules/";
   private static final String OWNER = "xyz/angames/astolfoclient/client/AstolfoclientClient";
   private static final String FIELD = "moduleManager";
   private static final String CHAT_OWNER = "xyz/angames/astolfoclient/client/AstolfoclientClient";
   private static final Map<String, List<String>> TARGETS = new LinkedHashMap<>();

   static {
      TARGETS.put(DIR + "ProjectileEntityMixin", List.of("onEntityHit"));
      TARGETS.put(DIR + "PlayerEntityModelMixin", List.of("swellBabyHead"));
      TARGETS.put(DIR + "MixinLivingEntityRenderer", List.of("renderCustomModel"));
      TARGETS.put(DIR + "MixinItemEntityRenderer", List.of("onRender"));
      TARGETS.put(DIR + "InGameHudMixin", List.of("onRenderCrosshair", "onRenderHotbar", "onAfterRenderHotbar"));
      TARGETS.put(DIR + "ChatInputSuggestorMixin", List.of("onRefresh"));
      TARGETS.put(MODULE_DIR + "TargetEspModule", List.of("addTargetEffect", "addTargetAttack"));
   }

   public static void main(String[] args) throws Exception {
      Path baseJar = Path.of(args[0]);
      Path outDir = Path.of(args[1]);
      int patched = 0;

      try (ZipFile zip = new ZipFile(baseJar.toFile())) {
         for (Map.Entry<String, List<String>> entry : TARGETS.entrySet()) {
            ZipEntry classEntry = zip.getEntry(entry.getKey() + ".class");
            if (classEntry == null) {
               throw new IllegalStateException("Missing class in base jar: " + entry.getKey());
            }

            ClassNode cn = new ClassNode();
            new ClassReader(zip.getInputStream(classEntry).readAllBytes()).accept(cn, 0);

            for (String methodName : entry.getValue()) {
               MethodNode target = null;
               for (MethodNode method : cn.methods) {
                  if (method.name.equals(methodName)) {
                     target = method;
                     break;
                  }
               }
               if (target == null) {
                  throw new IllegalStateException("Missing method: " + entry.getKey() + "." + methodName);
               }
               if (Type.getReturnType(target.desc).getSort() != Type.VOID) {
                  throw new IllegalStateException("Expected void handler: " + methodName);
               }

               String fieldName = entry.getKey().endsWith("ChatInputSuggestorMixin") ? "commandManager" : FIELD;
               FieldInsnNode field = null;
               for (AbstractInsnNode insn : target.instructions) {
                  if (insn instanceof FieldInsnNode f && f.getOpcode() == Opcodes.GETSTATIC
                     && f.owner.equals(OWNER) && f.name.equals(fieldName)) {
                     field = f;
                     break;
                  }
               }
               if (field == null) {
                  throw new IllegalStateException("No " + fieldName + " access in " + methodName);
               }

               LabelNode proceed = new LabelNode();
               InsnList guard = new InsnList();
               guard.add(new FieldInsnNode(Opcodes.GETSTATIC, field.owner, field.name, field.desc));
               guard.add(new JumpInsnNode(Opcodes.IFNONNULL, proceed));
               guard.add(new InsnNode(Opcodes.RETURN));
               guard.add(proceed);
               target.instructions.insert(guard);
               patched++;
               System.out.println("patched " + entry.getKey() + "." + methodName);
            }

            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES) {
               @Override
               protected String getCommonSuperClass(String type1, String type2) {
                  try {
                     return super.getCommonSuperClass(type1, type2);
                  } catch (Throwable failure) {
                     return "java/lang/Object";
                  }
               }
            };
            cn.accept(writer);
            Path dest = outDir.resolve(entry.getKey() + ".class");
            Files.createDirectories(dest.getParent());
            Files.write(dest, writer.toByteArray());
         }
      }

      if (patched != 10) {
         throw new IllegalStateException("Expected 10 patches, got " + patched);
      }
      System.out.println("Astolfo mixin patches applied: " + patched);
   }
}
