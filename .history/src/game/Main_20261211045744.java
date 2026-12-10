package game;

import game.engine.Display;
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
import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;

public class Main {
    
    private static Path applicationRoot() {
        try {
            Path location = Paths.get(
                Main.class.getProtectionDomain()
                    .getCodeSource()
                    .getLocation()
                    .toURI()
            );

            // If running from a JAR, start beside the JAR.
            if (location.toString().toLowerCase().endsWith(".jar")) {
                location = location.getParent();
            }

            // Search the current directory and its parents.
            Path current = location;

            while (current != null) {
                Path resourceFolder = current.resolve("res");

                if (java.nio.file.Files.isDirectory(resourceFolder)
                        && java.nio.file.Files.isDirectory(
                            resourceFolder.resolve("images/present"))) {

                    System.out.println(
                        "RESOURCE ROOT FOUND: " + resourceFolder
                    );

                    return current;
                }

                current = current.getParent();
            }

            // Fallback to the terminal's working directory.
            Path fallback = Paths.get("").toAbsolutePath();

            System.out.println("RESOURCE ROOT FALLBACK: " + fallback);

            return fallback;

        } catch (Exception e) {
            e.printStackTrace();
            return Paths.get("").toAbsolutePath();
        }
    }


    private static void configureApplicationPaths() {
        Path root = applicationRoot();
        Path res = root.resolve("res");
        System.setProperty("resource.root", res.toString());
        System.setProperty("script.file", res.resolve("script/script.txt").toString());
        System.setProperty("sound.root", res.resolve("sound").toString() + File.separator);
        System.setProperty("save.dir", root.resolve("save").toString());
    }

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
            frame.setResizable(true);                             // it can be maximized: the picture grows to fill it
            frame.setLocationRelativeTo(null);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setVisible(true);
            panel.requestFocusInWindow();
            Display.attach(frame, panel);                         // full screen, if it was left that way
        }
    }

    public static void main(String[] args) {
        configureApplicationPaths();
        SwingUtilities.invokeLater(new OpenWindow());
    }
}
