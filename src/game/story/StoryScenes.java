package game.story;

import game.entity.Actor;
import game.puzzle.Fragments;
import game.rooms.Bathroom;
import game.rooms.FathersOffice;
import game.rooms.Kitchen;
import game.rooms.LivingRoom;
import game.rooms.MCBedroom;
import game.rooms.TangledRoom;
import game.ui.fx.Pal;
import game.world.Direction;

/**
 * Every cutscene of the story, in order, as the team's script writes it. The words are in res/script/script.txt; this class says
 * what is seen and heard around them: who stands where, which sound plays, which picture comes up.
 * ABSTRACTION: a scene is only a list of Shots; how a shot is played is Cutscene's business.
 */
public final class StoryScenes {
    private StoryScenes() { }

    /** Where the MC lies at the start: on the floor of the living room, in front of the old clock. */
    public static final int WAKE_X = 151, WAKE_Y = 58;

    /** Where the MC comes in (just inside the front door). */
    private static final int DOOR_X = 155, DOOR_Y = 174;
    /** Where the MC stops after coming in, and the player takes over to look around. */
    public static final int STOP_X = 112, STOP_Y = 146;

    /** The MC comes home through the front door. Then the player looks around (LookAround), until the headache. */
    public static Scene intro() {
        Actor home = Figures.mc(DOOR_X, DOOR_Y);
        home.face(Direction.NORTH);
        return new Cutscene().startingDark(Pictures.NONE).then(new LookAround())
            .add(new Shot(1.4).hidePlayer().cast(home).dark(0).sound("door_open"))
            .add(new Shot(0.3).walk(home, STOP_X, STOP_Y))
            .add(new Shot(0.8).face(home, Direction.SOUTH).line("OPEN_1"))
            .add(new Shot(0.1).cast().showPlayer());
    }

    /**
     * The headache, from where the MC stands (x, y): a few stumbling steps toward the old clock, and the fall; in the black, the
     * knocks, three flashes of memory and the shot; then the MC wakes on the floor. The things stay in the room until it is black.
     */
    static Scene headache(LookAround things, int x, int y) {
        Actor hurting = Figures.hurting(x, y);
        // the people in the three memories
        Actor child = Figures.child(116, 70), tatay = Figures.tatay(172, 70);
        Actor little = Figures.child(130, 86), smiling = Figures.tatay(170, 68);
        Actor watching = Figures.child(112, 150), figure = new Actor(Figures.silhouette(Figures.TATAY, Figures.DARK.getRGB()), 155, 178);
        child.face(Direction.EAST);
        tatay.face(Direction.WEST);
        little.face(Direction.EAST);
        smiling.face(Direction.NORTH);
        watching.face(Direction.EAST);
        figure.setRise(0);
        return new Cutscene().takingOver(things, things.dimness(), hurting).withControlsAfter()
            .add(new Shot(1.8).sound("headache").line("OPEN_2"))
            .add(new Shot(0.3).walk(hurting, WAKE_X, WAKE_Y).stumble())
            .add(new Shot(1.4).cast().showPlayer().collapse())
            .add(new Shot(1.2).lie().sound("collapse_thud"))
            .add(new Shot(1.8).dark(1).sound("blackout_swell"))
            // in the black
            .add(new Shot(2.8).picture(Pictures.BLUR).sound("ear_ringing").sound("breath_uneven"))
            .add(new Shot(1.6).sound("boss_knock_1"))
            .add(new Shot(0.15).flash(0.4))
            // memory 1: the child goes up to Tatay
            .add(new Shot(1.0).picture(Pictures.NONE).in(LivingRoom.ID, true).hidePlayer().cast(child, tatay).dark(0.2).sound("name_call"))
            .add(new Shot(1.4).walk(child, 154, 70))
            .add(new Shot(1.2))
            .add(new Shot(0.5).picture(Pictures.BLUR).dark(1).line("INTRO_1"))
            .add(new Shot(1.6).sound("boss_knock_2").flash(0.3))
            // memory 2: Tatay turns round and comes to the child
            .add(new Shot(1.2).picture(Pictures.NONE).cast(little, smiling).dark(0.2))
            .add(new Shot(0.8).face(smiling, Direction.WEST))
            .add(new Shot(1.0).walk(smiling, 146, 86))
            .add(new Shot(1.4).face(smiling, Direction.WEST))
            .add(new Shot(0.5).picture(Pictures.BLUR).dark(1).line("INTRO_2"))
            .add(new Shot(1.6).sound("boss_knock_3").flash(0.5))
            // memory 3: someone in the open front door
            .add(new Shot(1.2).picture(Pictures.NONE).cast(watching, figure).openDoor().dark(0.3))
            .add(new Shot(1.2).rise(figure))
            .add(new Shot(1.4))
            .add(new Shot(1.8).picture(Pictures.BLACK))
            .add(new Shot(1.8).sound("door_open"))
            .add(new Shot(0.5).sound("gunshot").flash(1).shake(3))
            // in the black: the MC will wake in the Past, on the floor
            .add(new Shot(2.2).toPast().in(LivingRoom.ID, false).cast().shutDoor().showPlayer().dark(1))
            .add(new Shot(2.8).picture(Pictures.NONE).dark(0).sound("ear_ringing").sound("breath_uneven"))
            .add(new Shot(0.6).line("WAKE_1"))
            .add(new Shot(3.0).standUp().sound("stand_up"))
            .add(new Shot(1.0).upright().line("WAKE_2"));
    }

