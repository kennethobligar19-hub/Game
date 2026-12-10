package game.story;

import game.entity.Actor;
import game.items.Fragments;
import game.rooms.FathersOffice;
import game.rooms.Kitchen;
import game.rooms.LivingRoom;
import game.rooms.MCBedroom;
import game.rooms.TangledRoom;
import game.story.art.ChairArt;
import game.story.art.Figures;
import game.story.art.PhoneArt;
import game.story.chase.ChaseScene;
import game.story.cutscene.Cutscene;
import game.story.cutscene.MirrorMemory;
import game.story.cutscene.Pictures;
import game.story.cutscene.Shot;
import game.story.moments.FindDocument;
import game.story.moments.GlassScene;
import game.story.moments.LookAround;
import game.world.Direction;

/**
 * Every cutscene of the story, in order, as the team's script writes it. The words are in res/script/script.txt; this class says
 * what is seen and heard around them: who stands where, which sound plays, which picture comes up.
 * ABSTRACTION: a scene is only a list of Shots; how a shot is played is Cutscene's business.
 */
public final class StoryScenes {
    private StoryScenes() { }

    /** The left armchair, where the MC passes out in the Present and wakes in the Past. */
    private static final int CHAIR_X = 110, CHAIR_Y = 114;
    /** The floor at the right side of that chair, between it and the coffee table: where the MC gets into it, and stands after getting up. */
    public static final int WAKE_X = 125, WAKE_Y = 116;

    /** Where the MC comes in (just inside the front door). */
    private static final int DOOR_X = 155, DOOR_Y = 174;
    /** Where the MC stops after coming in, and the player takes over to look around. */
    public static final int STOP_X = 112, STOP_Y = 146;

    /** The MC comes home through the front door. Then the player looks around (LookAround), until the headache. */
    public static Scene intro() {
        Actor home = Figures.mc(DOOR_X, DOOR_Y);
        home.face(Direction.NORTH);
        return new Cutscene().part(Part.INTRO).startingDark(Pictures.NONE).then(new LookAround())
            .add(new Shot(1.4).hidePlayer().cast(home).dark(0).sound("door_open"))
            .add(new Shot(0.3).walk(home, STOP_X, STOP_Y))
            .add(new Shot(0.8).face(home, Direction.SOUTH).line("OPEN_1"))
            .add(new Shot(0.1).cast().showPlayer());
    }

    /** The knock the MC hears three times while out cold: one plain knock (cut from front_knock), louder each time. */
    private static final String KNOCK = "knock";
    /** Tatay's lullaby, hummed: in the blackout, and in the memory the radio brings back. */
    private static final String HUMMED = "lullaby_hum";
    /** In the child's bedroom: the pillow of the bed (x 32 - 64), and the foot of the bed, which the sleeping child is sorted by. */
    private static final int PILLOW_X = 43, PILLOW_TOP = 42, BED_FOOT = 70;

