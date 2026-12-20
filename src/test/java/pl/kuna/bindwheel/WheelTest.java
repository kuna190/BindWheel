package pl.kuna.bindwheel;

import java.nio.file.*;

public final class WheelTest {
    private static int checked;
    private static void check(boolean value, String test) {
        checked++;
        if (!value) throw new AssertionError(test);
    }

    private static void reject(String command) {
        try {
            new Binding("Test", command, 0);
            throw new AssertionError("Invalid command accepted");
        } catch (IllegalArgumentException expected) { checked++; }
    }

    public static void main(String[] args) throws Exception {
        Path tmp = Files.createTempDirectory("wheel-test-");
        try {
            exercise(tmp);
            navigation(tmp);
            localization(tmp);
        } finally {
            try (var files = Files.list(tmp)) {
                for (Path path : files.toList()) Files.deleteIfExists(path);
            }
            Files.deleteIfExists(tmp);
        }
        System.out.println("OK - " + checked + " assertions, no game or network connection used.");
    }

    private static Wheel.Action hit(Wheel.Session session, Wheel w, Bindings data, int slot, int button) {
        return session.click(w,data,true,w.xAt(slot,.69),w.yAt(slot,.69),button);
    }

    private static void localization(Path tmp) throws Exception {
        var en = UiLanguage.ENGLISH;
        check(en.keys().size() >= 119, "translation catalog");
        for (var language : UiLanguage.values()) {
            if (language == UiLanguage.AUTO) continue;
            check(language.keys().equals(en.keys()), "matching keys for " + language);
            for (var key : en.keys()) {
                if (key.startsWith("bindwheel.")) {
                    check(!language.text(key.substring("bindwheel.".length())).isBlank(), "translation " + key);
                }
            }
        }
        var file = tmp.resolve("locale.json");
        var data = new Bindings(file);
        check(data.language() == UiLanguage.AUTO, "default language");
        UiLanguage.followGame("pl_pl");
        check(data.tr("language").equals("Język"), "Polish game locale");
        UiLanguage.followGame("es_mx");
        check(data.tr("language").equals("Idioma"), "Mexican Spanish");
        UiLanguage.followGame("de-AT");
        check(data.tr("language").equals("Sprache"), "Austrian German");
        UiLanguage.followGame("fr_fr");
        check(data.tr("language").equals("Language"), "fallback to English");
        var original = new Binding("Łódź ♥", "/warp Łódź Norte", 16);
        data.update(1, original);
        var slots = new java.util.ArrayList<Binding>(java.util.Collections.nCopies(8, Binding.blank()));
        slots.set(3, original);
        data.updateGroup(7, new Subwheel("Rüstung", 17, true, slots));
        data.update(3, new Binding(UiLanguage.POLISH.text("sample.3"), "/is", 3));
        var before = com.google.gson.JsonParser.parseString(Files.readString(file)).getAsJsonObject();
        before.remove("language");
        Files.writeString(file, before.toString());
        data = new Bindings(file);
        check(!data.recovered() && data.language() == UiLanguage.AUTO, "v2 without language");
        check(data.label(-1, 3).equals("Island"), "localized legacy default");
        before.addProperty("language", "unknown");
        Files.writeString(file, before.toString());
        data = new Bindings(file);
        check(!data.recovered() && data.language() == UiLanguage.AUTO, "unknown language");
        for (var language : UiLanguage.values()) {
            data.updatePreferences(Style.DEFAULT, language);
            UiLanguage.followGame("es_es");
            data = new Bindings(file);
            check(data.language() == language, "persistent language");
            check(data.tr("language").equals(language.text("language")), "explicit language overrides game");
            check(data.label(-1, 1).equals(original.label()) && data.get(1).equals(original), "custom command");
            check(data.label(-1, 7).equals("Rüstung") && data.item(7, 3).equals(original), "custom subwheel");
            check(data.label(-1, 3).equals(language.text("sample.3")), "localized example");
            check(data.get(3).label().equals(UiLanguage.POLISH.text("sample.3")), "stored example unchanged");
            data.updateStyle(Style.DEFAULT);
            data.update(7, 3, original);
            check(new Bindings(file).language() == language, "edits preserve language");
        }
        UiLanguage.followGame("en_us");
    }

