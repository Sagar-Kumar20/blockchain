package blockchain.supplychain.ui;

import blockchain.supplychain.blockchain.ParallelMiner;
import java.awt.Font;
import javax.swing.JLabel;
import javax.swing.Timer;

/**
 * Shows live mining progress ("Mining block... 41,233 hashes tried").
 * A Swing Timer fires every 120 ms ON THE UI THREAD and reads the
 * thread-safe LongAdder counter that the miner threads keep increasing.
 */
public class MiningStatusLabel extends JLabel {

    private final Timer timer;

    public MiningStatusLabel() {
        setFont(UITheme.font(Font.BOLD, 13));
        setForeground(UITheme.PURPLE);
        timer = new Timer(120, e -> setText(String.format("Mining block (proof-of-work, difficulty %d)...  %,d hashes tried",
                ParallelMiner.DIFFICULTY, ParallelMiner.LIVE_ATTEMPTS.sum())));
    }

    public void start() {
        setForeground(UITheme.PURPLE);
        setText("Preparing block...");
        timer.start();
    }

    public void stop(String message) {
        timer.stop();
        setForeground(UITheme.SUCCESS);
        setText(message);
    }

    public void stopWithError() {
        timer.stop();
        setText("");
    }
}
