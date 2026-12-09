package game;

import game.engine.GamePanel;
import game.rooms.Bathroom;
import game.rooms.FathersOffice;
import game.rooms.Kitchen;
import game.rooms.LivingRoom;
import game.rooms.MCBedroom;
import game.rooms.EmptyLivingRoom;
import game.rooms.PresentFathersOffice;
import game.rooms.PresentLivingRoom;
import game.rooms.TangledRoom;
import game.engine.Session;
import game.world.World;
import javax.swing.JFrame;
import java.util.function.Supplier;
import javax.swing.SwingUtilities;

public class Main {
    /** A new game: both houses built fresh (so a game started again from the title menu after an ending has none of the old one's changes). */
    static Session newSession() {
        // the PRESENT: the living room (every door is locked) and, once the key falls at the end, the office. The game starts here.
        World present = new World();
        present.addRoom(new PresentLivingRoom());
        present.addRoom(new PresentFathersOffice());   // reached only with the key that falls after the MC wakes
        present.start(PresentLivingRoom.ID);

        // the PAST: the whole house as it was (the memory, with the puzzles). The prologue brings the player here.
        World past = new World();
        past.addRoom(new LivingRoom());   // the hub
        past.addRoom(new Bathroom());
        past.addRoom(new Kitchen());
        past.addRoom(new FathersOffice());
        past.addRoom(new MCBedroom());
        past.addRoom(new EmptyLivingRoom());   // the living room after that night (after the chase); no door leads there on the map
        past.addRoom(new TangledRoom());       // the boss room (through its front door, once the photo is whole)
        past.start(LivingRoom.ID);
        return new Session(present, past);
    }

    /** Makes a fresh game each time Play is picked. */
    private static final class NewGames implements Supplier<Session> {
        @Override public Session get() { return newSession(); }
    }

    /** Opens the window (on the Swing thread). */
    private static final class OpenWindow implements Runnable {
        @Override public void run() {
            JFrame frame = new JFrame("TUKTOK");
            GamePanel panel = new GamePanel(new NewGames());
            frame.add(panel);
            frame.pack();
            frame.setResizable(false);
            frame.setLocationRelativeTo(null);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setVisible(true);
            panel.requestFocusInWindow();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new OpenWindow());
    }
}
