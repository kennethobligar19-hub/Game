package game;

import game.engine.GameFlow;
import game.engine.GamePanel;
import game.engine.Session;
import game.rooms.Bathroom;
import game.rooms.FathersOffice;
import game.rooms.Kitchen;
import game.rooms.LivingRoom;
import game.rooms.MCBedroom;
import game.world.World;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

public class Main {
    /** The house: the living room is the hub, the other four rooms open off it. */
    static World newHouse() {
        World house = new World();
        house.addRoom(new LivingRoom());   // the hub
        house.addRoom(new Bathroom());
        house.addRoom(new Kitchen());
        house.addRoom(new FathersOffice());
        house.addRoom(new MCBedroom());
        house.start(LivingRoom.ID);
        return house;
    }

    /** A new game: the house with the story told over it. */
    public static Session newGame() {
        Session s = new Session(newHouse());
        s.tellStory();
        return s;
    }

    /** Opens the window (on the Swing thread). */
    private static final class OpenWindow implements Runnable {
        @Override public void run() {
            JFrame frame = new JFrame("TUKTOK");
            GamePanel panel = new GamePanel(new GameFlow());      // the main menu comes first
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