    /**
     * The headache, from where the MC stands (x, y): a few stumbling steps to the armchair, and the world goes black.
     *   black, blurred and ringing; the 1st knock; a flicker, and the MC is in the Past living room, turning left and right;
     *   the 2nd knock, louder; a blurred memory comes: Tatay humming the lullaby by the child's bed; it fades, and in the
     *     chair the eyes give up and the breath goes shallow;
     *   the 3rd knock, the loudest; the child hiding in the bedroom, a shadow across the doorway, silence, a creak, the shot.
     * Then the MC wakes in the same chair, in the Past, gets up, and the game begins. The things stay in the room until it is black.
     */
    public static Scene headache(LookAround things, int x, int y) {
        Actor hurting = Figures.hurting(x, y);
        Actor sitting = new Actor(Figures.MC, CHAIR_X, CHAIR_Y), slumped = new Actor(Figures.MC, CHAIR_X, CHAIR_Y);
        sitting.sit(ChairArt.awake());
        slumped.sit(ChairArt.asleep());
        Actor asleep = Figures.child(PILLOW_X, BED_FOOT), tatay = Figures.tatay(66, 52);
        Actor hiding = Figures.child(40, 82);
        asleep.sit(Figures.asleep(Figures.CHILD, 11, BED_FOOT + 11 - PILLOW_TOP));
        tatay.face(Direction.WEST);
        hiding.sit(Figures.crouch(Figures.CHILD));
        return new Cutscene().part(Part.INTRO).takingOver(things, things.dimness(), hurting).withControlsAfter()
            .add(new Shot(1.8).sound("headache").line("OPEN_2"))
            .add(new Shot(0.3).walk(hurting, WAKE_X, WAKE_Y).stumble())
            .add(new Shot(0.7).face(hurting, Direction.SOUTH))               // stands beside the chair
            .add(new Shot(1.4).cast(sitting).sound("collapse_thud"))        // drops into the chair
            .add(new Shot(1.0).cast(slumped))                               // and passes out
            .add(new Shot(1.8).dark(1).sound("blackout_swell"))
            // black: the eyes will not focus, the breath is uneven, a faint ringing
            .add(new Shot(3.0).picture(Pictures.BLUR).loop("ear_ringing", "breath_uneven"))
            // the 1st knock: a single, ordinary knock
            .add(new Shot(1.0).sound(KNOCK, 0.5))
            // the picture flickers, and the MC is in the Past living room, holding their head, looking from side to side
            .add(new Shot(1.0).picture(Pictures.NONE).toPast().in(LivingRoom.ID, false).cast(hurting).tremble(null)
                    .flicker(1.0).dark(0.35).blur(0.75).dream(1))
            .add(new Shot(0.8).face(hurting, Direction.WEST))
            .add(new Shot(0.8).face(hurting, Direction.EAST))
            .add(new Shot(0.6).face(hurting, Direction.WEST).line("INTRO_1"))
            .add(new Shot(0.7).face(hurting, Direction.EAST))
            .add(new Shot(0.6).face(hurting, Direction.WEST))
            .add(new Shot(0.8).face(hurting, Direction.SOUTH))
            .add(new Shot(1.0).dark(1))
            // the 2nd knock, a little louder
            .add(new Shot(1.0).sound(KNOCK, 0.75))
            .add(new Shot(2.2).flicker(0.6).dark(0.4).blur(0.6))
            // memory 2, blurred: a distorted Tatay by the child's bed, humming the lullaby; the child is the MC
            .add(new Shot(1.4).in(MCBedroom.ID, true).cast(asleep, tatay).hum(tatay).warp(tatay).sound(HUMMED)
                    .loop("ear_ringing").flash(0.2).dark(0.2).blur(0.5))
            .add(new Shot(2.6))
            .add(new Shot(0.5).line("INTRO_2"))
            .add(new Shot(2.6).blur(0.9))
            // the picture goes; back in the chair the eyes blur and darken, the breath goes shallow
            .add(new Shot(1.2).dark(1))
            .add(new Shot(1.0).in(LivingRoom.ID, false).cast(slumped).tremble(slumped).hum(null).warp(null).dark(0.5).blur(0.8)
                    .loop("ear_ringing", "breath_uneven"))
            .add(new Shot(1.4).dark(0.75).blur(1).sound("winded", 0.7))
            .add(new Shot(1.6).dark(0.92).sound("winded", 0.45))
            .add(new Shot(1.0).dark(1).loop())
            // the 3rd knock, the loudest yet
            .add(new Shot(1.2).sound(KNOCK, 1).flash(0.5).shake(2))
            // memory 3: the child hiding in their room, a shadow across the doorway
            .add(new Shot(1.4).in(MCBedroom.ID, true).cast(hiding).tremble(hiding).dark(0.35).blur(0.3).dream(2))
            .add(new Shot(2.6).doorShadow(true))
            .add(new Shot(1.8))                                                         // silence
            .add(new Shot(2.0).sound("door_open"))                                     // a slow creak: a door opening
            .add(new Shot(0.25).sound("gunshot").flash(1).shake(3))
            .add(new Shot(2.2).picture(Pictures.BLACK).cast().tremble(null).doorShadow(false).dark(1))
            // in the black: the MC will wake in the Past, in the same chair
            .add(new Shot(1.6).in(LivingRoom.ID, false).shutDoor().cast(slumped).dream(0).blur(0.7))
            .add(new Shot(2.8).picture(Pictures.NONE).dark(0).blur(0).sound("ear_ringing").sound("breath_uneven"))
            .add(new Shot(0.6).cast(sitting).line("WAKE_1"))                 // the eyes open
            .add(new Shot(1.6))
            // the pain lets go: up from the chair, and the player has the MC
            .add(new Shot(1.0).cast().showPlayer().facePlayer(Direction.SOUTH).sound("stand_up").line("WAKE_2"));
    }

    /**
     * The first memory, brought by the radio: Tatay humming the lullaby by the child's bed. On the last, held note the picture
     * cracks and breaks like a mirror, the piece of glass comes out of the dark and flies to the bag, and a riddle is left that
     * points to the next puzzle (the bathroom mirror).
     */
    public static Scene radio() {
        Actor asleep = Figures.child(PILLOW_X, BED_FOOT), tatay = Figures.tatay(66, 52);
        asleep.sit(Figures.asleep(Figures.CHILD, 11, BED_FOOT + 11 - PILLOW_TOP));
        tatay.face(Direction.WEST);
        return new Cutscene()
            .add(new Shot(0.9).dark(1))
            // the three shots up to the crack last as long as the tune takes to reach its last note, about 10 s
            .add(new Shot(1.8).in(MCBedroom.ID, true).hidePlayer().cast(asleep, tatay).hum(tatay).dark(0.1).sound(HUMMED))
            .add(new Shot(3.8).line("RADIO_1"))
            .add(new Shot(4.6).line("RADIO_2"))
            .add(new Shot(1.2).shatter(true).sound("frag_crack").shake(1))
            // the pieces fall, and the one that is kept comes out of the dark and flies to the bag
            .add(new Shot(2.0).sound("boss_debris").fragment(Fragments.RADIO))
            .add(new Shot(5.5).picture(Pictures.BLACK).shatter(false).cast().hum(null))
            .add(new Shot(2.0).picture(Pictures.RIDDLE).prompt("Continue"))
            .add(new Shot(0.3).picture(Pictures.NONE).in(MCBedroom.ID, false).showPlayer().dream(0).dark(0));
    }

