package pl.kuna.bindwheel;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/** A single screen stays open while navigating and editing. All edits are staged. */
final class Panel {
    interface Host {
        void exit(String commandWithoutSlash);
    }
    private static final int LIGHT = 0xffecf6ff, MUTED = 0xffabc3da, MINT = 0xff66f2d4;
    private static final int BASE = 0xff101c2d, CONTROL = 0xff23354c, ACTIVE = 0xff24565b;
    private final Bindings data;
    private final Host host;
    private final int commandLimit;
    private final Wheel.Session session = new Wheel.Session();
    private enum Mode { WHEEL, EDIT, STYLE, CLOSED }
    private Mode mode = Mode.WHEEL;
    private int page, slot, icon, field, cursor;
    private String label = "", command = "", error = "";
    private boolean selectAll, group, inChild;
    private String category;
    private int categoryIcon, parent;
    private List<Binding> children;
    private UiLanguage language;
    private int tab, color;
    private final int[] values = new int[10];
    private final boolean[] flags = new boolean[5];
    private static final String[] KEYS = {"ring","center","accent","text","icons",
            "transparency","hub","selection","dim","size","labels","symbols","hints","preview","trim"};
    private int x, y, mx, my;
    private Canvas g;
    private int pressed;

    Panel(Bindings data, Host host, int commandLimit) {
        this.data = data;
        this.host = host;
        this.commandLimit = commandLimit;
        language = data.language();
    }

    boolean wheel() { return mode == Mode.WHEEL; }
    boolean editing() { return mode == Mode.EDIT; }
    void cancel() { session.cancel(); mode = Mode.CLOSED; }
    private void close(String action) { cancel(); host.exit(action); }
    private String t(String key) { return language.text(key); }

    void draw(Canvas canvas, int width, int height, int mouseX, int mouseY) {
        if (mode == Mode.CLOSED) return;
        if (wheel()) {
            Style s = data.style();
            Wheel w = Wheel.fit(width, height, s);
            if (s.dim() > 0) canvas.rect(0, 0, width, height, Style.tint(0, s.dim()));
            WheelPainter.paint(canvas, w, s, data, w.pick(mouseX, mouseY), false, session.page());
            if (!error.isEmpty() || data.recovered())
                canvas.center(error.isEmpty() ? t("error.load") : error, width/2, 4, 0xffff9881, width-6);
            return;
        }
        canvas.rect(0, 0, width, height, 0xb000050f);
        layout(canvas, width, height, mouseX, mouseY, -1);
    }

    void click(int width, int height, double mouseX, double mouseY, int button, boolean held) {
        if (mode == Mode.CLOSED) return;
        if (!wheel()) {
            if (button == 0) layout(null, width, height, (int)mouseX, (int)mouseY, button);
            return;
        }
        int currentPage = session.page();
        Wheel w = Wheel.fit(width, height, data.style());
        int hit = w.pick(mouseX, mouseY);
        if (held && button == 0 && hit >= 0 && data.item(currentPage,hit) instanceof Binding
                && ((Binding)data.item(currentPage,hit)).command().length() > commandLimit) {
            error = t("error.length").replace("256", Integer.toString(commandLimit));
            return;
        }
        Wheel.Action a = session.click(w, data, held, mouseX, mouseY, button);
        switch (a.kind()) {
            case CLOSE: close(null); break;
            case SEND: close(a.payload()); break;
            case STYLE:
                mode = Mode.STYLE;
                loadStyle(data.style());
                break;
            case EDIT:
                mode = Mode.EDIT;
                page = currentPage;
                slot = a.slot();
                loadItem(page == -1 ? data.get(slot) : (Binding)data.item(page, slot));
                Subwheel existing = page == -1 ? data.group(slot) : null;
                if (existing != null && existing.enabled()) editGroup(existing);
                break;
            default: error = "";
        }
    }

