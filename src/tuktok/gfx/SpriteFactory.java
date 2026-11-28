package tuktok.gfx;

import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.Random;

/** Every tile, prop, item and monster sprite in the game, drawn in code. */
final class SpriteFactory {
    private SpriteFactory() {}

    static void buildAll(Map<String, BufferedImage> m, Map<String, SpriteSet> sets) {
        sets.put("player", CharacterFactory.buildSet(CharacterFactory.PLAYER));
        sets.put("mother", CharacterFactory.buildSet(CharacterFactory.MOTHER));
        sets.put("father", CharacterFactory.buildSet(CharacterFactory.FATHER));
        sets.put("child", CharacterFactory.buildSet(CharacterFactory.PLAYER, true));
        tiles(m); furniture(m); office(m); misc(m); items(m);
        m.put("photo_full", photoFull());
        home(m);
        decay(m);
        presentExtras(m);
    }

    // ------------------------------------------------------------------ a Filipino family home: altar, radio, phone, storeroom
    private static void home(Map<String, BufferedImage> m) {
        // the rebuilt family photograph, framed and hung on the wall
        Pix pf = new Pix(16, 16).r(1, 2, 14, 12, 0xc8a24a).r(2, 3, 12, 10, 0x8a6a2a);
        pf.g.drawImage(m.get("photo_full"), 3, 4, 10, 7, null);
        pf.p(8, 0, 0x403030).line(8, 0, 3, 2, 0x403030).line(8, 0, 12, 2, 0x403030);
        m.put("pic_family", pf.done());
        // a home altar: the Santo Nino in a red robe and gold crown, two candles, and a wooden rosary
        m.put("altar", altar(true));
        m.put("altar_unlit", altar(false));
        // a wooden radio; its dial glows when it is on
        m.put("radio", radio(false));
        m.put("radio_on", radio(true));
        // an answering machine; the message light blinks
        m.put("phone", phone(false));
        m.put("phone_lit", phone(true));
        // a yellowed newspaper clipping pinned to the wall
        Pix cl = new Pix(14, 16).r(1, 1, 12, 14, 0xd8cca0).box(1, 1, 12, 14, 0xa89870).r(2, 2, 10, 3, 0x3a3428);
        for (int y = 7; y < 14; y += 2) cl.r(2, y, y == 9 ? 6 : 10, 1, 0x7a7060);
        cl.r(8, 9, 4, 3, 0x9a9080).p(6, 0, 0xc83030);
        m.put("clipping", cl.done());
        // storeroom: rice sacks and wooden crates
        Pix sk = new Pix(24, 16);
        for (int i = 0; i < 3; i++) {
            int x = i * 8;
            sk.r(x, 4, 8, 12, 0xd8ccb0).r(x, 4, 8, 1, 0xb8ac90).r(x + 1, 3, 6, 2, 0xc8bc9c).r(x + 2, 8, 4, 3, 0x6a8a4a).r(x, 15, 8, 1, 0x8a7e66);
        }
        m.put("sacks", sk.done());
        Pix cr = new Pix(16, 16).r(0, 2, 16, 14, 0x8a6a42).box(0, 2, 16, 14, 0x5a4428).line(0, 2, 15, 15, 0x6a5232).line(15, 2, 0, 15, 0x6a5232).r(0, 8, 16, 1, 0x5a4428);
        m.put("crates", cr.done());
        Pix mb = new Pix(16, 12).r(0, 2, 16, 10, 0x5a6470).r(0, 2, 16, 2, 0x7a8490).r(6, 6, 4, 3, 0xc8b060).p(7, 7, 0x2a2a30);
        m.put("metal_box", mb.done());
        m.put("i_payslip", new Pix(12, 12).r(2, 1, 8, 10, 0xeef0e8).r(2, 1, 8, 2, 0x4a8a5a).r(3, 4, 6, 1, 0x605a50).r(3, 6, 6, 1, 0x605a50).r(3, 8, 4, 1, 0x605a50).p(8, 9, 0xc83030).done());
    }
    private static BufferedImage altar(boolean lit) {
        Pix p = new Pix(16, 24);
        p.r(1, 14, 14, 10, 0x6b4630).r(0, 13, 16, 2, 0x8a5d3f).r(3, 17, 10, 5, 0x5a3a27);    // small table
        p.r(6, 4, 4, 10, 0xb02a2a).r(5, 9, 6, 5, 0xc83a3a).r(7, 2, 2, 3, 0xd9a77a).r(6, 1, 4, 1, 0xe8c050).p(7, 0, 0xe8c050).p(8, 0, 0xe8c050);
        p.line(5, 6, 4, 12, 0x8a5a2a).p(4, 12, 0x6a3a1a).line(4, 12, 6, 13, 0x8a5a2a);          // the rosary, hanging from its hand
        p.r(1, 9, 2, 4, 0xf0ece0).r(13, 9, 2, 4, 0xf0ece0);                                     // candles
        if (lit) { p.p(1, 8, 0xffd060).p(2, 7, 0xfff0a0).p(13, 8, 0xffd060).p(14, 7, 0xfff0a0).a(0, 4, 4, 6, 0xffd080, 60).a(12, 4, 4, 6, 0xffd080, 60); }
        return p.done();
    }
    private static BufferedImage radio(boolean on) {
        Pix p = new Pix(16, 12).r(0, 2, 16, 10, 0x7a4a2a).r(0, 2, 16, 1, 0x9a6a42).r(2, 4, 7, 6, 0x3a2418);
        for (int y = 5; y < 10; y += 2) p.r(2, y, 7, 1, 0x5a3a24);
        p.r(10, 4, 4, 3, on ? 0xffd070 : 0xb8a070).p(11, 8, 0xd8c070).p(13, 8, 0xd8c070).line(12, 2, 15, 0, 0x404040);
        if (on) p.a(9, 3, 6, 5, 0xffd070, 70);
        return p.done();
    }
    private static BufferedImage phone(boolean lit) {
        Pix p = new Pix(16, 12).r(0, 3, 16, 9, 0x3a3a42).r(0, 3, 16, 1, 0x55555f).r(2, 1, 9, 3, 0x2a2a30).r(1, 2, 2, 2, 0x2a2a30).r(9, 2, 2, 2, 0x2a2a30);
        p.r(3, 6, 6, 4, 0x24242a).r(11, 6, 3, 1, 0x6a6a74).r(11, 8, 3, 1, 0x6a6a74).p(14, 4, lit ? 0xff3030 : 0x5a2020);
        if (lit) p.a(12, 3, 4, 3, 0xff3030, 80);
        return p.done();
    }
    /** Present-day versions that need a light the ageing would dull (the blinking phone, a warm sunlit shaft). */
    private static void presentExtras(Map<String, BufferedImage> m) {
        BufferedImage lit = m.get("old_phone");
        Pix p = new Pix(16, 12); p.g.drawImage(lit, 0, 0, null);
        p.p(14, 4, 0xff3030).a(12, 3, 4, 3, 0xff3030, 90);
        m.put("old_phone_lit", p.done());
        Pix sh = new Pix(30, 60);
        sh.g.setPaint(new GradientPaint(0, 0, new Color(255, 220, 150, 95), 0, 60, new Color(255, 210, 140, 0)));
        sh.g.fillPolygon(new int[]{6, 24, 30, 0}, new int[]{0, 0, 60, 60}, 4);
        m.put("light_shaft_sun", sh.done());
    }

