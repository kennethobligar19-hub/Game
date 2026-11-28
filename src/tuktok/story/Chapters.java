package tuktok.story;

import tuktok.model.GameState;
import tuktok.world.Context;

import java.util.ArrayList;
import java.util.List;

/** The seven chapters. Each is a Chapter subclass; polymorphism lets the game treat them uniformly. */
final class Chapters {
    private Chapters() {}

    private static String join(List<String> parts) { return String.join("; ", parts); }

    // ------------------------------------------------------------------------------------------
    /** The present-day prologue, which doubles as the tutorial. */
    static final class Ch0 extends Chapter {
        public int number() { return 0; }
        public String title() { return "Homecoming"; }
        public String objective(GameState s) {
            if (!s.has("got_letter")) return "Look around the old house. Move: WASD / arrows. Run: hold Shift. Examine things: E.";
            if (!s.has("opened_journal")) return "Mama left a note. Press Tab to open your journal and read it.";
            if (!s.has("memory_started")) return "Go to your old room.";
            return "...";
        }
        public String hint(GameState s) {
            if (!s.has("got_letter")) return "Mama's note should be on the little table in this room. Stand next to it and press E.";
            if (!s.has("opened_journal")) return "Press Tab to open your journal and read the note. The hallway door unlocks once you have.";
            return "Walk down the hallway to your old room. The picture frame on the desk is the only thing not covered by a sheet.";
        }
        public String targetRoom(GameState s) { return s.has("opened_journal") ? "p_bedroom" : null; }
        public void onEnter(Context ctx) {
            GameState s = ctx.state();
            if (!s.has("c0_intro")) {
                s.set("c0_intro");
                ctx.say("The house is smaller than I remember. The rain follows me in, and the door swings shut behind me.",
                        "Fifteen years. Mama asked me to come and take some of Papa's things. I did not tell her I was afraid to.",
                        "(Walk with WASD or the arrow keys. Hold Shift to run. Press E to examine things.)");
            }
        }
        public void evaluate(Context ctx) {
            GameState s = ctx.state();
            if (s.hasItem("letter") && !s.has("c0_letter")) {
                s.set("c0_letter");
                s.addClue("Mama's note: 'Anak, I went to the market. Take what you need from your room and Papa's things. Please do not stay after dark. The lights flicker now. I never fixed them. - Mama'");
                ctx.say("Mama's handwriting, shakier than I remember.", "(Press Tab to open your Journal. Items, clues and memories all live there.)");
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    static final class Ch1 extends Chapter {
        public int number() { return 1; }
        public String title() { return "The Forgotten Room"; }
        public String objective(GameState s) {
            if (s.has("photo_done")) return "The photograph is whole again. Leave the room.";
            int n = s.countItems("photo1", "photo2", "photo3");
            return n < 3 ? "A photograph was torn apart. Search the room for its missing pieces (" + n + "/3)." : "Rebuild the photograph on the desk.";
        }
        public String hint(GameState s) {
            if (s.has("photo_done")) return "The photograph is whole. Walk out through the bedroom door.";
            if (s.countItems("photo1", "photo2", "photo3") < 3) return "Children hide things under, behind and inside. Try the bed, the shelf and the dresser. Stand next to furniture and press E.";
            return "Take the pieces to the desk. Papa stands on the left, Mama in the middle, and the house is on the right.";
        }
        public String targetRoom(GameState s) { return s.has("photo_done") ? "living" : null; }
        public void onEnter(Context ctx) {
            GameState s = ctx.state();
            if (s.chapter() == 1 && !s.has("ch1_intro")) {
                s.set("ch1_intro");
                ctx.say("The house is warm. The lamplight is the wrong colour, like a photograph left too long in the sun.",
                        "I look down. My hands are small. This is the room I grew up in, and it is not empty.",
                        "The photograph on the desk is torn. Whatever tore it is still in these walls. I have to put the pieces back.");
            }
        }
        public void evaluate(Context ctx) {
            GameState s = ctx.state();
            if (s.has("photo_done") && !s.has("ch1_end")) {
                s.set("ch1_end");
                s.addClue("On the back of the photograph, in Papa's handwriting: 'Our first Sunday as a family. " + s.dateText() + ".'");
                ctx.gainFragment(1, () -> ctx.sayThen(() -> { s.setChapter(2); ctx.toast("Chapter 2: Whispers in the Walls"); },
                    "The photograph is whole. We look so happy. On the back, in Papa's handwriting: 'Our first Sunday as a family. " + s.dateText() + ".'",
                    "Mother|(far away, as if through water) Anak... please leave his things alone...",
                    "The door is open now. Something in this house does not want me to stop."));
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    static final class Ch2 extends Chapter {
        public int number() { return 2; }
        public String title() { return "Whispers in the Walls"; }
        public String objective(GameState s) {
            if (s.has("tv_event")) return "Something fell from behind the television. Take it.";
            List<String> todo = new ArrayList<>();
            if (!s.has("tape_done")) todo.add("find the cut cassette pieces (" + s.countItems("tape1", "tape2", "tape3") + "/3)");
            if (!s.has("clock_done")) todo.add("find the clock hands (" + s.countItems("handh", "handm") + "/2) and the time to set");
            return "The living room is whispering. To do: " + join(todo) + ".";
        }
        public String hint(GameState s) {
            if (s.has("tv_event")) return "Something fell near the television. Pick it up.";
            if (!s.has("tape_done")) return "Mama hid cassette pieces where we sit, cook and eat, but not every spot holds one. Her pinned note on the wall says how the tape should be ordered.";
            return "Find the two clock hands (one lies on the floor somewhere, one is hidden like the tape pieces). The note on the fridge tells you what time to set.";
        }
        public String targetRoom(GameState s) { return "living"; }
        public void evaluate(Context ctx) {
            GameState s = ctx.state();
            if (s.has("tape_done") && s.has("clock_done") && !s.has("tv_event")) {
                s.set("tv_event");
                ctx.audio().glitch(); ctx.shake(3, 0.8);
                ctx.say("The television flickers on by itself. Static. And for a moment, a tall shape stands in the snow.",
                        "Something clatters behind the TV stand: a small brass key with a paper tag that reads 'Office'.");
            }
            if (s.has("tv_event") && s.hasItem("key") && s.chapter() == 2) {
                s.setChapter(3);
                ctx.toast("Chapter 3: Closed Doors");
                ctx.say("Papa's office. It has been locked for fifteen years.");
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    static final class Ch3 extends Chapter {
        public int number() { return 3; }
        public String title() { return "Closed Doors"; }
        public String objective(GameState s) {
            if (s.has("office_distort")) {
                int n = s.has("fix_lamp") ? 1 : 0; n += s.has("fix_pic") ? 1 : 0; n += s.has("fix_chair") ? 1 : 0;
                return "The room is tearing at the seams. Put the lamp, the picture and the chair right (" + n + "/3).";
            }
            List<String> todo = new ArrayList<>();
            if (!s.has("books_done")) todo.add("Papa's journals on the shelf");
            if (!s.has("doc_done")) todo.add("the torn logbook pages (" + s.countItems("doc1", "doc2", "doc3") + "/3)");
            if (!s.has("pc_done")) todo.add("the computer");
            return "Search Papa's office. Still to do: " + join(todo) + ".";
        }
        public String hint(GameState s) {
            if (s.has("office_distort")) return "Put the lamp, the picture and the chair right by pressing E on each of them.";
            if (!s.has("books_done")) return "Search the desk drawer first: Papa left a note that explains how to order his journals.";
            if (!s.has("doc_done")) return "Logbook pages hide in the cabinet (it needs the small silver key) and a couple of other places. The wall calendar says in what order the events happened.";
            return s.pcByTime() ? "The computer wants the time of the knock. Check your Clues." : "The computer wants the date written on the back of the photograph. Check your Clues.";
        }
        public String targetRoom(GameState s) { return "office"; }
        public void evaluate(Context ctx) {
            GameState s = ctx.state();
            if (s.hasItem("note") && !s.has("c3_noteclue")) { s.set("c3_noteclue"); s.addClue("Papa's note: '" + new PuzzleKit.Plan(s).journalClue() + "'"); }
            if (s.has("books_done") && s.has("doc_done") && s.has("pc_done") && !s.has("c3_frag")) {
                s.set("c3_frag");
                ctx.gainFragment(4, () -> {
                    s.set("office_distort");
                    ctx.audio().glitch(); ctx.shake(3, 0.8);
                    ctx.say("The lights stutter. The lamp, the picture and the chair are bending out of shape.", "If I set them right, maybe the room will hold.");
                });
            }
            if (s.has("fix_lamp") && s.has("fix_pic") && s.has("fix_chair") && !s.has("c3_end")) {
                s.set("c3_end");
                s.addClue(new PuzzleKit.Plan(s).hallSaying());
                ctx.sayThen(() -> { s.setChapter(4); ctx.goTo("loop_hall", 2, 2); ctx.toast("Chapter 4: The Knock"); },
                    "???|You do not need to know what happened that night.",
                    "???|Stop, please. Leave it buried.",
                    "The walls ripple. The office is gone. In its place: a hallway with no end, and a knocking that follows me.");
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    static final class Ch4 extends Chapter {
        public int number() { return 4; }
        public String title() { return "The Knock"; }
        public String objective(GameState s) {
            if (!s.has("loop_solved")) return "The hallway will not end. Examine what is wrong, in the order Papa taught you (see Journal: Tab).";
            if (!s.has("hide_done")) return "My childhood hiding place. Gather what I left behind (" + s.countItems("toy", "jacket", "brokenphoto") + "/3), then open the closet.";
            return "Open the closet.";
        }
        public String hint(GameState s) {
            if (!s.has("loop_solved")) return "Five things in the hall are wrong, but Papa's saying (in your Clues) names only three, in order. A wrong move resets everything.";
            return "Collect the toy, the jacket and the cracked photograph, then open the closet.";
        }
        public void evaluate(Context ctx) {
            GameState s = ctx.state();
            if (s.has("hide_done") && !s.has("c4_end")) {
                s.set("c4_end");
                ctx.gainFragment(5, () -> ctx.sayThen(() -> {
                        s.setChapter(5); ctx.toast("Chapter 5: The Last Fragment");
                        ctx.checkpoint("chase", 6, 10, 1, 12); ctx.startChase();
                    },
                    "The closet door swings open on its own.",
                    "Trauma|You never should have remembered.",
                    "Something is crawling out of the dark. RUN."));
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    static final class Ch5 extends Chapter {
        public int number() { return 5; }
        public String title() { return "The Last Fragment"; }
        public String objective(GameState s) {
            if (s.has("chase_door_open")) return "Run through the collapsing hallway to Papa's office!";
            if (s.hasItem("chasekey")) return "Unlock the door at the end of the north corridor (hold E).";
            return "RUN. The direct way east is blocked by fallen furniture. Find another way and a key (hold E to work it loose).";
        }
        public String hint(GameState s) {
            if (s.has("chase_door_open")) return "Sprint down the crumbling hallway without stopping. Your breath bar is at the bottom of the screen.";
            if (s.hasItem("chasekey")) return "The locked door is at the east end of the north corridor.";
            return "Go through the big room and take the north exit. There is a key in the pantry off the north corridor. Sprint, but watch your breath. Holding E to work the key loose or force the lock leaves you standing still while Trauma speeds up, so time it: use a closet (E) to let it pass first.";
        }
        public void onEnter(Context ctx) {
            GameState s = ctx.state();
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
                    "The drawer holds the last piece. Behind me, the knocking stops.",
                    "Trauma|Enough. Please. Stop.",
                    "Six memories. Now they have to be put in the order they happened.");
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    static final class Ch6 extends Chapter {
        public int number() { return 6; }
        public String title() { return "Reconstruction"; }
        public String objective(GameState s) { return s.has("reconstructed") ? "Face Trauma." : "Put the six memories in the order they happened."; }
        public String hint(GameState s) { return "Order the memories by when they happened. Each card has a time hint, from 'Years before' up to 'The night, after the knock'."; }
        public void onEnter(Context ctx) {
            if (!ctx.state().has("reconstructed")) ctx.startReconstruction();
            else if (!ctx.state().has("boss_done")) ctx.startBoss();
        }
        public void evaluate(Context ctx) {
            GameState s = ctx.state();
            if (s.has("reconstructed") && !s.has("c6_end")) {
                s.set("c6_end");
                ctx.sayThen(ctx::startBoss,
                    "The memories click into place: a door, three knocks, a father with open hands.",
                    "The truth was never hidden from me. I was hiding from it.",
                    "Trauma|No. NO. You do not get to remember!");
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    static final class Ch7 extends Chapter {
        public int number() { return 7; }
        public String title() { return "The Choice"; }
        public String objective(GameState s) { return "Everything is on Papa's desk. Decide what to do with the truth."; }
        public String hint(GameState s) { return "Walk to the desk on the back wall and press E."; }
        public void onEnter(Context ctx) {
            if (!ctx.state().has("ch7_intro")) {
                ctx.state().set("ch7_intro");
                ctx.say("I am back in the present. The office is quiet, and the rain has finally stopped.", "The dust is still here. The weight is gone. The truth is waiting on the desk.");
            }
        }
        public void evaluate(Context ctx) {}
    }
}
