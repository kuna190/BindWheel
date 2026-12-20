import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;

/** Generate the original masks, icon atlas, and mod icon from geometric primitives. */
public class Artwork {
    static final Path root = Path.of("src/main/resources/assets/bindwheel");
    static final Path gui = root.resolve("textures/gui");
    static final double STEP = Math.PI / 4, HALF = STEP / 2 - .013;
    static final double INNER = .4375, OUTER = .9453125;
    static final int SIZE = 512, SS = 3;
    static final String[] NAMES = {"sectors", "hub", "detail", "selection", "edge"};
    static void export(BufferedImage image, String name) throws Exception {
        Path path = gui.resolve(name + ".png");
        ImageIO.write(image, "png", path.toFile());
        Files.writeString(gui.resolve(name + ".png.mcmeta"), "{\"texture\":{\"blur\":true,\"clamp\":true}}\n");
    }
    static void masks() throws Exception {
        BufferedImage[] layers = new BufferedImage[NAMES.length];
        for (int i=0; i<layers.length; i++) layers[i]=new BufferedImage(SIZE,SIZE,BufferedImage.TYPE_INT_ARGB);
        double[] a = new double[5];
        for (int y=0;y<SIZE;y++) for (int x=0;x<SIZE;x++) {
            java.util.Arrays.fill(a,0);
            for (int u=0;u<SS;u++) for (int v=0;v<SS;v++) {
                double dx = (x+(u+.5)/SS)/256.-1, dy=(y+(v+.5)/SS)/256.-1;
                double r = Math.hypot(dx,dy), angle=Math.atan2(dx,-dy);
                double local = Math.abs(Math.IEEEremainder(angle,STEP));
                boolean in = local < HALF && r >= INNER && r <= OUTER;
                if (in) a[0]+=1;
                if (r <= .418) a[1]+=1;
                double detail=0, edge=0;
                if (r >= .413 && r <= .421) detail=.78;
                if (in && (r < .45 || r > .940)) detail=.40;
                if (in && local > HALF-.005) detail=.21;
                if (in && r>.88) {
                    double tick = Math.abs(Math.IEEEremainder(angle, STEP/8));
                    if (tick < .0035 && r <= .917 && r >= (local < .01 ? .887 : .903)) detail=.78;
                    if (local < .009 && r >= .892 && r <= .924) detail=1;
                }
                a[2] += detail;
                if (Math.abs(angle) < HALF && r>=INNER && r<=OUTER) {
                    a[3] += .92 - (r-INNER)*.90;
                    if (r < .455 || r > .933) edge=1;
                    if (r>.455 && r<.52) edge=Math.max(edge, .17*(.52-r)/.065);
                    if (Math.abs(angle) > HALF-.007) edge=Math.max(edge,.65);
                }
                if (Math.abs(angle) < HALF && r>=.412 && r<=.423) edge=1;
                if (Math.abs(dx)+Math.abs(dy+.970)<.021) edge=1;
                a[4]+=edge;
            }
            for (int i=0; i<layers.length; i++) {
                int alpha = Math.min(255,(int)Math.round(255*a[i]/(SS*SS)));
                layers[i].setRGB(x,y,alpha<<24 | 0xFFFFFF);
            }
        }
        for (int i=0; i<layers.length; i++) export(layers[i], NAMES[i]);
    }

