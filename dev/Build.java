import java.io.*;
import java.util.*;
import java.nio.file.*;
import java.util.regex.*;
import java.util.jar.*;
import java.util.zip.ZipFile;
import java.util.stream.Collectors;
import javax.tools.ToolProvider;

/**
 * Minimal offline build for PrismLauncher 1.21.10. Only touches this project's build folder.
 * This closed list covers the calls in this version. Use Loom for general mod development.
 */
public class Build {
    static Path project = Path.of("").toAbsolutePath();
    static Path prism, instance, build, classes;
    static List<Path> jars = new ArrayList<>();
    static String cp() { return jars.stream().map(Path::toString).collect(Collectors.joining(File.pathSeparator)); }

    static Path first(Path folder, String glob) throws IOException {
        try (var items = Files.newDirectoryStream(folder, glob)) {
            return java.util.stream.StreamSupport.stream(items.spliterator(), false)
                    .sorted(Comparator.reverseOrder()).findFirst()
                    .orElseThrow(() -> new IOException("Could not find " + glob + " in " + folder));
        }
    }

    static void resolve() throws IOException {
        Path remap = first(instance.resolve(".fabric/remappedJars"), "minecraft-1.21.10-*");
        jars.add(remap.resolve("client-intermediary.jar"));
        Path libs = prism.resolve("libraries");
        String loader = remap.getFileName().toString().substring("minecraft-1.21.10-".length());
        jars.add(libs.resolve("net/fabricmc/fabric-loader/" + loader + "/fabric-loader-" + loader + ".jar"));
        for (String coord : List.of("com.google.code.gson:gson:2.11.0", "com.google.guava:guava:33.3.1-jre",
                "com.mojang:brigadier:1.3.10", "org.lwjgl:lwjgl-glfw:3.3.3","org.lwjgl:lwjgl:3.3.3",
                "org.joml:joml:1.10.8","org.slf4j:slf4j-api:2.0.16","com.mojang:datafixerupper:8.0.16",
                "it.unimi.dsi:fastutil:8.5.15","com.mojang:authlib:7.0.61")) {
            String[] p = coord.split(":");
            jars.add(libs.resolve(p[0].replace('.', '/') + "/" + p[1] + "/" + p[2] + "/" + p[1] + "-" + p[2] + ".jar"));
        }
        Path mods = instance.resolve("mods");
        jars.add(first(mods, "yet_another_config_lib_v3-3.8*1.21.10*fabric.jar"));
        jars.add(first(mods, "modmenu-16*.jar"));
        try (var api = new ZipFile(first(mods, "fabric-api-*1.21.10.jar").toFile())) {
            for (var entry : Collections.list(api.entries())) {
                String s = entry.getName();
                if (s.matches("META-INF/jars/fabric-(api-base|key-binding-api-v1|lifecycle-events-v1)-[^/]+\\.jar")) {
                    Path dest = build.resolve(Path.of(s).getFileName());
                    try (InputStream in = api.getInputStream(entry)) {
                        Files.copy(in, dest, StandardCopyOption.REPLACE_EXISTING);
                    }
                    jars.add(dest);
                }
            }
        }
        for (Path jar : jars) if (!Files.isRegularFile(jar)) throw new IOException("Missing " + jar);
    }