    private static void navigation(Path tmp) throws Exception {
        Path file = tmp.resolve("legacy.json");
        var old = new com.google.gson.JsonObject();
        old.addProperty("version", 1);
        var json = new com.google.gson.Gson();
        old.add("slots", json.toJsonTree(Binding.examples()));
        old.add("appearance", json.toJsonTree(Style.DEFAULT));
        String original = old.toString();
        Files.writeString(file, original);
        Bindings data = new Bindings(file);
        check(!data.recovered() && data.style().equals(Style.DEFAULT), "read v1");
        Wheel wheel = Wheel.fit(960,540,data.style());
        for (int i=0;i<8;i++) {
            check(data.item(Wheel.ROOT,i).equals(Binding.examples()[i]),"original command");
            var slots = new java.util.ArrayList<Binding>();
            for (int j=0;j<8;j++) slots.add(new Binding("Slot "+j,"/test "+i+" "+j,16+j%4));
            data.updateGroup(i,new Subwheel("Wheel "+i,16+i%4,true,slots));
            slots.clear();
            check(data.group(i).used()==8,"defensive copy");
        }
        try (var files=Files.list(tmp)) {
            var backups = files.filter(p -> p.getFileName().toString().startsWith("legacy.json.v1.")).toList();
            check(backups.size()==1 && Files.readString(backups.get(0)).equals(original), "v1 backup preserved once");
        }
        data=new Bindings(file);
        check(!data.recovered(), "load full 8-by-8 configuration");
        for (int i=0;i<8;i++) {
            check(data.item(Wheel.ROOT,i) instanceof Subwheel,"active group");
            for (int j=0;j<8;j++) {
                var session = new Wheel.Session();
                var enter=hit(session,wheel,data,i,0);
                check(enter.kind()==Wheel.Kind.ENTER && enter.payload().isEmpty() && session.page()==i,"enter with no command");
                var send=hit(session,wheel,data,j,0);
                check(send.kind()==Wheel.Kind.SEND && send.payload().equals("test "+i+" "+j),"dispatch child once");
                check(hit(session,wheel,data,j,0).kind()==Wheel.Kind.IGNORE,"ignore duplicate");
                check(data.item(i,j).icon()==16+j%4,"icon mapping");
                var aborted = new Wheel.Session();
                hit(aborted,wheel,data,i,0);
                check(aborted.click(wheel,data,false,wheel.xAt(j,.69),wheel.yAt(j,.69),0).kind()==Wheel.Kind.CLOSE,"release beats child click");
                check(hit(aborted,wheel,data,j,0).kind()==Wheel.Kind.IGNORE,"no dispatch after cancellation");
            }
            var navigate = new Wheel.Session();
            hit(navigate,wheel,data,i,0);
            check(navigate.click(wheel,data,true,wheel.cx(),wheel.cy(),0).kind()==Wheel.Kind.BACK
                    && navigate.page()==Wheel.ROOT,"center returns");
            int other=(i+1)%8;
            check(hit(navigate,wheel,data,other,0).kind()==Wheel.Kind.ENTER,"switch categories");
            check(hit(navigate,wheel,data,3,1).kind()==Wheel.Kind.EDIT && navigate.page()==other,"edit correct child");
            check(hit(new Wheel.Session(),wheel,data,i,1).kind()==Wheel.Kind.EDIT,"edit category");
        }
        data.update(4,6,Binding.blank());
        var empty = new Wheel.Session();
        hit(empty,wheel,data,4,0);
        check(hit(empty,wheel,data,6,0).kind()==Wheel.Kind.IGNORE,"empty child");
        check(hit(empty,wheel,data,6,1).kind()==Wheel.Kind.EDIT,"edit empty child");
        var prior = data.get(4);
        data.update(4,prior);
        data=new Bindings(file);
        check(data.item(-1,4).equals(prior) && !data.group(4).enabled(), "restore previous command");
        check(data.group(4).used()==7 && data.group(4).items().get(6).empty(),"park children");
        data.updateGroup(4,new Subwheel("New name",18,true,data.group(4).items()));
        check(new Bindings(file).group(4).used()==7,"renaming preserves children");
        data.updateStyle(Style.DEFAULT);
        check(new Bindings(file).item(4,0).label().equals("Slot 0"),"style save preserves group");
    }

