import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.List;

/**
 * Word Chain - a simple local game with a Swing GUI.
 *
 * Rules:
 *  - You and the computer take turns saying English words.
 *  - Each word must start with the last letter of the previous word.
 *  - Words must be real English words (checked against words.txt) and never repeated.
 *  - You have 3 lives. An invalid word costs a life.
 *  - The computer loses if it has no word left to play.
 *
 * Needs words.txt (one lowercase word per line) in the folder you run it from.
 */
public class WordChain extends JFrame {

    /** Words the computer knows. Kept small and familiar so the computer can be beaten. */
    private static final String[] COMPUTER_WORDS = {
        "apple", "anchor", "arrow", "artist", "autumn", "avocado", "atlas", "angel",
        "banana", "basket", "bridge", "button", "butterfly", "blanket", "breeze", "bottle",
        "candle", "castle", "cherry", "circle", "cloud", "copper", "crystal", "camera",
        "dragon", "desert", "diamond", "dolphin", "drum", "doctor", "dream", "dinner",
        "eagle", "earth", "echo", "elephant", "engine", "emerald", "envelope", "evening",
        "falcon", "feather", "forest", "fountain", "frost", "garden", "giant", "glacier",
        "guitar", "galaxy", "harbor", "hammer", "honey", "horizon", "island", "igloo",
        "ink", "iron", "ivory", "jacket", "jungle", "jelly", "journey", "kettle", "kitten",
        "koala", "kingdom", "ladder", "lemon", "lantern", "lizard", "meadow", "mirror",
        "monkey", "mountain", "nectar", "needle", "night", "noodle", "ocean", "orange",
        "orbit", "owl", "oyster", "palace", "pepper", "pillow", "planet", "pumpkin",
        "quartz", "queen", "quiet", "quilt", "rabbit", "river", "rocket", "rainbow",
        "saddle", "shadow", "silver", "spider", "storm", "sunset", "tiger", "tunnel",
        "thunder", "tomato", "umbrella", "unicorn", "universe", "valley", "velvet",
        "violin", "volcano", "wagon", "window", "winter", "whale", "xylophone", "yacht",
        "yellow", "yogurt", "zebra", "zero", "zipper", "lion", "nest", "trumpet",
        "elbow", "wolf", "ruby", "yarn", "kite", "eel", "lake", "tree", "egg", "goat",
        "hat", "net", "ten", "road", "dog", "gate", "ear", "rose", "sheep", "pearl",
        "lamp", "pond", "drink", "knight", "tower", "rain", "nut", "tea", "art",
        "table", "train", "ticket", "turtle", "teacher", "elk", "enemy", "energy",
        "engineer", "error", "rice", "rope", "radio", "ribbon", "record", "number",
        "nose", "north", "nurse", "door", "duck", "dance", "yard", "year", "youth"
    };

    private static final int START_LIVES = 3;
    private static final int COMPUTER_DELAY_MS = 700;

    private static final Color BG = new Color(0xF4F1EA);
    private static final Color INK = new Color(0x2B2B2B);
    private static final Color YOU = new Color(0x1F6FB2);
    private static final Color CPU = new Color(0x8A4FB0);
    private static final Color BAD = new Color(0xC0392B);
    private static final Color GOOD = new Color(0x2E8B57);

    private final Set<String> dictionary;
    private final List<String> computerWords;
    private final Set<String> used = new HashSet<>();
    private final Random random = new Random();

    private String current;
    private int lives;
    private int score;
    private boolean gameOver;

    private final DefaultListModel<String> chainModel = new DefaultListModel<>();
    private final JList<String> chainList = new JList<>(chainModel);
    private final JLabel nextLetter = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel livesLabel = new JLabel();
    private final JLabel scoreLabel = new JLabel();
    private final JLabel status = new JLabel(" ", SwingConstants.CENTER);
    private final JTextField input = new JTextField();
    private final JButton playButton = new JButton("Play");
    private final JButton hintButton = new JButton("Hint");
    private final JButton newGameButton = new JButton("New game");