    /**
     * The bathroom mirror, once it has all three of the MC's things back: the reflection moves as the MC does, then shows another
     * day (MirrorMemory draws it in the glass). The child's hair is tied, a message comes, the father leaves. The glass twists,
     * gives up its piece of the memory, and keeps a riddle that points to the kitchen table.
     */
    public static Scene mirror() {
        return new Cutscene()
            .add(new Shot(0.9).dark(1))
            .add(new Shot(2.6).reflect(MirrorMemory.SELF).dark(0))
            .add(new Shot(1.2).reflect(MirrorMemory.CHANGING).sound("memory_glitch", 0.6))
            .add(new Shot(2.0).reflect(MirrorMemory.HAIR_DOWN))                          // hair down, the tie in Tatay's hand
            .add(new Shot(2.8).reflect(MirrorMemory.TYING).line("MIRROR_1"))
            .add(new Shot(2.0).reflect(MirrorMemory.TIED).sound("item_pickup", 0.5))    // done, and he smiles
            .add(new Shot(1.4).reflect(MirrorMemory.MESSAGE).sound("message_ping"))
            .add(new Shot(2.4).reflect(MirrorMemory.TURNED))                             // turned aside, getting his phone
            .add(new Shot(0.5).reflect(MirrorMemory.TELLING).line("MIRROR_2"))
            .add(new Shot(0.5).line("MIRROR_3"))
            .add(new Shot(1.2))                                                          // he hesitates
            .add(new Shot(0.5).line("MIRROR_4"))
            .add(new Shot(2.6).reflect(MirrorMemory.LEAVING).sound("door_close", 0.6))
            .add(new Shot(MirrorMemory.TWIST).reflect(MirrorMemory.TWISTING).sound("memory_glitch", 0.7))
            .add(new Shot(5.5).reflect(MirrorMemory.MISTED).fragment(Fragments.MIRROR))  // the piece comes out and flies to the bag
            .add(new Shot(2.0).reflect(MirrorMemory.RIDDLE).prompt("Continue"))
            .add(new Shot(0.6).reflect(MirrorMemory.OFF));
    }

    /** After the key: the parents argue in the kitchen, and the child watches from the doorway. */
    public static Scene argument() {
        Actor child = Figures.child(66, 132), ghost = Figures.mc(40, 128), lurker = new Actor(Figures.SHADE, 96, 130);
        Actor nanay = Figures.nanay(94, 62), tatay = Figures.tatay(148, 62);
        Actor fleeing = Figures.child(BEDROOM_DOOR_X, BEDROOM_DOOR_Y);
        Actor watching = Figures.mc(BEDROOM_DOOR_X + 6, BEDROOM_DOOR_Y + 5), hiding = Figures.child(PILLOW_X, BED_FOOT);
        nanay.face(Direction.EAST);
        tatay.face(Direction.WEST);
        child.face(Direction.WEST);
        ghost.setGhost(true);
        watching.face(Direction.WEST);
        hiding.sit(Figures.asleep(Figures.CHILD, 11, BED_FOOT + 11 - PILLOW_TOP));
        return new Cutscene()
            .add(new Shot(0.6).dark(1))
            // In the dark, the argument arrives first, muffled, as if through a wall.
            .add(new Shot(1.4).sound("memory_glitch").sound("shadow_whisper", 0.3))
            // The child hurries from the living room to the kitchen doorway.
            .add(new Shot(1.0).in(LivingRoom.ID, true).hidePlayer().cast(child, ghost).dark(0.5).dream(1).flicker(0.8))
            .add(new Shot(0.3).walk(child, 14, 122))
            .add(new Shot(0.9).face(child, Direction.WEST).tremble(child))
            // Nanay and Tatay argue in the kitchen.
            .add(new Shot(0.5).in(Kitchen.ID, true).cast(nanay, tatay).tremble(null).dark(0.35).dream(1))
            .add(new Shot(0.4).line("KEY_1"))
            .add(new Shot(0.3).face(tatay, Direction.WEST).line("KEY_2"))
            .add(new Shot(0.3).walk(nanay, 116, 62).line("KEY_3"))
            .add(new Shot(0.3).line("KEY_4"))
            // Back at the doorway, a dark shape rises behind the child.
            .add(new Shot(1.9).in(LivingRoom.ID, true).cast(child, ghost, lurker).rise(lurker).tremble(child)
                    .sound("shadow_appear", 0.45).sound("shadow_whisper", 0.25).dark(0.55).dream(2).shake(1))
            .add(new Shot(0.5).in(Kitchen.ID, true).cast(nanay, tatay).tremble(null).dark(0.35).dream(1).shake(0))
            .add(new Shot(0.3).line("KEY_5"))
            .add(new Shot(0.3).face(tatay, Direction.SOUTH).line("KEY_6"))
            .add(new Shot(0.3).walk(nanay, 124, 62).line("KEY_7"))
            // Silence: the child remains at the doorway while the shape draws closer.
            .add(new Shot(1.5).dark(0.55).loop())
            .add(new Shot(1.2).in(LivingRoom.ID, true).cast(child, ghost, lurker).tremble(child).dark(0.6).dream(2))
            .add(new Shot(0.9).walk(lurker, 76, 130).sound("shadow_steps", 0.4))
            // A board creaks; both parents turn toward the doorway.
            .add(new Shot(0.9).in(Kitchen.ID, true).cast(nanay, tatay).tremble(null).dark(0.35).dream(1)
                    .face(nanay, Direction.EAST).face(tatay, Direction.EAST).sound("step_wood", 0.8).shake(1))
            // The child is caught, then runs for their room.
            .add(new Shot(0.8).in(LivingRoom.ID, true).cast(child, ghost, lurker).tremble(child).dark(0.6).dream(3).shake(0)
                    .sound("winded", 0.6).face(ghost, Direction.WEST))
            .add(new Shot(0.2).tremble(null).face(child, Direction.NORTH).face(ghost, Direction.NORTH).face(lurker, Direction.NORTH).dream(2))
            .add(new Shot(0.2).run(child, 12, 59).walk(ghost, 24, 112))
            // The child dives under the blanket; the MC watches from the middle of the room.
            .add(new Shot(0.35).dark(1).sound("door_slam", 0.5))
            .add(new Shot(0.3).in(MCBedroom.ID, true).cast(fleeing, watching).dark(0.5).dream(2)
                    .run(fleeing, 44, 86).walk(watching, 140, 108))
            .add(new Shot(1.0).cast(hiding, watching).tremble(hiding).flicker(0.35).sound("stand_up", 0.6).face(watching, Direction.WEST))
            .add(new Shot(1.6).loop("chase_heartbeat"))
            // The memory lets go and leaves a riddle; the player returns to the kitchen, where the key then falls (Session.dropKey).
            .add(new Shot(0.7).picture(Pictures.BLACK).dark(1).cast().tremble(null).loop())
            .add(new Shot(2.0).picture(Pictures.RIDDLE_KEY).prompt("Continue"))
            .add(new Shot(1.0).picture(Pictures.NONE).in(Kitchen.ID, false).showPlayer().dream(0).dark(0));
    }