    // Exact 1.21.10 Intermediary symbols from the client signatures. No game classes are redistributed.
    static final Map<String,String> names = new HashMap<>();
    static final Pattern tokens = Pattern.compile("\"(?:\\\\.|[^\"\\\\])*\"|//[^\\n]*|\\b[A-Za-z_][A-Za-z0-9_]*\\b");
    static void add(String prefix, String pairs) {
        for (String pair : pairs.trim().split("\\s+")) {
            String[] kv = pair.split("=");
            names.put(kv[0],prefix + kv[1]);
        }
    }
    static void setupNames() {
        add("class_", "MinecraftClient=310 KeyBinding=304 InputUtil=3675 Identifier=2960 Click=11909 DrawContext=332 "
                + "Screen=437 KeyInput=11908 Text=2561 TextRenderer=327 RenderPipelines=10799 ButtonWidget=4185 TextFieldWidget=342 "
                + "Category=11900 Key=306 Type=307");
        add("field_", "KEYSYM=1668 MOUSE=1672 SCANCODE=1671 GUI_TEXTURED=56883 mouse=1729 player=1724 world=1687 "
                + "currentScreen=1755 client=22787 width=22789 height=22790 textRenderer=22793 active=22763");
        add("comp_", "x=4798 y=4799 key=4795");
        add("method_", "wasPressed=1436 matchesKey=1417 matchesMouse=1433 isPressed=1434 isUnbound=1415 getCode=1444 "
                + "getCategory=1442 getWindow=22683 getHandle=4490 isWindowFocused=1569 isCursorLocked=1613 "
                + "setScreen=1507 getNetworkHandler=1562 sendChatCommand=45730 sendMessage=7353 literal=43470 "
                + "shouldPause=25421 renderBackground=25420 render=25394 init=25426 close=25419 tick=25393 removed=25432 "
                + "keyReleased=16803 keyPressed=25404 mouseClicked=25402 mouseReleased=25406 button=74245 "
                + "drawTexture=25293 getMatrices=51448 fill=25294 drawText=51433 getWidth=1727 trimToWidth=27523 "
                + "setInitialFocus=48265 addDrawableChild=37063 setMaxLength=1880 setText=1852 getText=1882 isFocused=25370 "
                + "builder=46430 dimensions=46434 clearAndInit=41843 getLanguageManager=1526 getLanguage=4669");
    }
    static String mapped(Path file) throws IOException {
        String name = file.getFileName().toString();
        String code = Files.readString(file);
        if (!code.contains("import net.minecraft.")) return code;
        code = code.replace("Identifier.of(", "Identifier.method_60655(")
                .replace("KeyBinding.Category.create(", "KeyBinding.Category.method_74698(")
                .replace("MinecraftClient.getInstance().textRenderer","MinecraftClient.method_1551().field_1772")
                .replace("MinecraftClient.getInstance()", "MinecraftClient.method_1551()")
                .replace(".dimensions(x, y, w, h).build()", ".dimensions(x, y, w, h).method_46431()");
        StringBuilder out = new StringBuilder();
        for (String ln : code.split("\n")) {
            if (ln.startsWith("import net.minecraft.")) {
                String cls = ln.substring(ln.lastIndexOf('.') + 1, ln.indexOf(';'));
                out.append("import net.minecraft.").append(Objects.requireNonNull(names.get(cls),cls)).append(";\n");
            } else if (ln.startsWith("import ") || ln.startsWith("package ")) {
                out.append(ln).append('\n');
            } else {
                out.append(tokens.matcher(ln).replaceAll(m -> {
                    String k = m.group();
                    if ((k.equals("x") || k.equals("y") || k.equals("key") || k.equals("button"))
                            && (m.start() == 0 || ln.charAt(m.start()-1) != '.')) return k;
                    if ((k.equals("render") || k.equals("close")) && name.equals("AppearanceScreen.java")) return k;
                    if (k.equals("button") && name.equals("EditScreen.java") && !ln.contains("click.button(")) return k;
                    return Matcher.quoteReplacement(names.getOrDefault(k,k));
                })).append('\n');
            }
        }
        return out.toString();
    }

    static List<Path> files(Path dir) throws IOException {
        try (var s = Files.walk(dir)) { return s.filter(Files::isRegularFile).sorted().toList(); }
    }

    static void compile(Path root, Path dest) throws IOException {
        Files.createDirectories(dest);
        List<String> args = new ArrayList<>(List.of("--release","21","-proc:none","-Xlint:deprecation","-encoding","UTF-8","-cp",cp(),"-d",dest.toString()));
        for (Path path : files(root)) {
            if (!path.toString().endsWith(".java")) continue;
            Path src = build.resolve(path.getFileName());
            Files.writeString(src, mapped(path));
            args.add(src.toString());
        }
        int rc = ToolProvider.getSystemJavaCompiler().run(null, null, null, args.toArray(String[]::new));
        if (rc != 0) throw new IOException("Compilation failed");
    }

    static void include(JarOutputStream jar, Path root) throws IOException {
        for (Path file : files(root)) {
            String name = root.relativize(file).toString().replace('\\','/');
            JarEntry entry = new JarEntry(name);
            entry.setTime(1704067200000L);
            jar.putNextEntry(entry);
            Files.copy(file, jar);
            jar.closeEntry();
        }
    }

    public static void main(String[] args) throws Exception {
        if (ToolProvider.getSystemJavaCompiler() == null) throw new IOException("JDK 21 is required");
        prism = args.length > 0 ? Path.of(args[0]) : Path.of(System.getenv("APPDATA"), "PrismLauncher");
        String pack = args.length > 1 ? args[1] : "";
        if (pack.isBlank()) {
            System.out.print("Enter the Prism Launcher instance folder name for Fabric 1.21.10: ");
            pack = new BufferedReader(new InputStreamReader(System.in)).readLine();
        }
        if (pack == null || pack.isBlank() || Path.of(pack).getNameCount() != 1 || Path.of(pack).getRoot() != null
                || pack.equals(".") || pack.equals("..")) throw new IOException("Enter the instance folder name only.");
        instance = prism.resolve("instances").resolve(pack).resolve("minecraft");
        build = Files.createDirectories(project.resolve("build")).resolve("offline-" + System.currentTimeMillis());
        Files.createDirectories(build);
        classes = build.resolve("classes");
        resolve();
        setupNames();
        compile(project.resolve("src/main/java"), classes);
        jars.add(classes);
        jars.add(project.resolve("src/main/resources"));
        Path tests = project.resolve("src/test/java");
        if (Files.isDirectory(tests) && !files(tests).isEmpty()) {
            Path out = build.resolve("tests");
            compile(tests, out);
            jars.add(out);
            String executable = Path.of(System.getProperty("java.home"),"bin","java.exe").toString();
            int rc = new ProcessBuilder(executable, "-Dfile.encoding=UTF-8", "-cp", cp(), "pl.kuna.bindwheel.WheelTest")
                    .inheritIO().start().waitFor();
            if (rc != 0) throw new IOException("Tests failed");
        }
        Path jarPath = project.resolve("build/BindWheel-1.2.0-mc1.21.10.jar");
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jarPath))) {
            include(out, classes);
            include(out, project.resolve("src/main/resources"));
        }
        System.out.println("OK: " + jarPath);
    }
}
