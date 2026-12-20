import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;
import java.util.*;
import java.util.zip.*;
import java.io.*;
import java.nio.file.*;

/** Local compile-only view of a vanilla client, using Forge SRG or Fabric intermediary.
 * Strip all implementations and resources. Never put this output on a runtime path. */
public class CompileApi extends Remapper {
    private final Map<String,String> types = new HashMap<>(), fields = new HashMap<>(), methods = new HashMap<>();
    private final Map<String,String[]> parents = new HashMap<>();
    private String lookup(Map<String,String> symbols, String owner, String name) {
        String direct = symbols.get(owner+"/"+name);
        if(direct!=null) return direct;
        for (String parent : parents.getOrDefault(owner, new String[0])) {
            String result=lookup(symbols,parent,name);
            if(result!=null) return result;
        }
        return null;
    }
    @Override public String map(String name) { return types.getOrDefault(name,name); }
    @Override public String mapFieldName(String owner,String name,String desc) {
        return fields.getOrDefault(owner+"/"+name,name);
    }
    @Override public String mapMethodName(String owner,String name,String desc) {
        if(name.startsWith("<")) return name;
        String m=lookup(methods,owner,name+desc);
        return m==null?name:m;
    }
    static String leaf(String full) {return full.substring(full.lastIndexOf('/')+1);}
    public static void main(String[] args) throws Exception {
        CompileApi api=new CompileApi();
        for(String line:Files.readAllLines(Path.of(args[0]))) {
            String[] t=line.split("\\s+");
            switch(t[0]) {
                case "CL:", "CLASS" -> api.types.put(t[1],t[2]);
                case "FD:" -> api.fields.put(t[1],leaf(t[2]));
                case "MD:" -> api.methods.put(t[1]+t[2],leaf(t[3]));
                case "FIELD" -> api.fields.put(t[1]+"/"+t[3],t[4]);
                case "METHOD" -> api.methods.put(t[1]+"/"+t[3]+t[2],t[4]);
            }
        }
        try(ZipFile jar=new ZipFile(args[1]);ZipOutputStream zip=new ZipOutputStream(Files.newOutputStream(Path.of(args[2])))) {
            List<ClassReader> classes=new ArrayList<>();
            for(ZipEntry e:Collections.list(jar.entries())) {
                if(!e.getName().endsWith(".class"))continue;
                ClassReader c=new ClassReader(jar.getInputStream(e));
                if(!api.map(c.getClassName()).startsWith("net/minecraft/")
                        && !c.getClassName().startsWith("net/minecraftforge/")
                        && !c.getClassName().startsWith("com/mojang/blaze3d/")) continue;
                classes.add(c);
                List<String> supers=new ArrayList<>(Arrays.asList(c.getInterfaces()));
                if(c.getSuperName()!=null)supers.add(c.getSuperName());
                api.parents.put(c.getClassName(),supers.toArray(String[]::new));
            }
            for(ClassReader c:classes) {
                ClassWriter w=new ClassWriter(0);
                c.accept(new ClassRemapper(w,api),ClassReader.SKIP_CODE|ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
                zip.putNextEntry(new ZipEntry(api.map(c.getClassName())+".class"));
                zip.write(w.toByteArray());
                zip.closeEntry();
            }
        }
    }
}
