package tuktok.puzzle;

import tuktok.core.Fx;
import tuktok.core.Input;

import java.awt.Color;
import java.awt.Graphics2D;

/** Enter a four-digit code. */
public class CodePuzzle extends Puzzle {
    private final String answer, prompt;
    private final int[] digits;
    private int cursor;

    public CodePuzzle(String title, String prompt, String answer) {
        super(title, tuktok.core.Text.get("puz.code.help"));
        this.prompt = prompt; this.answer = answer; this.digits = new int[answer.length()];
    }
    @Override protected void step(double dt, Input in) {
        if (in.tapLeft()) cursor = (cursor + digits.length - 1) % digits.length;
        if (in.tapRight()) cursor = (cursor + 1) % digits.length;
        if (in.tapUp()) digits[cursor] = (digits[cursor] + 1) % 10;
        if (in.tapDown()) digits[cursor] = (digits[cursor] + 9) % 10;
        if (in.tapAct()) {
            StringBuilder sb = new StringBuilder();
            for (int d : digits) sb.append(d);
            if (sb.toString().equals(answer)) win(); else fail(tuktok.core.Text.get("puz.code.wrong"));
        }
    }
    @Override protected void body(Graphics2D g) {
        Fx.textC(g, prompt, 160, 52, new Color(0x80ff9a));
        int w = 30, gap = 8, x0 = 160 - (digits.length * w + (digits.length - 1) * gap) / 2;
        for (int i = 0; i < digits.length; i++) {
            int x = x0 + i * (w + gap), y = 70;
            g.setColor(new Color(0x0c2418)); g.fillRect(x, y, w, 40);
            g.setColor(i == cursor ? Fx.GOLD : new Color(0x2a6a48)); g.drawRect(x, y, w - 1, 39);
            g.setFont(Fx.BIG);
            Fx.textC(g, String.valueOf(digits[i]), x + w / 2.0, y + 29, new Color(0x80ff9a));
            g.setFont(Fx.SMALL);
        }
    }
}
