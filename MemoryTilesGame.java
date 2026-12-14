import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.Random;

/**
 * MemoryTileGame - A Java Swing GUI Memory Matching Game
 * Built using standard JDK libraries (javax.swing, java.awt, java.util).
 */
public class MemoryTileGame extends JFrame implements ActionListener {

    // --- 2D & 1D Arrays for Game Board and Data ---
    private static final int ROWS = 4;
    private static final int COLS = 4;
    private JButton[][] tileButtons = new JButton[ROWS][COLS];
    private String[][] boardValues = new String[ROWS][COLS];
    private boolean[][] matchedTiles = new boolean[ROWS][COLS];

    // 1D Arrays for symbols, difficulty modes, and score history
    private final String[] SYMBOLS = {"A", "B", "C", "D", "E", "F", "G", "H"};
    private final String[] DIFFICULTY_MODES = {"Easy (12 Lives)", "Normal (8 Lives)", "Hard (5 Lives)"};
    private int[] scoreHistory = new int[5];
    private int gamesPlayed = 0;

    // --- Game State Variables ---
    private int score = 0;
    private int lives = 8;
    private int maxLives = 8;
    private int pairsFound = 0;
    private String currentDifficulty = "Normal (8 Lives)";
    private String playerName = "Player 1";

    // Selected tile tracking
    private int firstRow = -1, firstCol = -1;
    private int secondRow = -1, secondCol = -1;
    private boolean isBusy = false;

    // --- Swing GUI Components ---
    private JLabel statusLabel;
    private JLabel scoreLabel;
    private JLabel livesLabel;
    private JTextField nameField;
    private JComboBox<String> difficultyBox;
    private JButton newGameButton;
    private JButton historyButton;
    private JPanel boardPanel;
    private Timer flipBackTimer;

    public MemoryTileGame() {
        setTitle("Java Memory Tile Game");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(560, 650);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        initTopPanel();
        initBoardPanel();
        initBottomPanel();
        setupFlipTimer();

        applyDifficultySettings(currentDifficulty);
        startNewGame();
    }

