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
        Actor nanay = Figures.nanay(96, 62), tatay = Figures.tatay(146, 62), child = Figures.child(212, 106);
        nanay.face(Direction.EAST);
        tatay.face(Direction.WEST);
        child.face(Direction.WEST);
        return new Cutscene()
            .add(new Shot(0.9).dark(1))
            .add(new Shot(1.8).in(Kitchen.ID, true).hidePlayer().cast(nanay, tatay, child).dark(0.1))
            .add(new Shot(0.5).line("KEY_1"))                      // the whole argument, KEY_1 -> KEY_7
            .add(new Shot(2.0))
            .add(new Shot(1.6).fade(nanay, false).dream(2).sound("memory_glitch"))
            .add(new Shot(1.6).fade(tatay, false).dream(3))
            .add(new Shot(1.5).dark(1))
            .add(new Shot(1.0).in(Kitchen.ID, false).cast().showPlayer().dream(0).dark(0));
    }

    /** After the node puzzle: the office, the hidden document, the voice; then the chase. */
    public static Scene office() {
        Actor tatay = Figures.tatay(FindDocument.UNDER_X, FindDocument.UNDER_Y), trauma = Figures.trauma(176, 104);
        tatay.face(Direction.NORTH);
        trauma.setRise(0);
        return new Cutscene().part(Part.OFFICE).then(new ChaseScene())
            .add(new Shot(0.9).dark(1))
            .add(new Shot(1.8).in(FathersOffice.ID, true).hidePlayer().cast(tatay).dark(0.15))
            .add(new Shot(0.8).face(tatay, Direction.WEST))
            .add(new Shot(0.8).face(tatay, Direction.EAST))
            .add(new Shot(0.8).face(tatay, Direction.NORTH))
            .add(new Shot(2.0).sound("painting_open"))
            .add(new Shot(1.5).sound("paper_read"))
            .add(new Shot(0.5).line("VISION_1"))
            .add(new Shot(1.8).pose(tatay, Figures.holding(Figures.TATAY, Figures.PAPER)))
            .add(new Shot(1.2).flash(0.8).dream(3).shake(2).sound("memory_glitch").cast())
            .add(new Shot(1.8).in(FathersOffice.ID, false).showPlayer().dream(1).dark(0.5).music("music/darkening"))
            .add(new Shot(0.5).line("VISION_2").sound("shadow_appear").shake(1))
            .add(new Shot(0.5).line("VISION_3"))
            .add(new Shot(0.5).line("VISION_4"))
            .add(new Shot(2.2).cast(trauma).rise(trauma).dream(2).dark(0.15).sound("shadow_appear"))
            .add(new Shot(0.5).line("VISION_5"))
            .add(new Shot(0.5).line("VISION_6"))
            .add(new Shot(0.6).pose(trauma, Figures.TRAUMA_LOOMING).sound("static_screech").flash(0.7).shake(4).dream(3))
            .add(new Shot(0.8).dark(1));
    }

    /** Trauma has shrunk to the MC's size. The MC reaches out, and under it is the child. The 4th fragment. */
    public static Scene reveal(int x) {
        Actor shade = new Actor(Figures.SHADE, x - 5, 87), child = Figures.child(x - 5, 87);
        shade.sit(Figures.SHADE);
        child.sit(Figures.crouch(Figures.CHILD));
        return new Cutscene().part(Part.REVEAL).then(new GlassScene())             // the four fragments are put back together
            .add(new Shot(2.0).in(TangledRoom.ID, false).cast(shade).dark(0.25).sound("breath_uneven"))
            .add(new Shot(0.5).line("REVEAL_1"))
            .add(new Shot(0.5).line("REVEAL_2"))
            .add(new Shot(0.5).prompt("Reach out"))
            .add(new Shot(1.2).sound("static_screech").flash(1).shake(3).dream(3))
            .add(new Shot(2.5).cast(child).shake(0).dream(1).sound("child_crying"))
            .add(new Shot(0.5).line("REVEAL_3"))
            .add(new Shot(0.5).line("REVEAL_4"))
            .add(new Shot(6.0).fragment(Fragments.TRAUMA))
            .add(new Shot(2.0).dark(1).dream(0));
    }

    /**
     * The night the father died. It begins as the first memory did, in the child's bedroom, with Tatay humming by the bed.
     * The knock; "Stay here"; the child stays in the bedroom, and the camera follows him out to the front door. A shadow that
     * is not the MC's rises in the doorway and turns one blue eye on him; the shot, and he falls where he stands.
     * Then the shadow kneels by him, leaves a gun at his side, slips something into his pocket, phones it in, and goes.
     */
    public static Scene finalMemory() {
        Actor asleep = Figures.child(PILLOW_X, BED_FOOT), bedside = Figures.tatay(66, 52);
        asleep.sit(Figures.asleep(Figures.CHILD, 11, BED_FOOT + 11 - PILLOW_TOP));
        bedside.face(Direction.WEST);
        Actor tatay = Figures.tatay(12, 59), stranger = Figures.stranger(162, 176);
        stranger.setRise(0);
        return new Cutscene().part(Part.NIGHT).startingDark(Pictures.NONE).then(ending())
            // the bedroom: Tatay humming by the child's bed
            .add(new Shot(1.8).in(MCBedroom.ID, true).hidePlayer().cast(asleep, bedside).hum(bedside).loop(HUMMED).dark(0.15))
            .add(new Shot(3.2))
            // the knock: the humming stops, and from here the camera stays with him
            .add(new Shot(2.0).hum(null).loop().sound("front_knock"))
            .add(new Shot(1.0).face(bedside, Direction.EAST).follow(bedside))
            .add(new Shot(1.2).line("NIGHT_1"))
            .add(new Shot(0.3).walk(bedside, 170, 107))                      // to the bedroom door
            .add(new Shot(0.5).dark(1))
            // out into the living room, to the front door
            .add(new Shot(0.6).in(LivingRoom.ID, true).cast(tatay).follow(tatay).dark(0.25))
            .add(new Shot(0.3).walk(tatay, 155, 176))
            .add(new Shot(0.9).face(tatay, Direction.SOUTH))                 // he stops at the door
            // the door opens, and he steps aside for whoever it is
            .add(new Shot(1.0).openDoor().sound("door_open").walk(tatay, 126, 176))
            .add(new Shot(1.0).face(tatay, Direction.EAST).cast(tatay, stranger).rise(stranger))
            .add(new Shot(0.6))
            .add(new Shot(1.8).face(stranger, Direction.WEST))               // one blue eye turns to him
            .add(new Shot(0.25).fall(tatay).sound("gunshot").flash(0.92).shake(3))
            .add(new Shot(0.35).sound("collapse_thud").shake(3))
            .add(new Shot(2.0))                                              // the blood spreads
            // the shadow comes over, kneels, puts a gun by his side, and something in his pocket
            .add(new Shot(0.3).walk(stranger, 144, 176))
            .add(new Shot(1.2).pose(stranger, Figures.crouch(Figures.STRANGER)))
            .add(new Shot(1.6).gun(130, 185).sound("bag_drop"))
            .add(new Shot(2.2).tuck(144, 173, 133, 179).sound("bag_putaway"))
            .add(new Shot(0.6).pose(stranger, null))
            // standing over him, it phones it in
            .add(new Shot(1.4).pose(stranger, Figures.holding(Figures.STRANGER, Figures.PHONE)).sound("safe_beep", 0.6))
            .add(new Shot(0.5).lineAbove("CALL_1"))                        // CALL_1 -> CALL_2
            .add(new Shot(0.8).pose(stranger, null).sound("peg_click", 0.6))
            // it goes back the way it came, and the door shuts behind it
            .add(new Shot(0.3).walk(stranger, 162, 176))
            .add(new Shot(1.0).face(stranger, Direction.SOUTH).fade(stranger, false))
            .add(new Shot(1.0).cast(tatay).shutDoor().sound("door_close", 0.6))
            .add(new Shot(2.2))                                              // only him, and the gun that was not there before
            .add(new Shot(0.9).dark(1))
            .add(new Shot(1.0).picture(Pictures.BLACK).cast().follow(null))
            .add(new Shot(0.6).line("NIGHT_3"))                              // said over the black, so the words hide nothing
            .add(new Shot(0.5).line("NIGHT_2"))
            .add(new Shot(4.0).sound("child_crying"));
    }

    /** The MC comes back for the child. Then the player finds the document in Tatay's office (FindDocument). */
    public static Scene ending() {
        Actor child = Figures.child(150, 70), me = Figures.mc(210, 70);
        child.sit(Figures.crouch(Figures.CHILD));
        me.face(Direction.WEST);
        return new Cutscene().part(Part.ENDING).startingDark(Pictures.BLACK).then(new FindDocument())
            // the child
            .add(new Shot(1.5).in(LivingRoom.ID, false).picture(Pictures.NONE).hidePlayer().cast(child, me).dark(0.25).music("music/ending"))
            .add(new Shot(1.8).sound("child_crying"))
            .add(new Shot(0.5).walk(me, 168, 70))
            .add(new Shot(1.0).pose(me, Figures.crouch(Figures.MC)))
            .add(new Shot(0.5).line("END_1"))
            .add(new Shot(0.5).line("END_2"))
            .add(new Shot(0.8).walk(me, 160, 70))
            .add(new Shot(1.0).pose(me, Figures.crouch(Figures.MC)))
            .add(new Shot(0.5).line("END_3"))
            .add(new Shot(0.5).line("END_4"))
            .add(new Shot(0.5).line("END_5"))
            .add(new Shot(0.5).line("END_6"))
            .add(new Shot(0.5).line("END_7"))
            .add(new Shot(0.5).line("END_8"))
            .add(new Shot(5.0).fade(child, true).sound("particles_rise"))
            .add(new Shot(2.0).cast(me).pose(me, null))
            .add(new Shot(1.5).dark(1));
    }

    /** The MC has found it, standing at (x, y): the document, a picture of it that the player takes, the article, the door. */
    public static Scene document(int x, int y) {
        Actor atDesk = Figures.mc(x, y), atDoor = Figures.mc(155, 172);
        atDoor.face(Direction.NORTH);
        return new Cutscene().part(Part.DOCUMENT)
            .add(new Shot(1.5).in(FathersOffice.ID, false).hidePlayer().cast(atDesk).face(atDesk, Direction.NORTH).dark(0.15)
                    .sound("painting_open").music("music/ending"))
            .add(new Shot(1.8).pose(atDesk, Figures.holding(Figures.MC, Figures.PAPER)).sound("paper_read"))
            .add(new Shot(0.5).line("DESK_1"))
            .add(new Shot(2.0).pose(atDesk, Figures.holding(Figures.MC, Figures.PHOTO)))
            .add(new Shot(0.5).line("DESK_2"))
            .add(new Shot(1.0).pose(atDesk, null).line("DESK_3"))
            // the MC's phone comes up at the side of the screen, aimed at the document: the player takes the picture
            .add(new Shot(PhoneArt.AIM).pose(atDesk, Figures.holding(Figures.MC, Figures.PHONE)).picture(Pictures.CAMERA)
                    .prompt("Snap photo"))
            .add(new Shot(1.4).picture(Pictures.SHUTTER).sound("peg_click"))   // click: the flash
            // then the article, with that picture attached to it
            .add(new Shot(PhoneArt.ATTACH).picture(Pictures.PHONE).sound("bag_click"))
            .tapping(PhoneArt.typingTime())
            .add(new Shot(3.0))                                              // a moment to read it
            .add(new Shot(1.5).picture(Pictures.BLACK).dark(1))
            // the doorway
            .add(new Shot(2.0).in(LivingRoom.ID, false).picture(Pictures.NONE).cast(atDoor).dark(0))
            .add(new Shot(1.8).sound("boss_knock_1"))
            .add(new Shot(1.2).face(atDoor, Direction.SOUTH))
            .add(new Shot(1.0).line("LAST_1"))
            .add(new Shot(2.0).dark(1))
            .add(new Shot(8.0).picture(Pictures.TITLE).music(""))
            .add(new Shot(1.0).picture(Pictures.THE_END).theEnd());
    }
}
