import javassist.ClassPool;
import javassist.CtClass;
import javassist.CtMethod;
import javassist.CtConstructor;
import javassist.CtBehavior;
import javassist.expr.ExprEditor;
import javassist.expr.MethodCall;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import java.util.zip.*;

/**
 * Behinder Issue #313 修复器
 * 在 javafx.scene.web.WebEngine.loadContent(String) 调用前，
 * 通过正则剥离所有 HTML 标签，使 WebView 仅渲染纯文本，
 * 从根本上消除外部资源加载与 NTLM 哈希泄露风险。
 */
public class Patcher {

    static int patchedCount = 0;

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("Usage: java Patcher <input.jar> <output.jar>");
            System.exit(1);
        }
        String inputJar = args[0];
        String outputJar = args[1];

        File tmpDir = Files.createTempDirectory("behinder-patch-").toFile();
        System.out.println("[*] Tmp dir: " + tmpDir);

        // 1. 解压原 jar
        unzip(inputJar, tmpDir);

        // 2. 用 Javassist 处理目标 class
        ClassPool pool = new ClassPool(true);
        pool.appendClassPath(inputJar);

        // 扫描 net/rebeyond/behinder/ui/controller/ 目录下所有 class（含内部类）
        File ctrlDir = new File(tmpDir, "net/rebeyond/behinder/ui/controller");
        if (!ctrlDir.exists()) {
            System.err.println("[!] Controller dir not found: " + ctrlDir);
            System.exit(2);
        }
        File[] classFiles = ctrlDir.listFiles((d, n) -> n.startsWith("MainWindowController") && n.endsWith(".class"));
        if (classFiles == null || classFiles.length == 0) {
            System.err.println("[!] No MainWindowController*.class found");
            System.exit(3);
        }

        for (File cf : classFiles) {
            String className = "net.rebeyond.behinder.ui.controller." + cf.getName().replace(".class", "");
            System.out.println("[*] Inspecting: " + className);
            CtClass cc = pool.get(className);
            cc.defrost();

            ExprEditor editor = new ExprEditor() {
                @Override
                public void edit(MethodCall m) throws javassist.CannotCompileException {
                    if (("javafx.scene.web.WebEngine".equals(m.getClassName())
                            || m.getClassName().endsWith("WebEngine"))
                            && "loadContent".equals(m.getMethodName())) {
                        try {
                            // 仅处理单参数 (String) 重载
                            if (m.getMethod().getParameterTypes().length == 1) {
                                System.out.println("    [+] Patching loadContent at " + m.where().getLongName()
                                        + " line " + m.getLineNumber());
                                m.replace("{ $1 = $1 == null ? \"\" : $1.replaceAll(\"<[^>]*>\", \"\"); $_ = $proceed($$); }");
                                patchedCount++;
                            }
                        } catch (Exception e) {
                            throw new javassist.CannotCompileException(e);
                        }
                    }
                }
            };

            // 处理所有方法 + 构造函数（含 lambda、内部类合成方法）
            for (CtBehavior b : cc.getDeclaredBehaviors()) {
                b.instrument(editor);
            }

            // 写回
            cc.writeFile(tmpDir.getAbsolutePath());
            System.out.println("[*] Written: " + className);
        }

        if (patchedCount == 0) {
            System.err.println("[!] WARNING: no loadContent call patched.");
            System.exit(4);
        }
        System.out.println("[*] Total loadContent calls patched: " + patchedCount);

        // 3. 重新打包
        repack(tmpDir, inputJar, outputJar);
        System.out.println("[+] Output: " + outputJar);

        // 4. 清理临时目录
        deleteDir(tmpDir);
    }

    static void unzip(String jarPath, File destDir) throws IOException {
        try (JarFile jar = new JarFile(jarPath)) {
            Enumeration<JarEntry> entries = jar.entries();
            while (entries.hasMoreElements()) {
                JarEntry e = entries.nextElement();
                File out = new File(destDir, e.getName());
                if (e.isDirectory()) {
                    out.mkdirs();
                } else {
                    out.getParentFile().mkdirs();
                    try (InputStream in = jar.getInputStream(e);
                         OutputStream os = new FileOutputStream(out)) {
                        byte[] buf = new byte[8192];
                        int n;
                        while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
                    }
                }
            }
        }
    }

    static void repack(File srcDir, String origJarPath, String outputJar) throws IOException {
        // 保持原 jar 中条目顺序，先把 MANIFEST 写入
        try (JarFile orig = new JarFile(origJarPath);
             FileOutputStream fos = new FileOutputStream(outputJar);
             ZipOutputStream zos = new ZipOutputStream(fos)) {

            Enumeration<JarEntry> entries = orig.entries();
            Set<String> done = new HashSet<>();
            while (entries.hasMoreElements()) {
                JarEntry e = entries.nextElement();
                String name = e.getName();
                if (done.contains(name)) continue;
                done.add(name);

                // 跳过签名文件（避免签名校验失败）
                String upper = name.toUpperCase();
                if (upper.startsWith("META-INF/") &&
                        (upper.endsWith(".SF") || upper.endsWith(".RSA") || upper.endsWith(".DSA") || upper.endsWith(".EC"))) {
                    continue;
                }

                File f = new File(srcDir, name);
                ZipEntry ze = new ZipEntry(name);
                if (e.isDirectory()) {
                    zos.putNextEntry(ze);
                    zos.closeEntry();
                    continue;
                }
                if (!f.exists()) continue;
                zos.putNextEntry(ze);
                try (FileInputStream fis = new FileInputStream(f)) {
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = fis.read(buf)) > 0) zos.write(buf, 0, n);
                }
                zos.closeEntry();
            }
        }
    }

    static void deleteDir(File f) {
        if (f.isDirectory()) {
            File[] kids = f.listFiles();
            if (kids != null) for (File k : kids) deleteDir(k);
        }
        f.delete();
    }
}