    /** The secret compartment in the right-hand drawers of the desk, where the shadow pours out from. */
    private static final int COMPARTMENT_X = 150, COMPARTMENT_Y = 41;

    /**
     * After the node puzzle. Tatay hides a document in a secret desk compartment and fades away. The MC opens the drawer; the third
     * fragment comes out, then a shadow pours from the compartment and swallows the room. Trauma speaks in the endless dark. After
     * the MC answers, the room returns warped, red eyes open behind them, and the final words lead into the chase.
     */
    public static Scene office() {
        Actor tatay = Figures.tatay(145, 51), mc = Figures.mc(145, 54);
        tatay.face(Direction.NORTH);                // at his desk, his back to the room
        return new Cutscene().part(Part.OFFICE).then(new ChaseScene())
            .add(new Shot(0.6).dark(1))
            // The memory: Tatay alone at his desk, the MC watching from the player's position.
            .add(new Shot(1.2).in(FathersOffice.ID, true).hidePlayer().cast(tatay, mc).atPlayer(mc).dark(0.15).dream(1))
            // He looks around before opening the compartment.
            .add(new Shot(0.7).face(tatay, Direction.WEST))
            .add(new Shot(0.7).face(tatay, Direction.EAST))
            .add(new Shot(0.8).face(tatay, Direction.SOUTH))
            .add(new Shot(0.6).face(tatay, Direction.NORTH).sound("painting_open", 0.55))
            .add(new Shot(1.5).pose(tatay, Figures.holding(Figures.TATAY, Figures.PAPER)).sound("paper_read", 0.7))
            .add(new Shot(0.6).pose(tatay, null).sound("door_close", 0.3))
            .add(new Shot(2.4).vanish(tatay).sound("remnant_fade", 0.6))
            // The MC moves closer to the drawer.
            .add(new Shot(0.4).cast(mc).walk(mc, 145, 54).line("VISION_1"))
            .add(new Shot(0.3).face(mc, Direction.NORTH))
            // The drawer opens; the memory gives up its fragment.
            .add(new Shot(0.6).sound("painting_open", 0.45))
            .add(new Shot(4.8).fragment(Fragments.VAULT).untilQuiet())
            // A shadow pours out of the compartment and swallows the screen.
            .add(new Shot(0.5).flash(0.45).dream(3).shake(2).sound("memory_glitch"))
            .add(new Shot(1.2).engulf(COMPARTMENT_X, COMPARTMENT_Y, 3.6).spare(mc).dream(2).shake(0).sound("shadow_whisper", 0.35))
            .add(new Shot(1.2).sound("shadow_appear", 0.6).loop("shadow_whisper"))
            .add(new Shot(1.2).sound("shadow_lunge", 0.9).sound("blackout_swell", 0.7).shake(1))
            // Nothing is left but the MC, in an endless dark; Trauma speaks out of it.
            .add(new Shot(0.8).inVoid(true).shake(0).dark(0).dream(1).loop().music(""))
            .add(new Shot(0.3).line("VISION_2").shake(1))
            .add(new Shot(0.9).face(mc, Direction.SOUTH).shake(0))
            .add(new Shot(0.3).line("VISION_3"))
            .add(new Shot(0.3).face(mc, Direction.EAST).line("VISION_4"))
            .add(new Shot(0.3).choice("I'll stop.", "CHOICE_STOP", "No way. I need to know.", "CHOICE_ON"))
            // The room returns warped, and blood red eyes open just behind the MC.
            .add(new Shot(0.9).inVoid(false).in(FathersOffice.ID, false).dark(0.4).dream(3).shake(1)
                    .sound("memory_glitch", 0.8).music("music/darkening"))
            .add(new Shot(1.3).eyes(mc, true).sound("shadow_appear", 0.8).shake(0))
            // The room drops away again: the MC and the eyes, and the voice.
            .add(new Shot(0.5).inVoid(true).dark(0).dream(2))
            .add(new Shot(0.3).ifChose(0).line("TRAUMA_LIES").shake(3).flash(0.25))
            .add(new Shot(0.3).shake(0).line("VISION_5"))
            .add(new Shot(0.3).line("VISION_6"))
            // The eyes shut; a static screech breaks the screen; the chase follows.
            .add(new Shot(0.9).eyes(mc, false).dark(1).music(""))
            .add(new Shot(0.9).picture(Pictures.STATIC).sound("static_screech").shake(4).dream(3))
            .add(new Shot(0.5).picture(Pictures.BLACK).shake(0).dream(0).inVoid(false))
            .add(new Shot(6.6).picture(Pictures.RIDDLE_CHASE).prompt("Continue"))
            .add(new Shot(0.5).picture(Pictures.BLACK));
    }

