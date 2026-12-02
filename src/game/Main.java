package game;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        // the PRESENT: only the living room (every door is locked). The game starts here.
        World present = new World();
        present.addRoom(new PresentLivingRoom());
        present.start(PresentLivingRoom.ID);

        // the PAST: the whole house as it was (the memory, with the puzzles). The prologue brings the player here.
        World past = new World();
        past.addRoom(new LivingRoom());   // the hub
        past.addRoom(new Bathroom());
        past.addRoom(new Kitchen());
        past.addRoom(new FathersOffice());
        past.addRoom(new MCBedroom());
        past.addRoom(new MemoryRoom());   // the hidden room (after the shadow chase); no door leads there on the map
        past.addRoom(new TangledRoom());  // the boss room (through the door that appears in the hidden room)
        past.start(LivingRoom.ID);

        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Haunted House");
            GamePanel panel = new GamePanel(present, past);
            frame.add(panel);
            frame.pack();
            frame.setResizable(false);
            frame.setLocationRelativeTo(null);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setVisible(true);
            panel.requestFocusInWindow();
        });
    }
}
