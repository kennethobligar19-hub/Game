package tuktok.story;

import tuktok.core.Text;
import tuktok.model.GameState;
import tuktok.world.Context;

import java.util.ArrayList;
import java.util.List;

/** The seven chapters. Each is a Chapter subclass; polymorphism lets the game treat them uniformly. All text is in en.properties. */
final class Chapters {
    private Chapters() {}

    private static String join(List<String> parts) { return String.join("; ", parts); }

    /** Mama's page in Papa's jacket: the clue for the memory reconstruction (also added to older saves that lack it). */
    private static void addTimeline(GameState s) { s.set("c4_timeline"); s.addClue(Clues.ref("clue.timeline")); }

    // ------------------------------------------------------------------------------------------
    /** The present-day prologue, which doubles as the tutorial. */
    static final class Ch0 extends Chapter {
        public int number() { return 0; }
        public String title() { return Text.get("ch0.title"); }
        public String objective(GameState s) {
            if (!s.has("got_letter")) return Text.get("ch0.obj.letter");
            if (!s.has("opened_journal")) return Text.get("ch0.obj.journal");
            if (!s.has("memory_started")) return Text.get("ch0.obj.room");
            return Text.get("ch0.obj.done");
        }
        public String[] hints(GameState s) {
            if (!s.has("got_letter")) return Text.lines("hint.ch0.letter");
            if (!s.has("opened_journal")) return Text.lines("hint.ch0.journal");
            return Text.lines("hint.ch0.room");
        }
        public String targetRoom(GameState s) { return s.has("opened_journal") ? "p_bedroom" : null; }
        public void onEnter(Context ctx) {
            GameState s = ctx.state();
            if (!s.has("c0_intro")) {
                s.set("c0_intro");
                ctx.say(Text.lines("ch0.intro"));
            }
        }
        public void evaluate(Context ctx) {
            GameState s = ctx.state();
            if (s.hasItem("letter") && !s.has("c0_letter")) {
                s.set("c0_letter");
                s.addClue(Clues.ref("clue.mama_note"));
                ctx.say(Text.lines("ch0.letter"));
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    static final class Ch1 extends Chapter {
        public int number() { return 1; }
        public String title() { return Text.get("ch1.title"); }
        public String objective(GameState s) {
            if (s.has("photo_done")) return Text.get("ch1.obj.done");
            int n = s.countItems("photo1", "photo2", "photo3");
            return n < 3 ? Text.get("ch1.obj.search", n) : Text.get("ch1.obj.rebuild");
        }
        public String[] hints(GameState s) {
            if (s.has("photo_done")) return Text.lines("hint.ch1.done");
            if (s.countItems("photo1", "photo2", "photo3") < 3) return Text.lines("hint.ch1.search");
            return Text.lines("hint.ch1.rebuild");
        }
        public String targetRoom(GameState s) { return s.has("photo_done") ? "living" : null; }
        public void onEnter(Context ctx) {
            GameState s = ctx.state();
            if (s.chapter() == 1 && !s.has("ch1_intro")) {
                s.set("ch1_intro");
                ctx.say(Text.lines("ch1.intro"));
            }
        }
        public void evaluate(Context ctx) {
            GameState s = ctx.state();
            if (s.has("photo_done") && !s.has("ch1_end")) {
                s.set("ch1_end");
                s.addClue(Clues.ref("clue.photo_back"));
                ctx.gainFragment(1, () -> ctx.sayThen(() -> { s.setChapter(2); ctx.toast(Text.get("ch1.toast")); },
                    Text.lines("ch1.end", s.dateText())));
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    static final class Ch2 extends Chapter {
        public int number() { return 2; }
        public String title() { return Text.get("ch2.title"); }
        public String objective(GameState s) {
            if (s.has("tv_event")) return Text.get("ch2.obj.tv");
            List<String> todo = new ArrayList<>();
            if (!s.has("tape_done")) todo.add(Text.get("ch2.obj.tape", s.countItems("tape1", "tape2", "tape3")));
            if (!s.has("clock_done")) todo.add(Text.get("ch2.obj.clock", s.countItems("handh", "handm")));
            return Text.get("ch2.obj.todo", join(todo));
        }
        public String[] hints(GameState s) {
            if (s.has("tv_event")) return Text.lines("hint.ch2.tv");
            if (!s.has("tape_done")) return Text.lines("hint.ch2.tape");
            return Text.lines("hint.ch2.clock", s.knockText());
        }
        public String targetRoom(GameState s) { return "living"; }
        public void evaluate(Context ctx) {
            GameState s = ctx.state();
            if (s.has("tape_done") && s.has("clock_done") && !s.has("tv_event")) {
                s.set("tv_event");
                ctx.audio().glitch(); ctx.shake(3, 0.8);
                ctx.say(Text.lines("ch2.tv"));
            }
            if (s.has("tv_event") && s.hasItem("key") && s.chapter() == 2) {
                s.setChapter(3);
                ctx.toast(Text.get("ch2.toast"));
                ctx.say(Text.get("ch2.office"));
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    static final class Ch3 extends Chapter {
        public int number() { return 3; }
        public String title() { return Text.get("ch3.title"); }
        public String objective(GameState s) {
            if (s.has("office_distort")) {
                int n = s.has("fix_lamp") ? 1 : 0; n += s.has("fix_pic") ? 1 : 0; n += s.has("fix_chair") ? 1 : 0;
                return Text.get("ch3.obj.distort", n);
            }
            List<String> todo = new ArrayList<>();
            if (!s.has("books_done")) todo.add(Text.get("ch3.obj.books"));
            if (!s.has("doc_done")) todo.add(Text.get("ch3.obj.docs", s.countItems("doc1", "doc2", "doc3")));
            if (!s.has("pc_done")) todo.add(Text.get("ch3.obj.pc"));
            return Text.get("ch3.obj.todo", join(todo));
        }
        public String[] hints(GameState s) {
            if (s.has("office_distort")) return Text.lines("hint.ch3.distort");
            if (!s.has("books_done")) return Text.lines("hint.ch3.books");
            if (!s.has("doc_done")) return Text.lines("hint.ch3.docs");
            return new String[]{Text.get("hint.ch3.pc.1"), Text.get(s.pcByTime() ? "hint.ch3.pc.2_time" : "hint.ch3.pc.2_date"), Text.get("hint.ch3.pc.3", s.pcCode())};
        }
        public String targetRoom(GameState s) { return "office"; }
        public void evaluate(Context ctx) {
            GameState s = ctx.state();
            if (s.hasItem("note") && !s.has("c3_noteclue")) { s.set("c3_noteclue"); s.addClue(Clues.ref("clue.papa_note")); }
            if (s.has("books_done") && s.has("doc_done") && s.has("pc_done") && !s.has("c3_frag")) {
                s.set("c3_frag");
                ctx.gainFragment(4, () -> {
                    s.set("office_distort");
                    ctx.audio().glitch(); ctx.shake(3, 0.8);
                    ctx.say(Text.lines("ch3.distort"));
                });
            }
            if (s.has("fix_lamp") && s.has("fix_pic") && s.has("fix_chair") && !s.has("c3_end")) {
                s.set("c3_end");
                s.addClue(Clues.ref("clue.hall"));
                ctx.sayThen(() -> { s.setChapter(4); ctx.goTo("loop_hall", 2, 2); ctx.toast(Text.get("ch3.toast")); },
                    Text.lines("ch3.end"));
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    static final class Ch4 extends Chapter {
        public int number() { return 4; }
        public String title() { return Text.get("ch4.title"); }
        public String targetRoom(GameState s) { return s.has("loop_solved") && !s.has("hide_done") ? "hiding" : null; }
        public String objective(GameState s) {
            if (!s.has("loop_solved")) return Text.get("ch4.obj.loop");
            if (!s.has("hide_done")) return Text.get("ch4.obj.gather", s.countItems("toy", "jacket", "brokenphoto"));
            return Text.get("ch4.obj.closet");
        }
        public String[] hints(GameState s) {
            if (!s.has("loop_solved")) {
                PuzzleKit.Plan p = new PuzzleKit.Plan(s);
                String[] o = p.hallOrder();
                return Text.lines("hint.ch4.loop", p.adjective(o[0]), p.adjective(o[1]), p.adjective(o[2]));
            }
            if (s.countItems("toy", "jacket", "brokenphoto") < 3) return Text.lines("hint.ch4.gather");
            return Text.lines("hint.ch4.closet");
        }
        public void evaluate(Context ctx) {
            GameState s = ctx.state();
            if (s.hasItem("jacket") && !s.has("c4_timeline")) { addTimeline(s); ctx.say(Text.get("ch4.timeline")); }
            if (s.has("hide_done") && !s.has("c4_end")) {
                s.set("c4_end");
                ctx.gainFragment(5, () -> ctx.sayThen(() -> {
                        s.setChapter(5); ctx.toast(Text.get("ch4.toast"));
                        ctx.checkpoint("chase", 6, 10, 1, 12); ctx.startChase();
                    },
                    Text.lines("ch4.end")));
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    static final class Ch5 extends Chapter {
        public int number() { return 5; }
        public String title() { return Text.get("ch5.title"); }
        public String objective(GameState s) {
            if (s.has("chase_door_open")) return Text.get("ch5.obj.collapse");
            if (s.hasItem("chasekey")) return Text.get("ch5.obj.door");
            return Text.get("ch5.obj.run");
        }
        public String[] hints(GameState s) {
            if (s.has("chase_door_open")) return Text.lines("hint.ch5.collapse");
            if (s.hasItem("chasekey")) return Text.lines("hint.ch5.door");
            return Text.lines("hint.ch5.run");
        }
        public void onEnter(Context ctx) {
            GameState s = ctx.state();
            if (!s.has("c4_timeline")) addTimeline(s);
            if (!s.has("c5_end")) { s.clear("collapse_started"); ctx.checkpoint("chase", 6, 10, 1, 12); ctx.startChase(); }
        }
        public void onRespawn(Context ctx) { ctx.room().resetCollapse(30, 10, 31, 15); ctx.state().clear("collapse_started"); }
        public void evaluate(Context ctx) {
            GameState s = ctx.state();
            if (s.hasItem("chasekey") && !s.has("c5_cp2")) { s.set("c5_cp2"); ctx.checkpoint("chase", 22, 5, 16, 3); }
            if (s.has("chase_door_open") && !s.has("c5_cp3")) { s.set("c5_cp3"); ctx.checkpoint("chase", 30, 8, 24, 3); }
            if (s.has("c5_frag") && !s.has("c5_end")) {
                s.set("c5_end");
                ctx.endChase();
                ctx.sayThen(() -> { s.setChapter(6); ctx.startReconstruction(); },
                    Text.lines("ch5.end"));
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    static final class Ch6 extends Chapter {
        public int number() { return 6; }
        public String title() { return Text.get("ch6.title"); }
        public String objective(GameState s) { return s.has("reconstructed") ? Text.get("ch6.obj.boss") : Text.get("ch6.obj.order"); }
        public String[] hints(GameState s) {
            if (s.has("reconstructed")) return Text.lines("hint.ch6.boss");
            // the last rung names the answer: the memory titles from first to last
            StringBuilder order = new StringBuilder();
            java.util.List<tuktok.model.MemoryFragment> sorted = tuktok.ds.MergeSort.sort(java.util.Arrays.asList(tuktok.model.Fragments.ALL));
            for (tuktok.model.MemoryFragment f : sorted) { if (order.length() > 0) order.append(", "); order.append(f.title()); }
            return Text.lines("hint.ch6.order", order.toString());
        }
        public void onEnter(Context ctx) {
            if (!ctx.state().has("c4_timeline")) addTimeline(ctx.state());
            if (!ctx.state().has("reconstructed")) ctx.startReconstruction();
            else if (!ctx.state().has("boss_done")) ctx.startBoss();
        }
        public void evaluate(Context ctx) {
            GameState s = ctx.state();
            if (s.has("reconstructed") && !s.has("c6_end")) {
                s.set("c6_end");
                ctx.sayThen(ctx::startBoss, Text.lines("ch6.end"));
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    static final class Ch7 extends Chapter {
        public int number() { return 7; }
        public String title() { return Text.get("ch7.title"); }
        public String targetRoom(GameState s) { return "office_final"; }
        public String objective(GameState s) { return Text.get("ch7.obj"); }
        public String[] hints(GameState s) { return Text.lines("hint.ch7.desk"); }
        public void onEnter(Context ctx) {
            if (!ctx.state().has("ch7_intro")) {
                ctx.state().set("ch7_intro");
                ctx.say(Text.lines("ch7.intro"));
            }
        }
        public void evaluate(Context ctx) {}
    }
}