    static void path(Graphics2D g, boolean fill, double... p) {
        Path2D.Double b = new Path2D.Double();
        b.moveTo(p[0],p[1]);
        for (int i=2;i<p.length;i+=2) b.lineTo(p[i],p[i+1]);
        if (fill) {b.closePath();g.fill(b);} else g.draw(b);
    }
    static void line(Graphics2D g,double... p) { path(g,false,p); }
    static void solid(Graphics2D g,double... p) { path(g,true,p); }
    static void ring(Graphics2D g,double x,double y,double r) {g.draw(new Ellipse2D.Double(x-r,y-r,2*r,2*r));}
    static void dot(Graphics2D g,double x,double y,double r) {g.fill(new Ellipse2D.Double(x-r,y-r,2*r,2*r));}
    static void stroke(Graphics2D g,float w) {g.setStroke(new BasicStroke(w,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));}
    static void shape(Graphics2D g, int id) {
        stroke(g,1.95f);
        switch (id) {
            case 0 -> { // waypoint
                var b = new Path2D.Double(); b.moveTo(12,21);
                b.curveTo(10,18,4,13,4,9); b.curveTo(4,-1,20,-1,20,9);
                b.curveTo(20,13,14,18,12,21);g.draw(b);ring(g,12,9,2.7);
            }
            case 1 -> { // book
                line(g,2,4,7,4,12,6,17,4,22,4,22,18,17,18,12,20,7,18,2,18,2,4);
                line(g,12,6,12,20); stroke(g,1.45f);line(g,5,8,8,9);line(g,5,12,8,13);
                line(g,16,9,19,8);line(g,16,13,19,12);
            }
            case 2 -> { // astral star
                solid(g,11,1,13.8,9.3,22,12,13.8,14.7,11,23,8.2,14.7,1,12,8.2,9.3);
                solid(g,19,1,20,3.8,23,5,20,6.1,19,9,18,6.1,15,5,18,3.8);
                dot(g,4,18.5,1.4);
            }
            case 3 -> { // floating island with tree
                line(g,2,12,22,12,18,17,15,17,12,22,8,17,6,17,2,12);
                line(g,12,11,12,7);solid(g,12,1,18,8,6,8);stroke(g,1.4f);line(g,8,12,10,16);
            }
            case 4 -> {
                line(g,2,7,5,4,19,4,22,7,22,20,2,20,2,7,22,7);
                line(g,2,12,9,12);line(g,15,12,22,12);g.fillRoundRect(10,10,4,6,1,1);
            }
            case 5 -> {
                line(g,4,9,11,2,19,10,12,17,4,9);line(g,3,10,12,1);line(g,11,18,20,9);
                stroke(g,3);line(g,8,14,2,20);stroke(g,2);line(g,12,21,22,21);
            }
            case 6 -> {
                g.draw(new Ellipse2D.Double(3,3,18,6));line(g,3,6,3,18);line(g,21,6,21,18);
                for (int yy=7;yy<=15;yy+=4)g.drawArc(3,yy,18,6,180,180);
            }
            case 7 -> {ring(g,12,12,10);solid(g,18,6,14,14,6,18,10,10);g.setComposite(AlphaComposite.Clear);dot(g,12,12,1.1);}
            case 8 -> {line(g,2,11,12,2,22,11);line(g,5,9,5,21,10,21,10,15,14,15,14,21,19,21,19,9);}
            case 9 -> { // crossed blades
                for(int i=0;i<2;i++){solid(g,2,2,7,3,17,14,14,17,3,7);line(g,13,18,18,13);stroke(g,2.4f);
                    line(g,16,16,21,21);stroke(g,1.9f);g.translate(24,0);g.scale(-1,1);}
            }
            case 10 -> {ring(g,9,7,4);g.drawArc(2,13,14,14,0,180);g.drawArc(12,4,8,8,-75,140);
                        g.drawArc(11,14,11,12,0,70);}
            case 11 -> {line(g,12,2,21,5,20,14,17,19,12,22,7,19,4,14,3,5,12,2);
                        line(g,8,11,11,14,16,9);}
            case 12 -> {line(g,2,9,7,3,17,3,22,9,12,21,2,9,22,9);stroke(g,1.35f);line(g,12,3,8,9,12,21,16,9,12,3);}
            case 13 -> solid(g,14,1,3,14,10,14,8,23,21,9,14,9,16,1);
            case 14 -> {ring(g,12,12,10);g.draw(new Ellipse2D.Double(7.5,2,9,20));line(g,2,12,22,12);}
            case 15 -> {line(g,4,12,20,12);line(g,12,4,12,20);}
            case 16 -> { // paw
                dot(g,4,10,2.4);dot(g,9,5.6,2.65);dot(g,15,5.6,2.65);dot(g,20,10,2.4);
                var b = new Path2D.Double(); b.moveTo(12,10);
                b.curveTo(15,10,21,17,19,20); b.curveTo(17,23,14,20,12,20);
                b.curveTo(10,20,7,23,5,20); b.curveTo(3,17,9,10,12,10);g.fill(b);
            }
            case 17 -> { // chestplate with pauldrons
                line(g,8,2,3,4,1.8,10,6,11,6,20,12,22,18,20,18,11,22.2,10,21,4,16,2,15,6,12,8,9,6,8,2);
                stroke(g,1.65f);line(g,6,11,6,8);line(g,18,11,18,8);
                line(g,7,15,12,17,17,15);solid(g,12,9.5,14.4,12,12,14.5,9.6,12);
            }
            case 18 -> { // potion flask
                line(g,8,2,16,2,16,5,8,5,8,2);
                var b = new Path2D.Double(); b.moveTo(9,5);b.lineTo(9,9);
                b.curveTo(0,14,5,22,12,22);b.curveTo(19,22,24,14,15,9);b.lineTo(15,5);g.draw(b);
                b.reset();b.moveTo(6,15);b.curveTo(9,12,13,17,18,14);b.curveTo(19,23,5,23,6,15);g.fill(b);
                dot(g,11,11.8,1.05);dot(g,20,6,1.2);
            }
            case 19 -> { // coin pouch
                line(g,9,7,6,2,10,3.3,12,1.6,14,3.3,18,2,15,7,9,7);
                var b = new Path2D.Double();b.moveTo(9,7);b.curveTo(2,13,0,22,10,21.5);
                b.lineTo(14,21.5);b.curveTo(24,22,22,13,15,7);g.draw(b);
                stroke(g,1.5f);line(g,7,7,17,7,20,9);ring(g,12,14.8,3.1);dot(g,12,14.8,.85);
            }
            case 20 -> {
                stroke(g,3.2f);ring(g,12,12,6.9);
                for(int i=0;i<8;i++){line(g,12,2,12,4);g.rotate(STEP,12,12);}
                dot(g,12,12,1.9);
            }
            case 21 -> { stroke(g,3f);line(g,4,5,11,12,4,19);line(g,13,5,20,12,13,19); }
            case 22 -> { stroke(g,2.5f);line(g,9,3,2,10,9,17);line(g,2,10,15,10);g.drawArc(9,10,12,12,0,90);line(g,21,16,21,20); }
        }
    }