    // ------------------------------------------------------------------ tiles
    private static BufferedImage wood(int base, int dark, int light, long seed) { return wood(base, dark, light, seed, 14); }
    private static BufferedImage wood(int base, int dark, int light, long seed, int grain) {
        Pix p = new Pix(16, 16).r(0, 0, 16, 16, base);
        p.r(0, 0, 16, 1, dark).r(0, 8, 16, 1, dark).r(5, 1, 1, 7, dark).r(12, 9, 1, 7, dark);
        Random r = new Random(seed);
        for (int i = 0; i < grain; i++) p.p(r.nextInt(16), r.nextInt(16), light);
        return p.done();
    }
    private static void tiles(Map<String, BufferedImage> m) {
        m.put("floor_wood", wood(0x6b4a3a, 0x4e3428, 0x7a5644, 1));
        m.put("floor_hall", wood(0x4f3a32, 0x38281f, 0x5c443a, 2));
        Pix c = new Pix(16, 16).r(0, 0, 16, 16, 0x5a2f3f).box(0, 0, 16, 16, 0x6d3a4c);
        Random r = new Random(3);
        for (int i = 0; i < 18; i++) c.p(r.nextInt(16), r.nextInt(16), 0x4a2533);
        m.put("floor_carpet", c.done());
        Pix k = new Pix(16, 16);
        k.r(0, 0, 8, 8, 0x8d8a86).r(8, 0, 8, 8, 0x6f6c6a).r(0, 8, 8, 8, 0x6f6c6a).r(8, 8, 8, 8, 0x8d8a86);
        m.put("floor_kitchen", k.done());
        Pix d = new Pix(16, 16).r(0, 0, 16, 16, 0x1c1424).r(0, 0, 16, 1, 0x2a1d36).r(0, 0, 1, 16, 0x2a1d36);
        m.put("floor_dark", d.done());
        BufferedImage cr = wood(0x5e4034, 0x3c2820, 0x6c4c40, 4);
        Pix cp = new Pix(16, 16); cp.g.drawImage(cr, 0, 0, null);
        cp.line(2, 3, 7, 8, 0x1a100c).line(7, 8, 6, 13, 0x1a100c).line(7, 8, 13, 10, 0x1a100c).a(0, 0, 16, 16, 0xff5aa8, 28);
        m.put("floor_crumble", cp.done());
        Pix w = new Pix(16, 16).r(0, 0, 16, 16, 0x3b3a52).r(0, 0, 16, 2, 0x55547a);
        for (int x = 0; x < 16; x += 8) w.r(x, 2, 1, 10, 0x33324a);
        w.r(0, 12, 16, 4, 0x262238).r(0, 12, 16, 1, 0x4a4768);
        for (int i = 0; i < 8; i++) w.p(2 + i * 2, 5 + (i % 3) * 2, 0x45446a);
        m.put("wall_face", w.done());
        m.put("wall_top", new Pix(16, 16).r(0, 0, 16, 16, 0x161222).r(0, 0, 16, 1, 0x24203a).done());
        Pix h = new Pix(16, 16).r(0, 0, 16, 16, 0x04020a).box(0, 0, 16, 16, 0x1a0a22);
        for (int i = 0; i < 6; i++) h.p(1 + i * 3, i % 2 == 0 ? 1 : 14, 0xff5aa8);
        m.put("hole", h.done());
    }