    WordChain(Set<String> dictionary) {
        super("Word Chain");
        this.dictionary = dictionary;
        this.computerWords = new ArrayList<>();
        for (String w : COMPUTER_WORDS) {
            if (dictionary.contains(w)) computerWords.add(w);
        }
        buildUi();
        newGame();
    }

    public static void main(String[] args) {
        Set<String> dictionary;
        try {
            dictionary = loadDictionary(Path.of(args.length > 0 ? args[0] : "words.txt"));
        } catch (IOException e) {
            JOptionPane.showMessageDialog(null,
                    "Couldn't read the word list:\n" + e.getMessage()
                            + "\n\nPut words.txt (one word per line) in the folder you run the game from.",
                    "Word Chain", JOptionPane.ERROR_MESSAGE);
            return;
        }
        SwingUtilities.invokeLater(() -> new WordChain(dictionary).setVisible(true));
    }

    private static Set<String> loadDictionary(Path file) throws IOException {
        Set<String> words = new HashSet<>();
        for (String line : Files.readAllLines(file)) {
            String w = line.trim().toLowerCase();
            if (w.matches("[a-z]{2,}")) words.add(w);
        }
        if (words.isEmpty()) throw new IOException(file + " has no words in it.");
        return words;
    }

    // ---------------------------------------------------------------- UI