    private void loadItem(Binding b) {
        group = false;
        label = b.label();
        command = b.command();
        icon = b.icon();
        focus(0);
    }
    private void editGroup(Subwheel s) {
        group = true;
        label = s == null ? label : s.label();
        icon = s == null ? icon : s.icon();
        children = new ArrayList<>(s == null ? Collections.nCopies(8, Binding.blank()) : s.items());
        focus(0);
    }
    private void enterChild(int id) {
        category = label;
        categoryIcon = icon;
        parent = slot;
        slot = id;
        inChild = true;
        loadItem(children.get(id));
    }
    private void returnToGroup() {
        label = category;
        icon = categoryIcon;
        slot = parent;
        group = true;
        inChild = false;
        focus(0);
    }
    private void save() {
        try {
            if (mode == Mode.STYLE) data.updatePreferences(style(), language);
            else if (group) data.updateGroup(slot, new Subwheel(label, icon, true, children));
            else {
                Binding b = new Binding(label, command, icon);
                if (b.command().length() > commandLimit) throw new IllegalArgumentException("error.length");
                if (inChild) {
                    children.set(slot, b);
                    returnToGroup();
                    return;
                }
                data.update(page, slot, b);
            }
            close(null);
        } catch (IllegalArgumentException ex) {
            error = t(ex.getMessage()).replace("256", Integer.toString(commandLimit));
        } catch (IOException | SecurityException ex) {
            error = t("error.save");
        }
    }
    private String current() { return field == 0 ? label : command; }
    private void focus(int f) {
        field = f;
        cursor = current().length();
        selectAll = true;
        error = "";
    }
    private void replace(String s, int next) {
        if (s.length() > (field == 0 ? Binding.MAX_LABEL : commandLimit)) {
            error = t(field == 0 ? "error.label" : "error.length").replace("256", Integer.toString(commandLimit));
            return;
        }
        try { Binding.checkText(s); }
        catch (IllegalArgumentException ex) { error = t("error.text"); return; }
        if (field == 0) label = s;
        else command = s;
        cursor = next;
        selectAll = false;
        error = "";
    }
    void type(String s) {
        if (mode != Mode.EDIT || s == null || s.isEmpty()) return;
        if (selectAll) replace(s, s.length());
        else replace(current().substring(0,cursor) + s + current().substring(cursor), cursor+s.length());
    }

    // Normalized GLFW key numbers. The legacy adapter translates LWJGL 2 keys.
    void key(int code, boolean control, Supplier<String> clipboard) {
        if (mode == Mode.CLOSED) return;
        if (code == 256) {
            if (inChild) returnToGroup(); else close(null);
            return;
        }
        if (mode != Mode.EDIT) return;
        String s = current();
        if (control && code == 65) { selectAll = true; cursor = s.length(); return; }
        if (control && code == 86) { type(clipboard.get()); return; }
        switch (code) {
            case 257: case 335: save(); return;
            case 258: if (!group) focus(1-field); return;
            case 259: case 261:
                if (selectAll) replace("",0);
                else if (code == 259 && cursor > 0) {
                    int prev = s.offsetByCodePoints(cursor, -1);
                    replace(s.substring(0,prev) + s.substring(cursor), prev);
                } else if (code == 261 && cursor < s.length())
                    replace(s.substring(0,cursor) + s.substring(s.offsetByCodePoints(cursor,1)),cursor);
                return;
            case 263: if (cursor > 0) cursor = s.offsetByCodePoints(cursor, -1); break;
            case 262: if (cursor < s.length()) cursor = s.offsetByCodePoints(cursor, 1); break;
            case 268: cursor = 0; break;
            case 269: cursor = s.length(); break;
            default: return;
        }
        selectAll = false;
    }