    /** The shadow's feet line once it is beaten (story/boss/BossFight: it shrinks where it stood, its feet fixed). */
    private static final int SHADE_FEET = 87;

    /**
     * After the final encounter. Trauma has shrunk, where the MC beat it, into a silhouette of the MC. The MC creeps closer ("Is it...
     * over?"); it curls inward, trembling. [E] Reach out: it lets out one last cry and convulses, and comes apart; under it is a
     * small, crying child, the MC as a child. The MC freezes ("...That's me."), the last fragment comes to them, and everything
     * blurs. The four fragments are then put back together (GlassScene) before the memory of that night.
     */
    public static Scene reveal(int x) {
        int sx = x - 5;                             // where the shadow shrank
        Actor shade = new Actor(Figures.SHADE, sx, SHADE_FEET), child = Figures.child(sx, SHADE_FEET), mc = Figures.mc(sx, SHADE_FEET + 40);
        shade.sit(Figures.SHADE);
        child.sit(Figures.sitting(Figures.CHILD));
        child.hide(true);                           // under the shadow, until it comes apart
        return new Cutscene().part(Part.REVEAL).then(new GlassScene())
            // the MC stands where the fight ended; the shadow, small now, breathing unevenly
            .add(new Shot(1.0).in(TangledRoom.ID, false).hidePlayer().cast(child, shade, mc).atPlayer(mc).dark(0.25).dream(1).loop("breath_uneven"))
            // the MC comes closer, slowly
            .add(new Shot(0.4).creep(mc, sx, SHADE_FEET + 36).line("REVEAL_1"))
            .add(new Shot(0.3).face(mc, Direction.NORTH))
            // it curls inward, trembling
            .add(new Shot(1.6).pose(shade, Figures.crouch(Figures.SHADE)).tremble(shade).sound("breath_uneven", 0.45))
            .add(new Shot(0.3).line("REVEAL_2"))
            .add(new Shot(0.5).prompt("Reach out"))
            // the MC touches it
            .add(new Shot(0.3).creep(mc, sx, SHADE_FEET + 31))                       // close enough to touch; the child under it stays in sight
            .add(new Shot(0.2).face(mc, Direction.NORTH))
            // one last screeching cry: it convulses
            .add(new Shot(1.1).tremble(null).warp(shade).sound("static_screech").flash(0.55).shake(3).dream(3).loop())
            // and comes apart; under it, a small child, crying
            .add(new Shot(2.4).show(child).warp(null).dissolve(shade).shake(1).dream(2).sound("child_crying", 0.8))
            .add(new Shot(0.5).cast(child, mc).tremble(child).dream(1))
            .add(new Shot(0.3).line("REVEAL_3"))
            // the MC freezes where they stand
            .add(new Shot(1.4))
            .add(new Shot(0.3).line("REVEAL_4"))
            // the last fragment
            .add(new Shot(4.8).fragment(Fragments.TRAUMA).untilQuiet())
            // everything blurs; the four pieces are in the MC's hands
            .add(new Shot(2.0).blur(1).dream(2).sound("frag_shimmer", 0.6))
            .add(new Shot(0.9).dark(1));
    }

    /** The bedroom's own door. */
    private static final int BEDROOM_DOOR_X = 170, BEDROOM_DOOR_Y = 107;
    /** In the living room: the child at their own door (on the west wall), Tatay at the front door, on the open floor by it. */
    private static final int PEEK_X = 2, DOORWAY_X = 12, DOORWAY_Y = 60, FRONT_X = 122, FRONT_Y = 169;
    /** Where the child sits and cries by Tatay; the ending opens with the child in the same spot. */
    private static final int KNEEL_X = FRONT_X - 16, KNEEL_Y = FRONT_Y - 1;
    /** Where the figure kneels by him afterwards. */
    private static final int PLANT_X = FRONT_X + 18, PLANT_Y = FRONT_Y;