    // ------------------------------------------------------------------ furniture
    private static void furniture(Map<String, BufferedImage> m) {
        m.put("bed", new Pix(32, 32).r(0, 4, 32, 28, 0x3a2418).r(1, 6, 30, 24, 0xcfc8bd).r(1, 16, 30, 14, 0x3f5f8f).r(1, 16, 30, 2, 0x57799f)
                .r(3, 8, 11, 7, 0xf2eee6).r(18, 8, 11, 7, 0xf2eee6).r(0, 0, 32, 6, 0x2c1a10).r(0, 28, 32, 4, 0x2c1a10).done());
        m.put("dresser", new Pix(16, 16).r(0, 2, 16, 14, 0x6b4630).r(0, 0, 16, 3, 0x8a5d3f).r(2, 5, 12, 4, 0x5a3a27).r(2, 10, 12, 4, 0x5a3a27)
                .p(7, 7, 0xd8c070).p(8, 7, 0xd8c070).p(7, 12, 0xd8c070).p(8, 12, 0xd8c070).done());
        m.put("bookshelf", shelf(false));
        m.put("bookshelf_open", shelf(true));
        m.put("desk", new Pix(32, 16).r(0, 0, 32, 6, 0x8a5d3f).r(0, 6, 32, 10, 0x6b4630).r(2, 7, 12, 7, 0x5a3a27).r(18, 7, 12, 7, 0x5a3a27).p(8, 10, 0xd8c070).p(24, 10, 0xd8c070).done());
        m.put("frame_torn", frame(false));
        m.put("frame_done", frame(true));
        Pix win = new Pix(16, 16).r(1, 1, 14, 14, 0x2a2a3e).r(3, 3, 10, 10, 0x182848).r(7, 3, 2, 10, 0x2a2a3e).r(3, 7, 10, 2, 0x2a2a3e);
        for (int i = 0; i < 5; i++) win.line(4 + i * 2, 4, 3 + i * 2, 7, 0x6a8ab0);
        m.put("window", win.done());
        m.put("sofa", new Pix(32, 20).r(0, 0, 32, 9, 0x5b3b52).r(2, 9, 28, 10, 0x7a4d6c).r(0, 6, 4, 14, 0x4a2f43).r(28, 6, 4, 14, 0x4a2f43).r(14, 10, 1, 8, 0x5b3b52).done());
        for (int k = 0; k < 4; k++) m.put("tv" + k, tv(k));
        m.put("clock_broken", clock(false));
        m.put("clock_done", clock(true));
        m.put("table_low", new Pix(16, 16).r(0, 3, 16, 5, 0x8a5d3f).r(1, 8, 2, 7, 0x5a3a27).r(13, 8, 2, 7, 0x5a3a27).done());
        m.put("recorder", recorder(false));
        m.put("recorder_done", recorder(true));
        m.put("counter", new Pix(32, 16).r(0, 0, 32, 5, 0xb8b4ac).r(0, 5, 32, 11, 0x6a5a4a).r(15, 6, 1, 10, 0x4a3c30).p(7, 9, 0xd8c070).p(24, 9, 0xd8c070).done());
        m.put("fridge", new Pix(16, 28).r(1, 0, 14, 28, 0xdcdcdc).r(1, 11, 14, 1, 0x9a9a9a).r(11, 4, 1, 5, 0x888888).r(11, 14, 1, 6, 0x888888).r(4, 14, 5, 6, 0xf0e8a0).done());
        m.put("dining", new Pix(32, 20).r(0, 0, 32, 12, 0x8a5d3f).r(0, 12, 32, 2, 0x6b4630).r(2, 14, 2, 6, 0x5a3a27).r(28, 14, 2, 6, 0x5a3a27).r(5, 3, 6, 4, 0xe8e4dc).r(21, 3, 6, 4, 0xe8e4dc).done());
        m.put("chair", new Pix(12, 14).r(1, 0, 10, 6, 0x6b4630).r(1, 6, 10, 4, 0x8a5d3f).r(1, 10, 2, 4, 0x4a3022).r(9, 10, 2, 4, 0x4a3022).done());
        m.put("closet", new Pix(32, 32).r(0, 0, 32, 32, 0x4a3022).r(2, 2, 13, 28, 0x5e402e).r(17, 2, 13, 28, 0x5e402e)
                .r(5, 5, 7, 1, 0x2a1810).r(5, 9, 7, 1, 0x2a1810).r(5, 13, 7, 1, 0x2a1810).r(20, 5, 7, 1, 0x2a1810).r(20, 9, 7, 1, 0x2a1810).r(20, 13, 7, 1, 0x2a1810)
                .p(13, 17, 0xd8c070).p(18, 17, 0xd8c070).done());
        m.put("fallen1", new Pix(32, 16).r(0, 2, 32, 12, 0x4a3022).r(0, 2, 32, 2, 0x6b4630).r(4, 5, 24, 7, 0x3a261a).line(3, 3, 9, 13, 0x1a100c).line(20, 3, 26, 13, 0x1a100c).done());
        m.put("fallen2", new Pix(32, 16).r(0, 4, 32, 10, 0x5a4a3a).r(2, 6, 6, 6, 0x8a2a2a).r(10, 6, 5, 6, 0x2a5a8a).r(18, 6, 7, 6, 0x4a8a4a).r(0, 3, 32, 1, 0x7a6a5a).done());
    }
    private static BufferedImage shelf(boolean open) {
        Pix p = new Pix(32, 32).r(0, 0, 32, 32, 0x4a3322);
        int[] cols = {0x8a2a2a, 0x2a5a8a, 0x4a8a4a, 0xc8a24a, 0x6a3a8a, 0x8a5a2a, 0x2a8a8a};
        Random r = new Random(11);
        for (int row = 0; row < 3; row++) {
            int y = 2 + row * 10;
            p.r(2, y, 28, 8, 0x2a1810);
            int x = 3;
            while (x < 28) { int w = 2 + r.nextInt(2); int h = 5 + r.nextInt(3); p.r(x, y + 8 - h, w, h, cols[r.nextInt(cols.length)]); x += w + (r.nextInt(5) == 0 ? 1 : 0); }
        }
        if (open) p.r(8, 12, 16, 8, 0x0e0806).r(10, 15, 5, 3, 0xc0c0c8);
        return p.done();
    }
    private static BufferedImage frame(boolean done) {
        Pix p = new Pix(16, 16).r(2, 2, 12, 12, 0xc8a24a).r(4, 4, 8, 8, 0x2a2030);
        if (done) p.r(4, 4, 8, 8, 0x7a6a9a).r(5, 6, 2, 4, 0x2a2a3a).r(7, 7, 2, 3, 0x6a2a3a).r(9, 8, 2, 2, 0xe8c090).r(4, 10, 8, 2, 0x4a6a3a);
        else p.r(4, 4, 3, 8, 0x7a6a9a).p(9, 6, 0xe8e4dc).p(10, 9, 0xe8e4dc).p(8, 10, 0xe8e4dc);
        return p.done();
    }
    private static BufferedImage tv(int k) {
        Pix p = new Pix(32, 24).r(2, 14, 28, 10, 0x3a2a22).r(2, 14, 28, 1, 0x5a4232).r(14, 17, 4, 1, 0xd8c070);
        p.r(5, 0, 22, 15, 0x17171d).box(5, 0, 22, 15, 0x2a2a34);
        if (k == 0) p.r(7, 2, 18, 11, 0x1a2230).r(8, 3, 5, 1, 0x2e3a4c);
        else {
            Random r = new Random(k * 31);
            for (int y = 2; y < 13; y++) for (int x = 7; x < 25; x++) { int v = 32 + r.nextInt(190); p.p(x, y, (v << 16) | (v << 8) | v); }
            if (k == 3) { p.r(14, 5, 4, 8, 0x050508).r(14, 3, 4, 3, 0x050508).p(15, 4, 0xff5aa8).p(17, 4, 0xff5aa8); }
        }
        return p.done();
    }
    private static BufferedImage clock(boolean done) {
        Pix p = new Pix(16, 32).r(2, 0, 12, 32, 0x5a3a27).r(3, 1, 10, 10, 0x2a1a10).r(4, 2, 8, 8, 0xe6dec6).r(3, 13, 10, 15, 0x2a1810).r(7, 15, 2, 10, 0xc8a24a).r(6, 24, 4, 3, 0xc8a24a).r(1, 28, 14, 4, 0x4a2e1e);
        p.p(8, 6, 0x201810);
        if (done) p.line(8, 6, 7, 3, 0x201810).line(8, 6, 5, 8, 0x201810);
        return p.done();
    }
    private static BufferedImage recorder(boolean done) {
        Pix p = new Pix(16, 16).r(1, 4, 14, 10, 0x4a4a52).r(1, 4, 14, 2, 0x6a6a74).r(3, 7, 4, 4, 0xcfcfcf).r(9, 7, 4, 4, 0xcfcfcf).r(4, 8, 2, 2, 0x303038).r(10, 8, 2, 2, 0x303038).p(13, 5, 0xc83030);
        if (done) p.line(5, 7, 11, 7, 0x6a3a2a).p(13, 5, 0x40ff60);
        return p.done();
    }