    /** The radio plays the lullaby: the bedroom as it was, the child, and a figure humming along. */
    public static Scene radio() {
        Actor child = Figures.child(92, 100), humming = new Actor(Figures.silhouette(Figures.NANAY, Figures.faded(Pal.LIGHT)), 138, 104);
        humming.face(Direction.WEST);
        return new Cutscene()
            .add(new Shot(2.0).sound("lullaby"))
            .add(new Shot(0.9).dark(1))
            .add(new Shot(2.0).in(MCBedroom.ID, true).hidePlayer().dark(0.1))
            .add(new Shot(0.5).line("RADIO_1"))
            .add(new Shot(3.0).cast(child))
            .add(new Shot(4.0).cast(child, humming))
            .add(new Shot(1.5).dark(1))
            .add(new Shot(1.0).in(MCBedroom.ID, false).cast().showPlayer().dream(0).dark(0));
    }

    /** The bathroom mirror brings back another moment: the hair being tied, the phone, the father leaving. */
    public static Scene mirror() {
        Actor child = Figures.child(62, 60), tatay = Figures.tatay(77, 60);
        child.face(Direction.NORTH);
        tatay.face(Direction.WEST);
        return new Cutscene()
            .add(new Shot(0.9).dark(1))
            .add(new Shot(1.8).in(Bathroom.ID, true).hidePlayer().cast(child, tatay).dark(0.1))
            .add(new Shot(0.5).line("MIRROR_1"))
            .add(new Shot(1.5))
            .add(new Shot(2.6).face(tatay, Direction.SOUTH).sound("phone_ring"))
            .add(new Shot(0.5).line("MIRROR_2").face(tatay, Direction.WEST))
            .add(new Shot(0.5).line("MIRROR_3").face(child, Direction.EAST))
            .add(new Shot(1.2))
            .add(new Shot(0.5).line("MIRROR_4"))
            .add(new Shot(0.3).walk(tatay, 12, 79))                           // out by the bathroom door
            .add(new Shot(1.8).cast(child).face(child, Direction.WEST).sound("memory_glitch").dream(2))
            .add(new Shot(1.0).dark(1))
            .add(new Shot(1.0).in(Bathroom.ID, false).cast().showPlayer().dream(0).dark(0));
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

    /** After the node puzzle: the office, the hidden document, the voice, the choice; then the chase. */
    public static Scene office() {
        Actor tatay = Figures.tatay(140, 54), trauma = Figures.trauma(176, 104);
        tatay.face(Direction.NORTH);
        trauma.setRise(0);
        return new Cutscene().then(new ChaseScene())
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
            .add(new Shot(0.3).choice("I'll stop.", "CHOICE_STOP", "No way. I need to know.", "CHOICE_ON"))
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
        return new Cutscene().then(new GlassScene())             // the four fragments are put back together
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
     * The night the father died, as the child saw it: the knock; Tatay goes to open the front door; a shadow that is not the MC's
     * rises in the doorway and turns one blue eye on him; the shot, and he falls where he stands.
     */
    public static Scene finalMemory() {
        Actor tatay = Figures.tatay(163, 136), child = Figures.child(112, 150), stranger = Figures.stranger(162, 181);
        tatay.sit(Figures.TATAY_SOFA);
        child.face(Direction.EAST);
        stranger.setRise(0);
        return new Cutscene().startingDark(Pictures.NONE).then(ending())
            .add(new Shot(1.8).in(LivingRoom.ID, true).hidePlayer().cast(tatay, child).dark(0.25))
            .add(new Shot(2.0).sound("front_knock"))
            .add(new Shot(0.8).pose(tatay, null).face(tatay, Direction.SOUTH))
            .add(new Shot(1.2).line("NIGHT_1"))
            .add(new Shot(0.3).walk(tatay, 155, 176))
            .add(new Shot(0.6).face(tatay, Direction.SOUTH))
            // the door opens, and he steps aside for whoever it is
            .add(new Shot(1.0).openDoor().sound("door_open").walk(tatay, 126, 176))
            .add(new Shot(1.0).face(tatay, Direction.EAST).cast(tatay, child, stranger).rise(stranger))
            .add(new Shot(0.6))
            .add(new Shot(1.8).face(stranger, Direction.WEST))               // one blue eye turns to him
            .add(new Shot(0.25).fall(tatay).sound("gunshot").flash(0.92).shake(3))
            .add(new Shot(0.35).sound("collapse_thud").shake(3))
            .add(new Shot(2.0))                                              // the blood spreads
            .add(new Shot(0.9).dark(1))
            .add(new Shot(1.6).picture(Pictures.BLACK).cast())
            .add(new Shot(0.5).line("NIGHT_2"))
            .add(new Shot(4.0).sound("child_crying"));
    }

    /** The MC comes back for the child, takes the document, writes it down, and stands by the door. */
    public static Scene ending() {
        Actor child = Figures.child(150, 70), me = Figures.mc(210, 70), atDesk = Figures.mc(24, 107), atDoor = Figures.mc(155, 172);
        child.sit(Figures.crouch(Figures.CHILD));
        me.face(Direction.WEST);
        atDoor.face(Direction.NORTH);
        return new Cutscene().startingDark(Pictures.BLACK)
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
            .add(new Shot(1.5).dark(1))
            // the desk
            .add(new Shot(1.2).toPresent().in(FathersOffice.ID, false).cast(atDesk).dark(0.15))
            .add(new Shot(0.5).walk(atDesk, 140, 54))
            .add(new Shot(1.5).face(atDesk, Direction.NORTH).sound("painting_open"))
            .add(new Shot(1.8).pose(atDesk, Figures.holding(Figures.MC, Figures.PAPER)).sound("paper_read"))
            .add(new Shot(0.5).line("DESK_1"))
            .add(new Shot(2.0).pose(atDesk, Figures.holding(Figures.MC, Figures.PHOTO)))
            .add(new Shot(0.5).line("DESK_2"))
            .add(new Shot(1.0).pose(atDesk, null).line("DESK_3"))
            // the article, typed on the MC's phone, which comes up at the side of the screen
            .add(new Shot(0.8).pose(atDesk, Figures.holding(Figures.MC, Figures.PHONE)).picture(Pictures.PHONE))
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