    /**
     * The night Tatay died, as the child lived it. In the child's room Tatay tucks them into bed and hums; three knocks at the front door.
     * Tatay looks toward it, turns to the child ("Stay here.") and goes. From the doorway of their room the child sees it: Tatay at
     * the front door, reasoning with two figures lost in darkness. A gun is raised. One shot: the screen flashes red and goes black.
     * Then one of the figures kneels by him, leaves a gun at his side, slips something into his pocket and phones it in, and both
     * leave. Silence. "Tatay...?" The child comes out and goes to him. No answer. The child cries, and the memory lets go.
     */
    public static Scene finalMemory() {
        Actor child = Figures.child(PILLOW_X, BED_FOOT), tatay = Figures.tatay(66, 52);
        child.sit(Figures.asleep(Figures.CHILD, 11, BED_FOOT + 11 - PILLOW_TOP));     // in bed, under the blanket
        tatay.face(Direction.WEST);
        Actor peeking = Figures.child(PEEK_X, DOORWAY_Y), there = Figures.tatay(FRONT_X, FRONT_Y);
        Actor one = Figures.stranger(FRONT_X + 22, FRONT_Y + 9), two = Figures.stranger(FRONT_X + 42, FRONT_Y + 11);   // in the open doorway
        peeking.face(Direction.EAST);
        peeking.hide(true);                         // still in their room, out of sight
        there.face(Direction.EAST);
        one.face(Direction.WEST);
        two.face(Direction.WEST);
        return new Cutscene().part(Part.NIGHT).startingDark(Pictures.NONE).then(ending())
            // the child's room: the child in bed, Tatay leaning over to tuck them in, then humming to them
            .add(new Shot(1.6).in(MCBedroom.ID, true).hidePlayer().cast(child, tatay).dark(0.15).dream(1).loop().music(""))
            .add(new Shot(1.6).pose(tatay, Figures.crouch(Figures.TATAY)).sound("bag_putaway", 0.3))    // he tucks the blanket in
            .add(new Shot(0.5).pose(tatay, null))
            .add(new Shot(3.4).hum(tatay).loop(HUMMED))
            .add(new Shot(2.2).hum(null).loop().sound("front_knock").dark(0.3))// three knocks at the front door: the humming stops
            .add(new Shot(0.9).face(tatay, Direction.EAST))                          // he looks toward the door
            .add(new Shot(0.5).face(tatay, Direction.WEST))                          // and turns to the child
            .add(new Shot(0.3).line("NIGHT_1"))
            .add(new Shot(0.3).walk(tatay, BEDROOM_DOOR_X, BEDROOM_DOOR_Y))           // he goes
            .add(new Shot(1.2).cast(child).sound("door_close", 0.35))
            .add(new Shot(1.8).sound("door_open", 0.3))                              // the front door creaks open
            // what the child sees from their room: Tatay at the front door, figures lost in the dark; the picture shakes
            .add(new Shot(1.4).in(LivingRoom.ID, true).cast(peeking, there, one, two).openDoor().dark(0.55).dream(3)
                    .shake(1).warp(one).sound("shadow_whisper", 0.25))
            .add(new Shot(1.1).step(there, FRONT_X + 5, FRONT_Y).sound("shadow_whisper", 0.2))    // he reasons with them
            .add(new Shot(0.9).step(there, FRONT_X, FRONT_Y))
            // a gun is raised
            .add(new Shot(0.7).face(there, Direction.EAST).sound("gun_cock", 0.8).shake(2))
            .add(new Shot(0.3).lineAbove("NIGHT_FIG_1").shake(1))
            .add(new Shot(0.3).lineAbove("NIGHT_FIG_2"))
            // one shot: red, then black
            .add(new Shot(0.25).fall(there).sound("gunshot").flashRed(0.95).shake(3))
            .add(new Shot(0.35).sound("collapse_thud").shake(3))
            .add(new Shot(0.9).dark(1))
            .add(new Shot(1.4))
            // the dark thins: one of them comes over, kneels, puts a gun by his side, and something in his pocket
            .add(new Shot(1.8).warp(null).dark(0.28).dream(1))
            .add(new Shot(0.3).step(one, PLANT_X, PLANT_Y))
            .add(new Shot(0.3).face(one, Direction.WEST))
            .add(new Shot(1.2).pose(one, Figures.crouch(Figures.STRANGER)))
            .add(new Shot(1.6).gun(FRONT_X + 4, FRONT_Y + 9).sound("bag_drop"))
            .add(new Shot(2.2).tuck(PLANT_X, PLANT_Y - 3, FRONT_X + 7, FRONT_Y + 3).sound("bag_putaway"))
            .add(new Shot(0.6).pose(one, null))
            // standing over him, it phones it in
            .add(new Shot(1.4).pose(one, Figures.holding(Figures.STRANGER, Figures.PHONE)).sound("safe_beep", 0.6))
            .add(new Shot(0.5).lineAbove("CALL_1"))                                  // CALL_1 -> CALL_2
            .add(new Shot(0.8).pose(one, null).sound("peg_click", 0.6))
            // they go back the way they came
            .add(new Shot(0.3).step(one, FRONT_X + 30, FRONT_Y + 9))
            .add(new Shot(0.9).face(one, Direction.SOUTH).vanish(one))
            .add(new Shot(0.9).vanish(two))
            // the door shuts, and footsteps go away
            .add(new Shot(0.45).cast(peeking, there).shutDoor().sound("door_close", 0.6))
            .add(new Shot(0.45).sound("step_wood", 0.5))
            .add(new Shot(0.45).sound("step_wood", 0.35))
            .add(new Shot(0.45).sound("step_wood", 0.2))
            .add(new Shot(0.6).sound("step_wood", 0.12))
            .add(new Shot(2.0))                                                      // for a moment, no sound at all
            // the child peeks out of their room
            .add(new Shot(1.0).dark(0.5).dream(1))
            .add(new Shot(0.6).show(peeking).creep(peeking, DOORWAY_X, DOORWAY_Y))
            .add(new Shot(0.3).line("NIGHT_2"))
            // and goes to him
            .add(new Shot(0.3).walk(peeking, KNEEL_X, KNEEL_Y))
            .add(new Shot(0.3).face(peeking, Direction.EAST))
            .add(new Shot(1.8))                                                      // no response
            .add(new Shot(3.6).pose(peeking, Figures.sitting(Figures.CHILD)).tremble(peeking).sound("child_crying"))
            // the memory slowly lets go
            .add(new Shot(2.6).dark(1, 2.6).blur(1))
            .add(new Shot(0.6).picture(Pictures.BLACK).cast().tremble(null).blur(0).dream(0))
            .add(new Shot(1.0).line("NIGHT_3"));                                     // said over the black, so the words hide nothing
    }

