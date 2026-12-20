package pl.kuna.bindwheel;

import java.nio.file.*;
import java.util.*;

public final class PanelTest implements Canvas {
    private int painted, calls, sends;
    private String payload;
    private Bindings data;
    private Panel panel;
    private static void check(boolean b,String label) { if (!b) throw new AssertionError(label); }
    private void open() {
        panel = new Panel(data,a -> { calls++; if(a!=null) { sends++; payload=a; } },256);
    }
    private void click(int x,int y,int button) { panel.click(400,300,x,y,button,true); }
    private void on(int x,int y) { click(x+50,y+39,0); }
    private void draw() {
        painted=0;
        panel.draw(this,400,300,200,74);
        check(painted>0,"empty panel");
    }
    public void text(String s,int x,int y,int c) { painted++; }
    public int measure(String s) { return s.length()*6; }
    public void rect(int a,int b,int c,int d,int argb) { check(c>=a && d>=b,"rectangle bounds"); painted++; }
    public void quad(int id,int x,int y,int side,int u,int v,int tint,int turn) {
        check(id>=0 && id<6 && side>0 && v<=128 && u<=448 && turn>=0 && turn<8,"texture bounds");
        painted++;
    }
    private void exercise(Path path) throws Exception {
        data = new Bindings(path);
        open(); draw(); panel.click(400,300,200,74,0,false); click(200,74,0);
        check(calls==1 && sends==0,"release/click race");
        open(); click(200,74,1); draw(); on(200,30); panel.type("Pets"); on(24,87); draw();
        panel.type("Łapa"); panel.key(258,false,()->""); panel.key(86,true,()->"/pet open");
        on(185,156); on(200,204); draw();
        check(!Files.exists(path),"child draft leaked");
        on(200,204); data=new Bindings(path);
        check(!data.recovered() && data.item(-1,0) instanceof Subwheel,"load group");
        check(data.item(0,0).label().equals("Łapa") && data.item(0,0).icon()==16,"child name & icon");
        open(); click(200,74,0); draw(); check(sends==0,"subwheel ran command");
        click(200,150,0); click(200,74,0); click(200,74,0); click(200,74,0);
        check(sends==1 && payload.equals("pet open"),"single dispatch");
        open(); click(200,150,1); draw(); on(120,33); on(120,33); on(90,52); draw(); on(88,78);
        on(140,52); draw(); on(70,73); on(200,201);
        data=new Bindings(path);
        check(data.language()==UiLanguage.POLISH && data.style().transparency()==50 && !data.style().labels(),"settings");
        check(data.group(0).used()==1,"settings kept subwheel");
        open(); click(200,74,1); on(22,87); panel.type("Draft"); panel.key(256,false,()->""); panel.key(256,false,()->"");
        check(new Bindings(path).item(0,0).label().equals("Łapa"),"discard edits");
        data.update(1,new Binding("Long","/"+"x".repeat(100),2));
        panel=new Panel(data,s->{throw new AssertionError("truncated legacy command");},100);
        Wheel w=Wheel.fit(400,300,data.style());
        click(w.xAt(1,.69),w.yAt(1,.69),0);
        check(panel.wheel(),"invalid command closed panel");
    }
    public static void main(String[] args) throws Exception {
        Path tmp=Files.createTempDirectory("bindwheel-test-");
        Path file=tmp.resolve("bindwheel.json");
        try { new PanelTest().exercise(file); }
        finally { Files.deleteIfExists(file); Files.deleteIfExists(tmp); }
        System.out.println("Panel / JSON OK for "+args[0]);
    }
}