    static Graphics2D graphics(BufferedImage img) {
        var g=img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,RenderingHints.VALUE_STROKE_PURE);
        return g;
    }

    public static void main(String[] args) throws Exception {
        Files.createDirectories(gui);
        masks();
        var icons = new BufferedImage(512,192,BufferedImage.TYPE_INT_ARGB);
        for (int i=0; i<=22; i++) {
            var g=graphics(icons);
            g.setColor(Color.WHITE);
            g.translate(i%8*64+2,i/8*64+2);
            g.scale(2.5,2.5);
            shape(g,i);
            g.dispose();
        }
        export(icons,"icons");
        var logo = new BufferedImage(128,128,BufferedImage.TYPE_INT_ARGB);
        var g=graphics(logo);
        g.setColor(new Color(0x0B1524));g.fillRoundRect(0,0,128,128,28,28);
        for(int i=0;i<8;i++){
            g.setColor(new Color(i==1?0x62F2D1:0x527693));
            g.fill(new Arc2D.Float(10,10,108,108,70-i*45,40,Arc2D.PIE));
        }
        g.setColor(new Color(0x0B1524));dot(g,64,64,30);
        g.setColor(new Color(0x62F2D1));g.translate(43,43);g.scale(1.75,1.75);shape(g,2);g.dispose();
        ImageIO.write(logo,"png",root.resolve("icon.png").toFile());
    }
}