    /** In the Present: the way through the house to Tatay's office. */
    private static final int KITCHEN_DOOR_X = 6, KITCHEN_DOOR_Y = 123;          // the living room's west door to the kitchen
    private static final int OFFICE_DOOR_X = 295, OFFICE_DOOR_Y = 59;           // in front of the living room's east door to the office
    private static final int KEY_X = 148, KEY_Y = 86;                           // by the kitchen table, where the key was
    /** How long a walk through a door takes to go dark, and to come up again in the next room. */
    private static final double DOOR_FADE = 0.45;

    /**
     * The MC comes back for the child, then wakes in the armchair in the Present, takes the key from the kitchen and goes to the
     * office. There the player finds the document (FindDocument).
     */
    public static Scene ending() {
        Actor child = Figures.child(KNEEL_X, KNEEL_Y), me = Figures.mc(KNEEL_X + 66, KNEEL_Y);
        Actor waking = new Actor(Figures.MC, CHAIR_X, CHAIR_Y), up = Figures.hurting(WAKE_X, WAKE_Y), stood = Figures.mc(WAKE_X, WAKE_Y);
        waking.sit(ChairArt.awake());
        Actor inKitchen = Figures.mc(220, 107), across = Figures.mc(12, 123);
        child.sit(Figures.coveringEars());
        me.face(Direction.WEST);
        inKitchen.face(Direction.WEST);
        across.face(Direction.EAST);
        return new Cutscene().part(Part.ENDING).startingDark(Pictures.BLACK).then(new FindDocument())
            // back from the memory: the child sits alone where Tatay fell, crying, hands over their ears
            .add(new Shot(1.5).in(LivingRoom.ID, false).picture(Pictures.NONE).hidePlayer().cast(child, me).dark(0.25).music("music/ending"))
            .add(new Shot(2.2).tremble(child).sound("child_crying", 0.8))
            // the MC comes slowly, and sits down beside them, but not too close
            .add(new Shot(0.3).step(me, KNEEL_X + 34, KNEEL_Y))                      // (the furniture is in the path finder's way)
            .add(new Shot(0.4).face(me, Direction.SOUTH))
            .add(new Shot(1.2).pose(me, Figures.sitting(Figures.MC)))
            .add(new Shot(2.2).sound("child_crying", 0.5))                           // the child doesn't run
            .add(new Shot(0.5).line("END_1"))
            .add(new Shot(1.0).tremble(null).pose(child, Figures.sitting(Figures.CHILD)))   // the child looks up
            .add(new Shot(0.5).line("END_2"))
            // the MC gets up, steps over, and sits down again right beside them
            .add(new Shot(0.5).pose(me, null))
            .add(new Shot(0.3).step(me, KNEEL_X + 15, KNEEL_Y))
            .add(new Shot(0.3).face(me, Direction.SOUTH))
            .add(new Shot(0.8).pose(me, Figures.sitting(Figures.MC)))
            .add(new Shot(0.5).line("END_3"))
            .add(new Shot(0.5).line("END_4"))
            .add(new Shot(0.5).line("END_5"))
            .add(new Shot(1.2))
            .add(new Shot(0.5).line("END_6"))
            .add(new Shot(0.5).line("END_7"))
            .add(new Shot(0.5).line("END_8"))
            .add(new Shot(5.0).fade(child, true).sound("particles_rise"))
            .add(new Shot(2.0).cast(me))                                             // the room is still
            .add(new Shot(2.4).blur(1).dark(1, 2.4))                                 // everything blurs and darkens
            // the Present: the MC comes to in the armchair, the room swimming, their ears ringing
            .add(new Shot(1.8).toPresent().in(LivingRoom.ID, false).cast(waking).blur(0.8).dark(0.6, 1.8).music("").sound("ear_ringing"))
            .add(new Shot(2.8).dark(0, 2.4).blur(0).sound("breath_uneven"))
            .add(new Shot(1.0))
            // they get up, holding their head
            .add(new Shot(1.6).cast(up).sound("stand_up"))
            .add(new Shot(0.8).cast(stood).music("music/ending"))                       // the hand comes down
            // to the kitchen
            .add(new Shot(0.5).walk(stood, KITCHEN_DOOR_X, KITCHEN_DOOR_Y))
            .add(new Shot(DOOR_FADE).sound("door_open").dark(1, DOOR_FADE))
            .add(new Shot(DOOR_FADE).in(Kitchen.ID, false).cast(inKitchen).dark(0, DOOR_FADE))
            .add(new Shot(0.5).walk(inKitchen, KEY_X, KEY_Y))                        // the table, where the key was in the memory
            .add(new Shot(0.8).face(inKitchen, Direction.WEST))
            .add(new Shot(1.6).pose(inKitchen, Figures.holding(Figures.MC, Figures.KEY)).sound("key_pickup"))
            .add(new Shot(0.4).pose(inKitchen, null).face(inKitchen, Direction.EAST))
            .add(new Shot(0.5).walk(inKitchen, 232, 107))
            .add(new Shot(DOOR_FADE).sound("door_open").dark(1, DOOR_FADE))
            // across the living room to the office, and the key in its lock
            .add(new Shot(DOOR_FADE).in(LivingRoom.ID, false).cast(across).dark(0, DOOR_FADE))
            .add(new Shot(0.5).walk(across, OFFICE_DOOR_X, OFFICE_DOOR_Y))
            .add(new Shot(0.3).face(across, Direction.EAST))
            .add(new Shot(1.2).sound("door_locked"))
            .add(new Shot(1.4).sound("safe_unlock"))
            .add(new Shot(DOOR_FADE + 0.2).sound("door_open").dark(1, DOOR_FADE));
    }