    // ------------------------------------------------------------------ office / hallway / misc
    private static void office(Map<String, BufferedImage> m) {
        m.put("cabinet", new Pix(16, 24).r(1, 0, 14, 24, 0x7a7e86).r(2, 2, 12, 6, 0x6a6e76).r(2, 9, 12, 6, 0x6a6e76).r(2, 16, 12, 6, 0x6a6e76).r(6, 4, 4, 1, 0xd0d0d0).r(6, 11, 4, 1, 0xd0d0d0).r(6, 18, 4, 1, 0xd0d0d0).done());
        m.put("wastebin", new Pix(12, 12).r(1, 2, 10, 10, 0x5a5a62).r(0, 1, 12, 2, 0x7a7a84).p(4, 0, 0xe8e4dc).p(7, 1, 0xe8e4dc).done());
        m.put("desk_pc_off", pc(false));
        m.put("desk_pc_on", pc(true));
        Pix b = new Pix(16, 16).r(0, 0, 16, 16, 0x8a6a4a).box(0, 0, 16, 16, 0x4a3322).r(2, 2, 5, 6, 0xe8e4dc).r(8, 3, 5, 5, 0xe8e4dc).r(4, 9, 6, 5, 0xe8e4dc).p(4, 2, 0xc83030).p(10, 3, 0xc83030);
        m.put("board_torn", b.done());
        m.put("board_done", new Pix(16, 16).r(0, 0, 16, 16, 0x8a6a4a).box(0, 0, 16, 16, 0x4a3322).r(2, 2, 12, 12, 0xe8e4dc).r(3, 4, 10, 1, 0x403830).r(3, 6, 10, 1, 0x403830).r(3, 8, 10, 1, 0x403830).r(3, 10, 7, 1, 0xc83030).done());
        m.put("lamp_off", new Pix(8, 24).r(1, 0, 6, 6, 0x6a6a5a).r(3, 6, 2, 14, 0x3a3a3a).r(1, 20, 6, 3, 0x3a3a3a).done());
        m.put("lamp_on", new Pix(8, 24).a(0, 0, 8, 8, 0xffe8a0, 90).r(1, 0, 6, 6, 0xf8e8a0).r(3, 6, 2, 14, 0x3a3a3a).r(1, 20, 6, 3, 0x3a3a3a).done());
        m.put("pic_straight", picture(0));
        m.put("pic_tilt", picture(0.35));
        m.put("door", door(0));
        m.put("door_locked", door(1));
        m.put("door_scratched", door(2));
        m.put("fallen_chair", new Pix(14, 12).r(0, 3, 14, 5, 0x6b4630).r(2, 8, 2, 4, 0x4a3022).r(10, 8, 2, 4, 0x4a3022).done());
    }
    private static BufferedImage pc(boolean on) {
        Pix p = new Pix(32, 24).r(0, 12, 32, 12, 0x6b4630).r(0, 12, 32, 3, 0x8a5d3f).r(9, 0, 14, 11, 0x2a2a32).r(11, 2, 10, 7, on ? 0x103820 : 0x15151b).r(13, 11, 6, 2, 0x4a4a52).r(8, 15, 16, 3, 0x30303a);
        if (on) for (int i = 0; i < 4; i++) p.r(12, 3 + i * 2, 8 - (i % 2) * 3, 1, 0x50ff90);
        return p.done();
    }
    private static BufferedImage picture(double tilt) {
        Pix p = new Pix(16, 16);
        p.g.rotate(tilt, 8, 8);
        p.r(2, 2, 12, 12, 0x7a5a3a).r(4, 4, 8, 8, 0x7a7aa0).r(5, 6, 2, 5, 0x2a2a3a).r(8, 7, 2, 4, 0x6a2a3a);
        return p.done();
    }
    private static BufferedImage door(int kind) {
        Pix p = new Pix(16, 16).r(1, 0, 14, 16, 0x5a3a27).r(1, 0, 14, 1, 0x7a5a3a).r(3, 2, 4, 5, 0x4a2e1e).r(9, 2, 4, 5, 0x4a2e1e).r(3, 9, 4, 6, 0x4a2e1e).r(9, 9, 4, 6, 0x4a2e1e).p(12, 8, 0xd8c070);
        if (kind == 1) p.r(6, 7, 4, 4, 0x8a2a2a).p(7, 6, 0x8a2a2a).p(8, 6, 0x8a2a2a);
        if (kind == 2) { p.line(3, 3, 6, 13, 0x1a0e08).line(6, 3, 9, 14, 0x1a0e08).line(9, 2, 12, 12, 0x1a0e08).line(4, 3, 7, 13, 0xe0d0c0); }
        return p.done();
    }
    private static void misc(Map<String, BufferedImage> m) {
        Pix s = new Pix(16, 16).r(2, 10, 12, 4, 0x3a2a4a).r(3, 8, 10, 3, 0x6a4a8a).a(0, 0, 16, 16, 0xff5aa8, 40);
        s.g.setColor(new Color(0xff5aa8)); s.g.drawOval(1, 1, 13, 13);
        m.put("memslot", s.done());
        Pix pc = new Pix(10, 10); pc.g.setColor(new Color(0xff5aa8, true)); pc.a(0, 0, 10, 10, 0xff5aa8, 60);
        pc.r(3, 1, 4, 8, 0xffd0e8).r(1, 3, 8, 4, 0xffd0e8).r(4, 2, 2, 6, 0xffffff);
        m.put("mempiece", pc.done());
    }