    private void layout(Canvas canvas, int w, int h, int mouseX, int mouseY, int button) {
        x = w / 2 - 150;
        y = Math.max(0, h / 2 - 111);
        mx = mouseX - x;
        my = mouseY - y;
        g = canvas;
        pressed = button;
        try {
            box(0,0,300,222,BASE);
            box(0,0,300,2,MINT);
            boolean prefs = mode == Mode.STYLE;
            String title = prefs ? t("settings.appearance") : t("edit.title")+"  /  "+(slot+1);
            center("BindWheel   ·   "+title,150,9,LIGHT,288);
            if (prefs) settings(); else editor();
            if (hit(9,195,135,20,t("edit.cancel"),false)) {
                if (inChild) returnToGroup(); else close(null);
            } else if (hit(149,195,142,20,t(inChild ? "edit.done" : "edit.save"),true)) save();
            if (!error.isEmpty()) center(error,150,182,0xffff9983,288);
        } finally { g = null; }
    }
    private void box(int a,int b,int w,int h,int c) {
        if (g != null) g.rect(x+a, y+b, x+a+w, y+b+h, c);
    }
    private void center(String s,int a,int b,int c,int max) {
        if (g != null) g.center(s,x+a,y+b,c,max);
    }
    private boolean over(int a,int b,int w,int h) {
        return mx>=a && mx<a+w && my>=b && my<b+h;
    }
    private boolean hit(int a,int b,int w,int h,String s,boolean active) {
        boolean hover = over(a,b,w,h);
        box(a,b,w,h,hover ? 0xff35657a : active ? ACTIVE : CONTROL);
        if (active || hover) box(a,b+h-1,w,1,MINT);
        center(s,a+w/2,b+(h-8)/2,active ? MINT : LIGHT,w-5);
        if (pressed == 0 && hover) { pressed = -1; return true; }
        return false;
    }
    private void input(int f,int pos,String caption,String s) {
        center(caption,67,pos+5,MUTED,111);
        boolean active = field == f;
        if (hit(126,pos,165,18,"",active)) focus(f);
        if (g == null) return;
        if (active && selectAll) box(128,pos+2,161,13,0xff395d80);
        if (active && !selectAll) {
            String left = s.substring(0,cursor);
            while (g.measure(left)>141) left = left.substring(left.offsetByCodePoints(0,1));
            s = left+"|"+s.substring(cursor);
        }
        center(s,208,pos+5,LIGHT,157);
    }

    private void editor() {
        if (page == Wheel.ROOT && !inChild) {
            if (hit(9,23,138,18,t("edit.command"),!group) && group) loadItem(data.get(slot));
            if (hit(151,23,140,18,t("wheel.sub"),group) && !group) editGroup(data.group(slot));
        } else center(inChild ? category : data.group(page).label(),150,28,MINT,275);
        input(0,46,t(group ? "edit.subname" : "edit.name"),label);
        if (group) {
            center(t("edit.select"),150,69,MUTED,284);
            for (int i=0;i<8;i++) {
                if (hit(10+35*i,81,33,18,""+(i+1),!children.get(i).empty())) { enterChild(i); return; }
            }
        } else {
            input(1,69,t("edit.command"),command);
            if (hit(9,92,96,17,t("edit.clear"),false)) loadItem(Binding.blank());
            center(t("edit.example"),198,97,MUTED,180);
        }
        center(t("edit.icon")+"  ·  "+t("icon."+icon),150,112,MINT,270);
        for (int i=0;i<20;i++) {
            int a = 11 + i%10*28, b = 124 + i/10*24;
            if (hit(a,b,26,22,"",i==icon)) icon=i;
            if (g!=null) g.icon(i,x+a+13,y+b+11,16,i==icon ? MINT : LIGHT);
        }
        if (error.isEmpty()) center(t(data.recovered() ? "edit.backup" : group ? "edit.save_all" :
                inChild ? "edit.finish" : "edit.remove"),150,180,MUTED,288);
    }