    private void initTopPanel() {
        JPanel topContainer = new JPanel(new GridLayout(2, 1, 5, 5));
        topContainer.setBorder(BorderFactory.createEmptyBorder(10, 12, 5, 12));
        topContainer.setBackground(new Color(25, 32, 48));

        // Row 1: Player name & difficulty selector
        JPanel controlRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));
        controlRow.setOpaque(false);

        JLabel namePrompt = new JLabel("Player:");
        namePrompt.setForeground(Color.WHITE);
        nameField = new JTextField("Player 1", 10);

        JLabel diffPrompt = new JLabel("Mode:");
        diffPrompt.setForeground(Color.WHITE);
        difficultyBox = new JComboBox<>(DIFFICULTY_MODES);
        difficultyBox.setSelectedIndex(1);

        difficultyBox.addActionListener(e -> {
            String selected = (String) difficultyBox.getSelectedItem();
            applyDifficultySettings(selected);
            startNewGame();
        });

        controlRow.add(namePrompt);
        controlRow.add(nameField);
        controlRow.add(diffPrompt);
        controlRow.add(difficultyBox);

        // Row 2: Score, Lives, and Status
        JPanel statsRow = new JPanel(new GridLayout(1, 3, 10, 0));
        statsRow.setOpaque(false);

        scoreLabel = new JLabel("Score: 0", SwingConstants.CENTER);
        scoreLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        scoreLabel.setForeground(new Color(102, 217, 239));

        livesLabel = new JLabel("Lives: 8", SwingConstants.CENTER);
        livesLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        livesLabel.setForeground(new Color(249, 38, 114));

        statusLabel = new JLabel("Match all pairs!", SwingConstants.CENTER);
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        statusLabel.setForeground(new Color(166, 226, 46));

        statsRow.add(scoreLabel);
        statsRow.add(livesLabel);
        statsRow.add(statusLabel);

        topContainer.add(controlRow);
        topContainer.add(statsRow);
        add(topContainer, BorderLayout.NORTH);
    }

    private void initBoardPanel() {
        boardPanel = new JPanel(new GridLayout(ROWS, COLS, 10, 10));
        boardPanel.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));
        boardPanel.setBackground(new Color(18, 23, 35));

        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                JButton btn = new JButton("?");
                btn.setFont(new Font("SansSerif", Font.BOLD, 28));
                btn.setFocusPainted(false);
                btn.setBackground(new Color(45, 58, 84));
                btn.setForeground(Color.WHITE);
                btn.setActionCommand(r + "," + c);
                btn.addActionListener(this);

                tileButtons[r][c] = btn;
                boardPanel.add(btn);
            }
        }
        add(boardPanel, BorderLayout.CENTER);
    }

    private void initBottomPanel() {
        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        bottomPanel.setBackground(new Color(25, 32, 48));

        newGameButton = new JButton("Restart / New Game");
        newGameButton.setFont(new Font("SansSerif", Font.BOLD, 14));
        newGameButton.addActionListener(e -> {
            if (validatePlayerName()) {
                startNewGame();
            }
        });

        historyButton = new JButton("Recent Scores");
        historyButton.setFont(new Font("SansSerif", Font.BOLD, 14));
        historyButton.addActionListener(e -> showScoreHistory());

        bottomPanel.add(newGameButton);
        bottomPanel.add(historyButton);
        add(bottomPanel, BorderLayout.SOUTH);
    }

    private void setupFlipTimer() {
        flipBackTimer = new Timer(750, e -> {
            if (firstRow != -1 && firstCol != -1) {
                tileButtons[firstRow][firstCol].setText("?");
                tileButtons[firstRow][firstCol].setBackground(new Color(45, 58, 84));
            }
            if (secondRow != -1 && secondCol != -1) {
                tileButtons[secondRow][secondCol].setText("?");
                tileButtons[secondRow][secondCol].setBackground(new Color(45, 58, 84));
            }

            firstRow = -1;
            firstCol = -1;
            secondRow = -1;
            secondCol = -1;
            isBusy = false;
        });
        flipBackTimer.setRepeats(false);
    }

    private void applyDifficultySettings(String mode) {
        currentDifficulty = mode;
        switch (mode) {
            case "Easy (12 Lives)":
                maxLives = 12;
                break;
            case "Normal (8 Lives)":
                maxLives = 8;
                break;
            case "Hard (5 Lives)":
                maxLives = 5;
                break;
            default:
                maxLives = 8;
                break;
        }
    }

    private boolean validatePlayerName() {
        String input = nameField.getText().trim();
        if (input.isEmpty()) {
            JOptionPane.showMessageDialog(
                this,
                "Player name cannot be blank! Resetting to 'Player 1'.",
                "Input Validation",
                JOptionPane.WARNING_MESSAGE
            );
            nameField.setText("Player 1");
            playerName = "Player 1";
            return false;
        } else if (input.length() > 15) {
            JOptionPane.showMessageDialog(
                this,
                "Name is too long (max 15 characters).",
                "Input Validation",
                JOptionPane.WARNING_MESSAGE
            );
            return false;
        } else {
            playerName = input;
            return true;
        }
    }

    private void startNewGame() {
        if (flipBackTimer != null && flipBackTimer.isRunning()) {
            flipBackTimer.stop();
        }

        String trimmedName = nameField.getText().trim();
        if (!trimmedName.isEmpty() && trimmedName.length() <= 15) {
            playerName = trimmedName;
        }

        score = 0;
        lives = maxLives;
        pairsFound = 0;
        firstRow = -1;
        firstCol = -1;
        secondRow = -1;
        secondCol = -1;
        isBusy = false;

        // Build 1D pool of 16 symbols (8 matching pairs)
        String[] cardPool = new String[ROWS * COLS];
        int index = 0;
        for (int i = 0; i < SYMBOLS.length; i++) {
            cardPool[index++] = SYMBOLS[i];
            cardPool[index++] = SYMBOLS[i];
        }

        // Shuffle using Fisher-Yates with a while loop
        Random rand = new Random();
        int i = cardPool.length - 1;
        while (i > 0) {
            int j = rand.nextInt(i + 1);
            String temp = cardPool[i];
            cardPool[i] = cardPool[j];
            cardPool[j] = temp;
            i--;
        }

        // Fill 2D board and reset buttons using nested for loops
        int poolIdx = 0;
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                boardValues[r][c] = cardPool[poolIdx++];
                matchedTiles[r][c] = false;
                tileButtons[r][c].setText("?");
                tileButtons[r][c].setEnabled(true);
                tileButtons[r][c].setBackground(new Color(45, 58, 84));
            }
        }

        updateLabels("Find all 8 matching pairs!");
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (isBusy) return;

        String[] coords = e.getActionCommand().split(",");
        int r = Integer.parseInt(coords[0]);
        int c = Integer.parseInt(coords[1]);

        if (matchedTiles[r][c] || (r == firstRow && c == firstCol)) {
            return;
        }

        tileButtons[r][c].setText(boardValues[r][c]);
        tileButtons[r][c].setBackground(new Color(70, 130, 180));

        if (firstRow == -1) {
            firstRow = r;
            firstCol = c;
            updateLabels("Pick a second tile...");
        } else {
            secondRow = r;
            secondCol = c;
            evaluateTurn();
        }
    }

    private void evaluateTurn() {
        String firstVal = boardValues[firstRow][firstCol];
        String secondVal = boardValues[secondRow][secondCol];

        if (firstVal.equals(secondVal)) {
            matchedTiles[firstRow][firstCol] = true;
            matchedTiles[secondRow][secondCol] = true;

            tileButtons[firstRow][firstCol].setBackground(new Color(46, 139, 87));
            tileButtons[secondRow][secondCol].setBackground(new Color(46, 139, 87));

            score += 100;
            pairsFound++;
            firstRow = -1;
            firstCol = -1;
            secondRow = -1;
            secondCol = -1;

            if (pairsFound == SYMBOLS.length) {
                score += lives * 25;
                updateLabels("YOU WIN! Final Score: " + score);
                recordScore(score);
                disableAllTiles();
                JOptionPane.showMessageDialog(
                    this,
                    "Congratulations " + playerName + "!\nYou matched all pairs!\nFinal Score: " + score,
                    "Victory",
                    JOptionPane.INFORMATION_MESSAGE
                );
            } else {
                updateLabels("Match! +100 pts");
            }
        } else {
            lives--;
            score = Math.max(0, score - 10);

            if (lives <= 0) {
                updateLabels("GAME OVER! Out of lives.");
                recordScore(score);
                revealAllTiles();
                JOptionPane.showMessageDialog(
                    this,
                    "Game Over, " + playerName + "!\nYou ran out of lives.\nFinal Score: " + score,
                    "Defeat",
                    JOptionPane.ERROR_MESSAGE
                );
            } else {
                updateLabels("No match! -1 Life");
                isBusy = true;
                flipBackTimer.start();
            }
        }
    }

    private void recordScore(int finalScore) {
        scoreHistory[gamesPlayed % scoreHistory.length] = finalScore;
        gamesPlayed++;
    }

    private void showScoreHistory() {
        if (gamesPlayed == 0) {
            JOptionPane.showMessageDialog(this, "No completed games yet!", "Score History", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        StringBuilder sb = new StringBuilder("Recent Completed Game Scores (" + playerName + "):\n\n");
        int count = Math.min(gamesPlayed, scoreHistory.length);
        int idx = 0;
        do {
            sb.append("Game ").append(idx + 1).append(": ").append(scoreHistory[idx]).append(" pts\n");
            idx++;
        } while (idx < count);

        JOptionPane.showMessageDialog(this, sb.toString(), "Score History", JOptionPane.INFORMATION_MESSAGE);
    }

    private void disableAllTiles() {
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                tileButtons[r][c].setEnabled(false);
            }
        }
    }

    private void revealAllTiles() {
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                tileButtons[r][c].setText(boardValues[r][c]);
                tileButtons[r][c].setEnabled(false);
            }
        }
    }

    private void updateLabels(String statusMsg) {
        scoreLabel.setText("Score: " + score);
        livesLabel.setText("Lives: " + lives);
        statusLabel.setText(statusMsg);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            MemoryTileGame game = new MemoryTileGame();
            game.setVisible(true);
        });
    }
}