    /**
     * The MC has found it, standing at (x, y): the document and the old photograph. Then the player chooses. Let the truth out: a
     * picture of the document, the article, and after the MC has left home, the morning paper. Keep it: the document goes back.
     */
    public static Scene document(int x, int y) {
        Actor atDesk = Figures.mc(x, y), atDoor = Figures.mc(155, 172);
        atDoor.face(Direction.NORTH);
        return new Cutscene().part(Part.DOCUMENT)
            .add(new Shot(1.5).toPresent().in(FathersOffice.ID, false).hidePlayer().cast(atDesk).face(atDesk, Direction.NORTH).dark(0.15)
                    .sound("painting_open").music("music/ending"))
            .add(new Shot(1.8).pose(atDesk, Figures.holding(Figures.MC, Figures.PAPER)).sound("paper_read"))
            .add(new Shot(0.5).line("DESK_1"))
            .add(new Shot(1.6).pose(atDesk, Figures.holding(Figures.MC, Figures.PHOTO)).picture(Pictures.OLD_PHOTO))
            .add(new Shot(0.5).line("DESK_2"))
            .add(new Shot(0.8).picture(Pictures.NONE))
            .add(new Shot(0.3).choice("Let the truth out.", "CHOICE_TRUTH", "Keep it to myself.", "CHOICE_KEEP"))
            // the truth: the MC's phone comes up at the side of the screen, aimed at the document: the player takes the picture
            .add(new Shot(1.0).ifChose(0).pose(atDesk, null).line("DESK_3"))
            .add(new Shot(PhoneArt.AIM).ifChose(0).pose(atDesk, Figures.holding(Figures.MC, Figures.PHONE)).picture(Pictures.CAMERA)
                    .prompt("Snap photo"))
            .add(new Shot(1.4).ifChose(0).picture(Pictures.SHUTTER).sound("peg_click"))   // click: the flash
            // then the article, with that picture attached to it
            .add(new Shot(PhoneArt.ATTACH).ifChose(0).picture(Pictures.PHONE).sound("bag_click"))
            .tapping(PhoneArt.typingTime(), 0)
            .add(new Shot(3.0).ifChose(0))                                           // a moment to read it
            // kept: the document goes back behind the picture, where Tatay hid it
            .add(new Shot(0.5).ifChose(1).line("KEEP_1"))
            .add(new Shot(0.8).ifChose(1).pose(atDesk, null))
            .add(new Shot(1.6).ifChose(1).sound("painting_open"))
            .add(new Shot(0.5).ifChose(1).line("KEEP_2"))
            .add(new Shot(1.5).picture(Pictures.BLACK).dark(1))
            // the doorway
            .add(new Shot(2.0).in(LivingRoom.ID, false).picture(Pictures.NONE).cast(atDoor).dark(0))
            .add(new Shot(1.8).sound("boss_knock_1"))
            .add(new Shot(1.2).face(atDoor, Direction.SOUTH))
            .add(new Shot(1.0).line("LAST_1"))
            // and the MC leaves home
            .add(new Shot(0.8).openDoor().sound("door_open"))
            .add(new Shot(0.4).step(atDoor, 155, 182))
            .add(new Shot(1.2).dark(1, 1.0))
            .add(new Shot(1.6).sound("door_close", 0.7))
            // the truth, out: the morning paper
            .add(new Shot(9.0).ifChose(0).picture(Pictures.NEWSPAPER).sound("paper_read"))
            .add(new Shot(1.2).ifChose(0).picture(Pictures.BLACK))
            .add(new Shot(8.0).picture(Pictures.TITLE).music(""))
            .add(new Shot(1.0).picture(Pictures.THE_END).theEnd());
    }
}