    private void loadStyle(Style a) {
        int[] v = {a.ring(),a.center(),a.accent(),a.text(),a.icons(),a.transparency(),
                a.centerTransparency(),a.selectionTransparency(),a.dim(),a.size()};
        boolean[] f = {a.labels(),a.symbols(),a.hints(),a.previewCommand(),a.trim()};
        System.arraycopy(v,0,values,0,10);
        System.arraycopy(f,0,flags,0,5);
    }
    private Style style() {
        return new Style(values[0],values[1],values[2],values[3],values[4],values[5],values[6],values[7],
                values[8],values[9],flags[0],flags[1],flags[2],flags[3],flags[4]);
    }
    private int slider(int pos,int value,int min,int max,int tint) {
        int px = Math.round((value-min)*156f/(max-min));
        box(10,pos+3,157,6,CONTROL);
        box(10,pos+3,px+1,6,tint);
        box(9+px,pos,3,12,LIGHT);
        if (pressed==0 && over(9,pos-1,159,14)) {
            pressed = -1;
            return Math.max(min, Math.min(max,min+Math.round((mx-10)*(max-min)/156f)));
        }
        return value;
    }
    private void settings() {
        if (hit(9,23,282,18,t("language")+"   /   "+(language==UiLanguage.AUTO?t("auto"):language.nativeName),true)) {
            UiLanguage[] options = UiLanguage.values();
            language = options[(language.ordinal()+1)%options.length];
        }
        if (hit(9,45,52,16,"RGB",tab==0)) tab=0;
        if (hit(63,45,52,16,"%",tab==1)) tab=1;
        if (hit(117,45,52,16,"Aa",tab==2)) tab=2;
        if (tab == 0) {
            if (hit(9,66,160,17,"<  "+t("settings."+KEYS[color])+"  >",true))
                color=(color+(mx<89?4:1))%5;
            int[] tint = {0xffff716e,0xff73e7a5,0xff77abff};
            for (int i=0;i<3;i++) {
                int shift = 16 - i*8, part = (values[color]>>shift)&255;
                center("RGB".substring(i,i+1)+"  "+part,89,87+i*24,LIGHT,150);
                int next=slider(97+i*24,part,0,255,tint[i]);
                values[color]=(values[color]&~(255<<shift)) | next<<shift;
            }
            box(10,165,157,10,0xff000000|values[color]);
            center(String.format(Locale.ROOT,"#%06X",values[color]),89,166,LIGHT,150);
        } else if (tab==1) {
            for (int i=5;i<10;i++) {
                int b=65+23*(i-5);
                center(t("settings."+KEYS[i])+"  "+values[i]+"%",89,b,LIGHT,160);
                values[i]=slider(b+10,values[i],i==9?60:0,i==9?140:100,MINT);
            }
        } else {
            for (int i=0;i<5;i++) {
                if (hit(9,66+i*22,160,19,(flags[i]?"+ ":"- ")+t("settings."+KEYS[10+i]),flags[i])) {
                    flags[i]=!flags[i];
                    if (!flags[0] && !flags[1]) flags[i==0?1:0]=true;
                }
            }
        }
        if (hit(175,144,116,17,t("settings.violet"),false))
            loadStyle(new Style(0x231635,0x100c21,0xffd26e,0xfff6df,0xe6d7ff,22,10,60,15,100,true,true,true,true,true));
        if (hit(175,164,116,17,t("settings.reset"),false)) loadStyle(Style.DEFAULT);
        if (g != null) {
            Style a = style();
            Style preview = new Style(a.ring(),a.center(),a.accent(),a.text(),a.icons(),a.transparency(),
                    a.centerTransparency(),a.selectionTransparency(),a.dim(),a.size(),a.labels(),a.symbols(),false,
                    a.previewCommand(),a.trim());
            WheelPainter.paint(g,new Wheel(x+233,y+93,Math.min(56,Math.round(a.size()*.49f))),preview,data,1,true,Wheel.ROOT);
        }
    }
}