    private void buildUi() {
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(BG);
        root.setBorder(new EmptyBorder(16, 20, 16, 20));
        setContentPane(root);

        // Top: title + lives/score
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel title = new JLabel("WORD CHAIN");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 26));
        title.setForeground(INK);
        JPanel stats = new JPanel(new GridLayout(2, 1));
        stats.setOpaque(false);
        livesLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 18));
        livesLabel.setForeground(BAD);
        livesLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        scoreLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        scoreLabel.setForeground(INK);
        scoreLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        stats.add(livesLabel);
        stats.add(scoreLabel);
        top.add(title, BorderLayout.WEST);
        top.add(stats, BorderLayout.EAST);
        root.add(top, BorderLayout.NORTH);

        // Center: the chain so far
        chainList.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 16));
        chainList.setCellRenderer(new ChainRenderer());
        chainList.setFocusable(false);
        JScrollPane scroll = new JScrollPane(chainList);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(0xD6D0C4)));
        root.add(scroll, BorderLayout.CENTER);

        // Bottom: next letter, input row, status
        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.setOpaque(false);

        nextLetter.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 20));
        nextLetter.setForeground(INK);
        bottom.add(nextLetter, BorderLayout.NORTH);

        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        input.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 18));
        row.add(input, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new GridLayout(1, 3, 6, 0));
        buttons.setOpaque(false);
        buttons.add(playButton);
        buttons.add(hintButton);
        buttons.add(newGameButton);
        row.add(buttons, BorderLayout.EAST);
        bottom.add(row, BorderLayout.CENTER);

        status.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
        bottom.add(status, BorderLayout.SOUTH);
        root.add(bottom, BorderLayout.SOUTH);

        playButton.addActionListener(e -> submit());
        input.addActionListener(e -> submit());
        hintButton.addActionListener(e -> hint());
        newGameButton.addActionListener(e -> newGame());

        setSize(560, 520);
        setMinimumSize(new Dimension(460, 400));
        setLocationRelativeTo(null);
    }

    /** Colors each chain entry by who played it. Entries are stored as "You: word" / "CPU: word". */
    private static class ChainRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean selected, boolean focus) {
            super.getListCellRendererComponent(list, value, index, false, false);
            String text = value.toString();
            setForeground(text.startsWith("You") ? YOU : CPU);
            setBorder(new EmptyBorder(3, 10, 3, 10));
            return this;
        }
    }

    // ---------------------------------------------------------------- game logic

    private void newGame() {
        used.clear();
        chainModel.clear();
        lives = START_LIVES;
        score = 0;
        gameOver = false;
        setInputEnabled(true);
        current = randomComputerWord(null);
        addWord("CPU", current);
        showStatus("Your turn - type a word and press Enter.", INK);
        refresh();
        input.requestFocusInWindow();
    }

    private void submit() {
        if (gameOver) return;
        String word = input.getText().trim().toLowerCase();
        if (word.isEmpty()) return;
        input.setText("");

        String error = validate(word, lastLetter(current));
        if (error != null) {
            lives--;
            refresh();
            if (lives == 0) {
                endGame("Out of lives! " + error + " The computer wins.", BAD);
            } else {
                showStatus(error + " You lose a life.", BAD);
            }
            return;
        }

        addWord("You", word);
        score++;
        current = word;
        refresh();
        showStatus("Nice! The computer is thinking...", GOOD);
        setInputEnabled(false);

        javax.swing.Timer timer = new javax.swing.Timer(COMPUTER_DELAY_MS, e -> computerTurn());
        timer.setRepeats(false);
        timer.start();
    }

    private void computerTurn() {
        String reply = randomComputerWord(lastLetter(current));
        if (reply == null) {
            endGame("The computer can't think of a word. You win!", GOOD);
            return;
        }
        addWord("CPU", reply);
        current = reply;
        setInputEnabled(true);
        showStatus("Your turn.", INK);
        refresh();
        input.requestFocusInWindow();
    }

    /** Returns an error message, or null if the word is valid. */
    private String validate(String word, char need) {
        if (!word.matches("[a-z]+")) return "Letters only, please.";
        if (word.charAt(0) != need) return "\"" + word + "\" doesn't start with " + upper(need) + ".";
        if (word.length() < 2) return "Words need at least 2 letters.";
        if (used.contains(word)) return "\"" + word + "\" was already used.";
        if (!dictionary.contains(word)) return "\"" + word + "\" isn't an English word.";
        return null;
    }

    private void hint() {
        if (gameOver) return;
        char need = lastLetter(current);
        // Prefer a familiar word; fall back to the full dictionary.
        String hint = randomComputerWord(need);
        if (hint == null) {
            for (String w : dictionary) {
                if (w.charAt(0) == need && !used.contains(w)) { hint = w; break; }
            }
        }
        showStatus(hint == null ? "No hint available."
                : "Hint: try a word starting with \"" + hint.substring(0, Math.min(3, hint.length())) + "\"", INK);
        input.requestFocusInWindow();
    }

    private void endGame(String message, Color color) {
        gameOver = true;
        setInputEnabled(false);
        nextLetter.setText("Game over - you played " + score + " word" + (score == 1 ? "" : "s"));
        showStatus(message + "  Press New game to play again.", color);
        newGameButton.requestFocusInWindow();
    }

    private void addWord(String who, String word) {
        used.add(word);
        chainModel.addElement(String.format("%-4s %s", who + ":", word.toUpperCase()));
        chainList.ensureIndexIsVisible(chainModel.size() - 1);
    }

    /** A random unused computer word starting with {@code start}, or any if start is null. */
    private String randomComputerWord(Character start) {
        List<String> options = new ArrayList<>();
        for (String w : computerWords) {
            if (!used.contains(w) && (start == null || w.charAt(0) == start)) options.add(w);
        }
        return options.isEmpty() ? null : options.get(random.nextInt(options.size()));
    }

    private void refresh() {
        livesLabel.setText("❤ ".repeat(lives) + "♡ ".repeat(START_LIVES - lives));
        scoreLabel.setText("Words: " + score);
        if (!gameOver) nextLetter.setText("Next word starts with:  " + upper(lastLetter(current)));
    }

    private void setInputEnabled(boolean on) {
        input.setEnabled(on);
        playButton.setEnabled(on);
        hintButton.setEnabled(on);
    }

    private void showStatus(String text, Color color) {
        status.setText(text);
        status.setForeground(color);
    }

    private static char lastLetter(String word) {
        return word.charAt(word.length() - 1);
    }

    private static char upper(char c) {
        return Character.toUpperCase(c);
    }
}