    // ------------------------------------------------------------------ items (12x12 icons)
    private static void items(Map<String, BufferedImage> m) {
        for (int i = 1; i <= 3; i++) m.put("i_photo" + i, new Pix(12, 12).r(2, 2, 8, 8, 0xe8e4dc).r(3, 3, 6, 6, i == 1 ? 0x7a6a9a : (i == 2 ? 0x6a2a3a : 0xe8c090)).p(10, 2, 0xe8e4dc).done());
        for (int i = 1; i <= 3; i++) m.put("i_tape" + i, new Pix(12, 12).r(1, 3, 10, 7, 0x4a4a52).r(3, 5, 2, 2, 0xcfcfcf).r(7, 5, 2, 2, 0xcfcfcf).r(1, 3, 10, 1, 0x6a6a74).p(2 + i * 3, 8, 0xe8c050).done());
        m.put("i_handh", new Pix(12, 12).r(2, 5, 8, 2, 0xc8a24a).r(8, 4, 2, 4, 0xc8a24a).done());
        m.put("i_handm", new Pix(12, 12).r(1, 5, 10, 1, 0xc8a24a).p(10, 4, 0xc8a24a).p(10, 6, 0xc8a24a).done());
        m.put("i_key", new Pix(12, 12).r(1, 2, 4, 4, 0xe8c050).r(2, 3, 2, 2, 0x2a2a30).r(4, 4, 7, 1, 0xe8c050).r(8, 5, 1, 2, 0xe8c050).r(10, 5, 1, 2, 0xe8c050).done());
        m.put("i_chasekey", new Pix(12, 12).r(1, 2, 4, 4, 0xb06a3a).r(2, 3, 2, 2, 0x2a2a30).r(4, 4, 7, 1, 0xb06a3a).r(8, 5, 1, 2, 0xb06a3a).r(10, 5, 1, 2, 0xb06a3a).done());
        m.put("i_cabkey", new Pix(12, 12).r(1, 2, 4, 4, 0xc8ccd4).r(2, 3, 2, 2, 0x2a2a30).r(4, 4, 7, 1, 0xc8ccd4).r(8, 5, 1, 2, 0xc8ccd4).done());
        m.put("i_note", new Pix(12, 12).r(2, 1, 8, 10, 0xf0e090).r(3, 3, 6, 1, 0x605030).r(3, 5, 6, 1, 0x605030).r(3, 7, 4, 1, 0x605030).done());
        for (int i = 1; i <= 3; i++) m.put("i_doc" + i, new Pix(12, 12).r(2, 1, 8, 10, 0xe8e4dc).r(3, 3, 6, 1, 0x403830).r(3, 5, 6, 1, 0x403830).r(3, 7, 6, 1, 0xc83030).p(2 + i, 10, 0xe8e4dc).done());
        m.put("i_letter", new Pix(12, 12).r(1, 3, 10, 7, 0xe8dcc0).line(1, 3, 6, 7, 0xb8a888).line(11, 3, 6, 7, 0xb8a888).r(1, 9, 10, 1, 0xb8a888).p(8, 7, 0xa03030).done());
        m.put("i_toy", new Pix(12, 12).r(3, 2, 2, 2, 0x8a5a2a).r(7, 2, 2, 2, 0x8a5a2a).r(3, 3, 6, 5, 0xb07a3a).r(4, 8, 2, 3, 0xb07a3a).r(7, 8, 2, 3, 0xb07a3a).p(4, 5, 0x201810).p(7, 5, 0x201810).done());
        m.put("i_jacket", new Pix(12, 12).r(2, 2, 8, 9, 0x3a4a6a).r(0, 3, 2, 6, 0x3a4a6a).r(10, 3, 2, 6, 0x3a4a6a).r(5, 2, 2, 9, 0x2a3652).done());
        m.put("i_brokenphoto", new Pix(12, 12).r(1, 1, 10, 10, 0xc8a24a).r(2, 2, 8, 8, 0x7a6a9a).line(2, 2, 9, 9, 0xffffff).line(6, 2, 4, 9, 0xffffff).done());
    }