    private static void exercise(Path tmp) throws Exception {
        Path file = tmp.resolve("bindwheel.json");
        Bindings data = new Bindings(file);
        check(!data.recovered() && data.style().equals(Style.DEFAULT), "defaults");
        var key = new Wheel.Trigger();
        check(!key.poll(false, true, true), "release before first tick");
        check(!key.poll(true, true, false), "typing in chat");
        check(!key.poll(true, true, true), "do not pop up on return from chat");
        key.released();
        check(key.poll(true, true, true), "opening press");
        for (int i = 0; i < 12; i++) check(!key.poll(true, i % 2 == 0, true), "no repeats");
        check(!key.poll(false, false, true), "release");
        check(key.poll(true, true, true), "reopen after release");
        for (int scale = 60; scale <= 140; scale += 5) {
            Style style = new Style(1,2,3,4,5,0,20,50,45,scale,true,true,true,true,true);
            for (int[] screen : new int[][] {{320,240},{427,240},{640,360},{960,540},{853,481},{1366,768},{1920,1080}}) {
                Wheel w = Wheel.fit(screen[0], screen[1], style);
                check(w.cy() + w.r() + 10 <= screen[1] && w.cx() - w.r() >= 0, "bounded layout");
                check(w.pick(w.cx(), w.cy()) == -1, "center");
                check(w.pick(w.cx()+w.r(),w.cy()) == -1, "outside");
                check(w.pick(Double.NaN,0) == -1, "invalid position");
                for (int i = 0; i < Wheel.SLOTS; i++) {
                    var x = w.xAt(i, .69);
                    var y = w.yAt(i, .69);
                    check(w.pick(x,y) == i, "sector " + i);
                    double seam = (i + .5) * Wheel.STEP;
                    check(w.pick(w.cx()+w.r()*.68*Math.sin(seam),w.cy()-w.r()*.68*Math.cos(seam)) == -1, "gap");
                    var one = new Wheel.Session();
                    var result = one.click(w,data,true,x,y,Wheel.LEFT);
                    check(result.kind() == Wheel.Kind.SEND && result.payload().equals(data.get(i).command().substring(1)), "correct command");
                    check(one.click(w,data,true,x,y,Wheel.LEFT).kind() == Wheel.Kind.IGNORE, "no double dispatch");
                    var cancelled = new Wheel.Session();
                    cancelled.cancel();
                    check(cancelled.click(w,data,true,x,y,Wheel.LEFT).kind() == Wheel.Kind.IGNORE, "release cancels");
                    check(new Wheel.Session().click(w,data,false,x,y,Wheel.LEFT).kind() == Wheel.Kind.CLOSE, "release/click race");
                    check(new Wheel.Session().click(w,data,true,x,y,Wheel.RIGHT).kind() == Wheel.Kind.EDIT, "editor only");
                    check(new Wheel.Session().click(w,data,true,x,y,2).kind() == Wheel.Kind.IGNORE, "middle click");
                }
            }
        }
        Wheel w = Wheel.fit(640, 360, data.style());
        var neutral = new Wheel.Session();
        check(neutral.click(w,data,true,w.cx(),w.cy(),Wheel.LEFT).kind() == Wheel.Kind.IGNORE, "center left");
        check(neutral.click(w,data,true,-1,-1,Wheel.LEFT).kind() == Wheel.Kind.IGNORE, "outside left");
        check(neutral.click(w,data,true,w.cx(),w.cy(),Wheel.RIGHT).kind() == Wheel.Kind.STYLE, "appearance only");
        check(neutral.click(w,data,true,w.xAt(0,.69),w.yAt(0,.69),0).kind() == Wheel.Kind.IGNORE, "closed on appearance");
        check(!Files.exists(file), "no automatic file mutation");

        Binding b = new Binding("Łowienie", "  warp Łódź  ", 8);
        check(b.command().equals("/warp Łódź"), "slash normalization and Unicode");
        check(new Binding("", "home dom", 1).label().equals("home"), "automatic name");
        check(new Binding("", "//wand", 1).command().equals("//wand"), "double slash preserved");
        reject("/"); reject(" /   command"); reject("/spawn\n/warp"); reject("//"); reject("x".repeat(256)); reject("/cmd\u00A7k");
        data.update(1,b);
        data.update(2,Binding.blank());
        Style theme = new Style(0x224466,0x423388,0xFBD998,0xFFFFFF,0xEEFFFF,42,18,40,2,135,false,true,false,false,true);
        data.updateStyle(theme);
        Bindings roundTrip = new Bindings(file);
        check(roundTrip.get(1).equals(b) && roundTrip.get(2).empty(), "persistent slots");
        check(roundTrip.style().equals(theme), "persistent appearance");
        check(!roundTrip.recovered(), "valid JSON");
        check(new Wheel.Session().click(w,roundTrip,true,w.xAt(2,.68),w.yAt(2,.68),0).kind()==Wheel.Kind.IGNORE,"empty slot");
        check(new Wheel.Session().click(w,roundTrip,true,w.xAt(2,.68),w.yAt(2,.68),1).kind()==Wheel.Kind.EDIT,"edit empty");
        check(Style.tint(0x123456,0)==0x123456 && Style.tint(0x123456,100)==0xFF123456, "alpha limits");
        Style clamped = new Style(0,0,0,0,0,-12,110,14,500,450,false,false,false,false,false);
        check(clamped.size()==140 && clamped.dim()==100 && clamped.transparency()==0 && clamped.labels(), "guard bad settings");

        Files.writeString(file, "{broken");
        Bindings recovered = new Bindings(file);
        check(recovered.recovered(), "detect corruption");
        for (int i=0;i<8;i++) check(recovered.get(i).empty(), "no commands after corruption");
        recovered.update(0,b);
        try (var files = Files.list(tmp)) {
            var backup = files.filter(p -> p.toString().endsWith(".bak")).findFirst().orElseThrow();
            check(Files.readString(backup).equals("{broken"), "backup preserved");
        }
        check(new Bindings(file).get(0).equals(b), "repair");
    }
}