    // ------------------------------------------------------------------ the present-day, decayed house
    /** Desaturate, darken and dust a sprite so the same furniture reads as fifteen years abandoned. */
    private static BufferedImage age(BufferedImage in, long seed) {
        BufferedImage o = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Random r = new Random(seed);
        for (int y = 0; y < in.getHeight(); y++)
            for (int x = 0; x < in.getWidth(); x++) {
                int argb = in.getRGB(x, y);
                if ((argb >>> 24) == 0) continue;
                int R = (argb >> 16) & 255, G = (argb >> 8) & 255, B = argb & 255;
                double lum = 0.3 * R + 0.59 * G + 0.11 * B;
                R = (int) ((R * 0.55 + lum * 0.45 * 0.95) * 0.82); G = (int) ((G * 0.55 + lum * 0.45) * 0.82); B = (int) ((B * 0.55 + lum * 0.45 * 1.1) * 0.84);
                if (r.nextInt(100) < 2) { R = (int) (R * 0.55 + 0xb8 * 0.45); G = (int) (G * 0.55 + 0xb8 * 0.45); B = (int) (B * 0.55 + 0xc0 * 0.45); }
                o.setRGB(x, y, (argb & 0xFF000000) | (Math.min(255, R) << 16) | (Math.min(255, G) << 8) | Math.min(255, B));
            }
        return o;
    }
    private static BufferedImage cover(int w, int h) {
        Pix p = new Pix(w, h);
        int top = Math.max(3, h / 4);
        p.r(1, top, w - 2, h - top, 0xaaa6b4).r(2, top - 2, w - 4, 3, 0xc4c0cc).r(1, h - 2, w - 2, 2, 0x7e7a8a);
        p.r(w / 3, top - 3, Math.max(3, w / 3), 3, 0xc4c0cc);
        for (int x = 4; x < w - 3; x += 6) p.r(x, top + 2, 1, h - top - 5, 0x908c9c);
        Random r = new Random(w * 31 + h);
        for (int i = 0; i < w; i++) p.p(1 + r.nextInt(w - 2), top + r.nextInt(h - top - 1), 0xd8d4e0);
        return p.done();
    }
    private static BufferedImage flipH(BufferedImage in) {
        BufferedImage o = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < in.getHeight(); y++) for (int x = 0; x < in.getWidth(); x++) o.setRGB(in.getWidth() - 1 - x, y, in.getRGB(x, y));
        return o;
    }
    private static void decay(Map<String, BufferedImage> m) {
        String[] keys = {"bed", "dresser", "bookshelf", "bookshelf_open", "desk", "sofa", "table_low", "counter", "fridge", "dining", "chair", "clock_done", "cabinet",
                         "desk_pc_off", "desk_pc_on", "door", "lamp_off", "lamp_on", "pic_straight", "pic_tilt", "frame_torn", "board_done", "wastebin", "closet",
                         "frame_done", "phone", "altar_unlit", "altar", "clipping", "pic_family"};
        long seed = 1;
        for (String k : keys) m.put("old_" + k, age(m.get(k), seed++));
        // cracked, moonlit window
        Pix w = new Pix(16, 16).r(1, 1, 14, 14, 0x24243a).r(3, 3, 10, 10, 0x2e4468).r(7, 3, 2, 10, 0x24243a).r(3, 7, 10, 2, 0x24243a);
        w.r(4, 4, 3, 3, 0x6a86b4).line(10, 4, 12, 7, 0xd0d8e8).line(12, 7, 9, 11, 0xd0d8e8).line(11, 5, 13, 5, 0xd0d8e8);
        m.put("old_window", w.done());
        // light shaft falling from a window
        Pix sh = new Pix(30, 60);
        sh.g.setPaint(new GradientPaint(0, 0, new Color(170, 190, 235, 70), 0, 60, new Color(170, 190, 235, 0)));
        sh.g.fillPolygon(new int[]{6, 24, 30, 0}, new int[]{0, 0, 60, 60}, 4);
        m.put("light_shaft", sh.done());
        // sheets over the furniture
        m.put("covered_bed", cover(32, 32)); m.put("covered_sofa", cover(32, 20)); m.put("covered_shelf", cover(32, 32));
        m.put("covered_table", cover(16, 16)); m.put("covered_chair", cover(12, 14)); m.put("covered_dresser", cover(16, 16));
        // cobwebs for the corners
        Pix cw = new Pix(16, 16);
        cw.g.setColor(new Color(225, 225, 235, 120));
        cw.g.drawLine(0, 0, 15, 2); cw.g.drawLine(0, 0, 11, 11); cw.g.drawLine(0, 0, 2, 15);
        cw.g.drawLine(5, 1, 4, 5); cw.g.drawLine(4, 5, 1, 6); cw.g.drawLine(9, 2, 7, 7); cw.g.drawLine(7, 7, 2, 10); cw.g.drawLine(13, 2, 10, 9); cw.g.drawLine(10, 9, 3, 13);
        BufferedImage web = cw.done();
        m.put("cobweb_l", web); m.put("cobweb_r", flipH(web));
        // a puddle from the leaking roof
        Pix pd = new Pix(24, 14);
        pd.g.setColor(new Color(70, 90, 130, 120)); pd.g.fillOval(1, 2, 22, 10);
        pd.g.setColor(new Color(150, 170, 210, 120)); pd.g.drawOval(5, 4, 10, 5); pd.g.fillRect(7, 5, 3, 1);
        m.put("puddle", pd.done());
        // decayed floors and walls
        m.put("floor_old", agedFloor(wood(0x6b4a3a, 0x4e3428, 0x7a5644, 1, 3), 21));
        m.put("floor_hall_old", agedFloor(wood(0x4f3a32, 0x38281f, 0x5c443a, 2, 3), 22));
        m.put("floor_carpet_old", agedFloor(m.get("floor_carpet"), 23));
        Pix wl = new Pix(16, 16); wl.g.drawImage(age(m.get("wall_face"), 24), 0, 0, null);
        Random r = new Random(25);
        for (int i = 0; i < 3; i++) { int x = r.nextInt(14); wl.a(x, 2, 1 + r.nextInt(2), 8 + r.nextInt(4), 0x1a2030, 90); }
        wl.a(2 + r.nextInt(8), 3 + r.nextInt(4), 4, 4, 0x6a6a5a, 90).a(9, 2, 4, 2, 0x20241c, 110);
        m.put("wall_old", wl.done());
    }
    private static BufferedImage agedFloor(BufferedImage base, long seed) {
        BufferedImage a = age(base, seed);
        Pix p = new Pix(16, 16); p.g.drawImage(a, 0, 0, null);
        Random r = new Random(seed);
        p.a(r.nextInt(8), r.nextInt(8), 6 + r.nextInt(5), 4 + r.nextInt(4), 0x101018, 70);
        p.a(r.nextInt(10), r.nextInt(10), 3, 3, 0x2a3a4a, 60);
        for (int i = 0; i < 3; i++) p.p(r.nextInt(16), r.nextInt(16), 0x7a7a86);
        return p.done();
    }

    // ------------------------------------------------------------------ the family photograph (48x32)
    private static BufferedImage photoFull() {
        Pix p = new Pix(48, 32);
        p.r(0, 0, 48, 32, 0x7ab0d8).r(0, 22, 48, 10, 0x4a8a4a).r(30, 6, 14, 16, 0xb08a6a).r(28, 4, 18, 4, 0x8a3a3a).r(34, 14, 5, 8, 0x5a3a27);
        p.r(1, 2, 4, 3, 0xf8f0c0); // sun
        // father
        p.r(9, 6, 6, 5, 0xc99872).r(9, 5, 6, 2, 0x1a1414).r(7, 11, 10, 10, 0xdad6cc).r(8, 21, 3, 6, 0x3a3a44).r(13, 21, 3, 6, 0x3a3a44);
        // mother
        p.r(21, 7, 6, 5, 0xd2a07a).r(20, 6, 8, 3, 0x1c1618).r(20, 9, 1, 8, 0x1c1618).r(27, 9, 1, 8, 0x1c1618).r(19, 12, 10, 10, 0x8a3a4a).r(21, 22, 6, 5, 0x3a2a3a);
        // child between them, lower
        p.r(17, 15, 4, 4, 0xd9a77a).r(17, 14, 4, 2, 0x2b1d1a).r(16, 19, 6, 6, 0x3f7f8a).r(17, 25, 2, 3, 0x2a3050).r(19, 25, 2, 3, 0x2a3050);
        p.box(0, 0, 48, 32, 0xf0ece4);
        return p.done();
    }

    // ------------------------------------------------------------------ Trauma: a tall, drifting shadow
    /** 8 frames that loop seamlessly: everything moves as a smooth function of the loop phase. */
    static BufferedImage[] trauma() {
        final int N = 8;
        BufferedImage[] f = new BufferedImage[N];
        for (int k = 0; k < N; k++) {
            double ph = k * 2 * Math.PI / N;
            BufferedImage im = new BufferedImage(32, 44, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = im.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            // aura
            g.setPaint(new RadialGradientPaint(16, 22, 19, new float[]{0f, 1f}, new Color[]{new Color(255, 90, 168, 70), new Color(255, 90, 168, 0)}));
            g.fillRect(0, 0, 32, 44);
            // drooping arms (behind the cloak)
            g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(0x0a0612));
            for (int side = 0; side < 2; side++) {
                double dir = side == 0 ? -1 : 1, sw = Math.sin(ph + side * 1.7) * 2;
                Path2D.Double arm = new Path2D.Double();
                arm.moveTo(16 + dir * 7, 15);
                arm.quadTo(16 + dir * 12, 24, 16 + dir * (11 + sw * 0.4), 34 + sw);
                g.draw(arm);
                g.setStroke(new BasicStroke(1f));
                g.setColor(new Color(0x3a2046));
                for (int fgr = -1; fgr <= 1; fgr++) g.drawLine((int) (16 + dir * (11 + sw * 0.4)), (int) (34 + sw), (int) (16 + dir * (11 + sw * 0.4) + fgr * 1.5), (int) (38 + sw));
                g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(new Color(0x0a0612));
            }
            // cloak with a tattered, wavy hem
            double sway = Math.sin(ph) * 1.0;
            Path2D.Double body = new Path2D.Double();
            body.moveTo(16 + sway * 0.5, 2);
            body.curveTo(24 + sway * 0.3, 2, 25, 11, 23, 16);
            body.curveTo(26, 24, 27 + sway * 0.4, 31, 25, 38);
            for (int i = 0; i <= 6; i++) {
                double x = 25 - i * 3.0, y = 40 + (i % 2 == 0 ? 3 : -1) + Math.sin(ph + i * 0.9) * 1.8;
                body.lineTo(x, y);
            }
            body.curveTo(5 + sway * 0.4, 31, 6, 24, 9, 16);
            body.curveTo(7, 11, 8 + sway * 0.3, 2, 16 + sway * 0.5, 2);
            g.setPaint(new GradientPaint(0, 2, new Color(0x241438), 0, 44, new Color(0x040208)));
            g.fill(body);
            g.setStroke(new BasicStroke(1f));
            g.setColor(new Color(0x4a2a5a, true));
            g.draw(body);
            // hood opening and glowing eyes
            g.setColor(new Color(0x020104));
            g.fillOval(10, 6, 12, 12);
            double pulse = 0.65 + 0.35 * Math.sin(ph * 2);
            g.setColor(new Color(255, 90, 168, (int) (90 * pulse)));
            g.fillOval(11, 9, 5, 5); g.fillOval(17, 9, 5, 5);
            g.setColor(new Color((int) (255), (int) (90 + 80 * pulse), (int) (168 + 60 * pulse)));
            g.fillRect(13, 11, 2, 2); g.fillRect(18, 11, 2, 2);
            // rising wisps
            for (int i = 0; i < 6; i++) {
                double x = 6 + i * 4.2 + Math.sin(ph + i) * 1.8, y = 44 - ((k * 44.0 / N + i * 8) % 44);
                int a = (int) (140 * Math.max(0, Math.min(1, (y - 2) / 20.0)));
                g.setColor(new Color(255, 90, 168, Math.max(0, Math.min(255, a))));
                g.fillRect((int) x, (int) y, 1, 2);
            }
            g.dispose();
            f[k] = im;
        }
        return f;
    }
}
