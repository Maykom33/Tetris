import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.sound.sampled.*;
import java.io.*;

public class Main extends JFrame {

    // Constantes do jogo
    private final int BOARD_WIDTH = 10;
    private final int BOARD_HEIGHT = 20;
    private final int BLOCK_SIZE = 30;

    // Variáveis do jogo
    private javax.swing.Timer timer;
    private boolean isFallingFinished = false;
    private boolean isStarted = false;
    private boolean isPaused = false;
    private int numLinesRemoved = 0;
    private int currentX = 0;
    private int currentY = 0;
    private JLabel statusbar;
    private Shape currentPiece;
    private Tetrominoes[] board;

    // Lista para pontuações (em memória)
    private java.util.List<Score> highScores = new ArrayList<>();
    private boolean useDatabase = false;

    // Sistema de áudio
    private Clip backgroundMusic;
    private boolean musicEnabled = true;
    private JButton musicButton;

    // Cores modernas
    private final Color BACKGROUND_COLOR = new Color(25, 25, 50);
    private final Color PANEL_COLOR = new Color(40, 40, 70);
    private final Color ACCENT_COLOR = new Color(0, 200, 255);
    private final Color TEXT_COLOR = new Color(240, 240, 255);

    // Gradientes para as peças
    private final GradientPaint[] BLOCK_GRADIENTS = {
            new GradientPaint(0, 0, new Color(255, 50, 50), 0, BLOCK_SIZE, new Color(200, 0, 0)),     // ZShape
            new GradientPaint(0, 0, new Color(50, 255, 50), 0, BLOCK_SIZE, new Color(0, 180, 0)),     // SShape
            new GradientPaint(0, 0, new Color(50, 255, 255), 0, BLOCK_SIZE, new Color(0, 180, 180)),  // LineShape
            new GradientPaint(0, 0, new Color(255, 50, 255), 0, BLOCK_SIZE, new Color(180, 0, 180)),  // TShape
            new GradientPaint(0, 0, new Color(255, 255, 50), 0, BLOCK_SIZE, new Color(220, 180, 0)),  // SquareShape
            new GradientPaint(0, 0, new Color(255, 150, 50), 0, BLOCK_SIZE, new Color(220, 100, 0)),  // LShape
            new GradientPaint(0, 0, new Color(50, 100, 255), 0, BLOCK_SIZE, new Color(0, 50, 200))    // MirroredLShape
    };

    // Enum para os tipos de peças
    public enum Tetrominoes {
        NoShape, ZShape, SShape, LineShape, TShape, SquareShape, LShape, MirroredLShape
    }

    public Main() {
        initUI();
        setupDatabase();
        setupAudio();
    }

    private void setupAudio() {
        try {
            loadBackgroundMusic();
        } catch (Exception e) {
            System.out.println(" Áudio não disponível: " + e.getMessage());
            musicEnabled = false;
        }
    }

    private void createSimpleMusic() {
        try {
            AudioFormat format = new AudioFormat(44100, 8, 1, true, true);
            DataLine.Info info = new DataLine.Info(Clip.class, format);
            backgroundMusic = (Clip) AudioSystem.getLine(info);

            byte[] buffer = new byte[44100];
            for (int i = 0; i < buffer.length; i++) {
                double angle = i / (44100.0 / 440) * 2.0 * Math.PI;
                buffer[i] = (byte) (Math.sin(angle) * 127.0);
            }

            ByteArrayInputStream bais = new ByteArrayInputStream(buffer);
            AudioInputStream audioInput = new AudioInputStream(bais, format, buffer.length);
            backgroundMusic.open(audioInput);
            backgroundMusic.loop(Clip.LOOP_CONTINUOUSLY);

        } catch (Exception e) {
            System.out.println(" Não foi possível criar música: " + e.getMessage());
            musicEnabled = false;
        }
    }

    private void loadBackgroundMusic() {
        try {
            File musicFile = new File("tetris_theme.wav");
            if (musicFile.exists()) {
                AudioInputStream audioInput = AudioSystem.getAudioInputStream(musicFile);
                backgroundMusic = AudioSystem.getClip();
                backgroundMusic.open(audioInput);
                backgroundMusic.loop(Clip.LOOP_CONTINUOUSLY);
            } else {
                createSimpleMusic();
            }
        } catch (Exception e) {
            createSimpleMusic();
        }
    }

    private void toggleMusic() {
        if (!musicEnabled) return;

        if (backgroundMusic.isRunning()) {
            backgroundMusic.stop();
            musicButton.setText(" Som");
            musicButton.setBackground(new Color(200, 80, 80));
        } else {
            backgroundMusic.start();
            backgroundMusic.loop(Clip.LOOP_CONTINUOUSLY);
            musicButton.setText(" Som");
            musicButton.setBackground(new Color(80, 200, 80));
        }
    }

    private void playSoundEffect(int type) {
        if (!musicEnabled) return;

        try {
            AudioFormat format = new AudioFormat(44100, 8, 1, true, true);
            DataLine.Info info = new DataLine.Info(Clip.class, format);
            Clip clip = (Clip) AudioSystem.getLine(info);

            byte[] buffer;
            switch (type) {
                case 1: // Rotação
                    buffer = generateBeep(600, 100);
                    break;
                case 2: // Movimento
                    buffer = generateBeep(300, 50);
                    break;
                case 3: // Linha completa
                    buffer = generateBeep(800, 200);
                    break;
                case 4: // Game Over
                    buffer = generateGameOverSound();
                    break;
                default:
                    buffer = generateBeep(400, 100);
            }

            ByteArrayInputStream bais = new ByteArrayInputStream(buffer);
            AudioInputStream audioInput = new AudioInputStream(bais, format, buffer.length);
            clip.open(audioInput);
            clip.start();

        } catch (Exception e) {
            // Ignora erros de efeitos sonoros
        }
    }

    private byte[] generateBeep(int frequency, int durationMs) {
        int sampleRate = 44100;
        int length = sampleRate * durationMs / 1000;
        byte[] buffer = new byte[length];

        for (int i = 0; i < length; i++) {
            double angle = i / (sampleRate / (double) frequency) * 2.0 * Math.PI;
            buffer[i] = (byte) (Math.sin(angle) * 127.0);
        }

        return buffer;
    }

    private byte[] generateGameOverSound() {
        int sampleRate = 44100;
        int durationMs = 500;
        int length = sampleRate * durationMs / 1000;
        byte[] buffer = new byte[length];

        for (int i = 0; i < length; i++) {
            double freq = 800 - (i / (double) length) * 600;
            double angle = i / (sampleRate / freq) * 2.0 * Math.PI;
            buffer[i] = (byte) (Math.sin(angle) * 127.0 * (1.0 - i / (double) length));
        }

        return buffer;
    }

    private void initUI() {
        // Configuração do frame principal
        setTitle("🎵 Tetris Ultimate 🎮");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);
        getContentPane().setBackground(BACKGROUND_COLOR);

        // Painel principal com borda e sombra
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(BACKGROUND_COLOR);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Header com título estilizado
        JLabel titleLabel = new JLabel("TETRIS", JLabel.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 28));
        titleLabel.setForeground(ACCENT_COLOR);
        titleLabel.setBorder(BorderFactory.createEmptyBorder(10, 0, 20, 0));
        mainPanel.add(titleLabel, BorderLayout.NORTH);

        // Painel do tabuleiro
        Board boardPanel = new Board();
        boardPanel.setFocusable(true);

        // Painel lateral para informações
        JPanel sidePanel = createSidePanel();

        // Painel central
        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.setBackground(PANEL_COLOR);
        centerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ACCENT_COLOR, 2),
                BorderFactory.createEmptyBorder(5, 5, 5, 5)
        ));
        centerPanel.add(boardPanel, BorderLayout.CENTER);

        // Layout principal
        mainPanel.add(centerPanel, BorderLayout.CENTER);
        mainPanel.add(sidePanel, BorderLayout.EAST);

        add(mainPanel);
        pack();
        setLocationRelativeTo(null);
    }

    private JPanel createSidePanel() {
        JPanel sidePanel = new JPanel();
        sidePanel.setLayout(new BoxLayout(sidePanel, BoxLayout.Y_AXIS));
        sidePanel.setBackground(PANEL_COLOR);
        sidePanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(ACCENT_COLOR, 2),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));
        sidePanel.setPreferredSize(new Dimension(200, BOARD_HEIGHT * BLOCK_SIZE));

        // Status bar melhorada
        statusbar = new JLabel("<html><div style='text-align: center;'>"
                + "🎯 PONTUAÇÃO<br><span style='font-size: 24px; color: #00FF88;'>0</span></div></html>");
        statusbar.setFont(new Font("Arial", Font.BOLD, 14));
        statusbar.setForeground(TEXT_COLOR);
        statusbar.setAlignmentX(CENTER_ALIGNMENT);

        // Botões estilizados
        musicButton = createStyledButton(" SOM LIGADO", new Color(80, 200, 80));
        musicButton.addActionListener(e -> toggleMusic());

        JButton restartButton = createStyledButton(" REINICIAR", new Color(255, 200, 50));
        restartButton.addActionListener(e -> start());

        JButton scoresButton = createStyledButton(" RANKING", new Color(200, 100, 255));
        scoresButton.addActionListener(e -> showHighScores());

        JButton pauseButton = createStyledButton(" PAUSAR", new Color(255, 150, 50));
        pauseButton.addActionListener(e -> pause());

        // Controles
        JPanel controlsPanel = new JPanel();
        controlsPanel.setLayout(new BoxLayout(controlsPanel, BoxLayout.Y_AXIS));
        controlsPanel.setBackground(PANEL_COLOR);
        controlsPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(ACCENT_COLOR), "🎮 CONTROLES"
        ));

        String[] controls = {
                "← → : Mover",
                "↑ ↓ : Rotacionar",
                "Espaço : Cair",
                "P : Pausar",
                "M : Música",
                "R : Reiniciar",
                "H : Ranking"
        };

        for (String control : controls) {
            JLabel label = new JLabel(control);
            label.setFont(new Font("Arial", Font.PLAIN, 12));
            label.setForeground(TEXT_COLOR);
            label.setAlignmentX(LEFT_ALIGNMENT);
            controlsPanel.add(label);
        }

        // Adiciona componentes ao painel lateral
        sidePanel.add(statusbar);
        sidePanel.add(Box.createRigidArea(new Dimension(0, 20)));
        sidePanel.add(musicButton);
        sidePanel.add(Box.createRigidArea(new Dimension(0, 10)));
        sidePanel.add(restartButton);
        sidePanel.add(Box.createRigidArea(new Dimension(0, 10)));
        sidePanel.add(scoresButton);
        sidePanel.add(Box.createRigidArea(new Dimension(0, 10)));
        sidePanel.add(pauseButton);
        sidePanel.add(Box.createRigidArea(new Dimension(0, 20)));
        sidePanel.add(controlsPanel);

        return sidePanel;
    }

    private JButton createStyledButton(String text, Color color) {
        JButton button = new JButton(text);
        button.setFont(new Font("Arial", Font.BOLD, 12));
        button.setBackground(color);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(color.darker(), 2),
                BorderFactory.createEmptyBorder(8, 15, 8, 15)
        ));
        button.setAlignmentX(CENTER_ALIGNMENT);
        button.setMaximumSize(new Dimension(180, 40));

        // Efeito hover
        button.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                button.setBackground(color.brighter());
            }

            @Override
            public void mouseExited(MouseEvent e) {
                button.setBackground(color);
            }
        });

        return button;
    }

    JLabel getStatusBar() {
        return statusbar;
    }

    Tetrominoes shapeAt(int x, int y) {
        return board[(y * BOARD_WIDTH) + x];
    }

    void start() {
        if (isPaused) return;

        isStarted = true;
        isFallingFinished = false;
        numLinesRemoved = 0;
        updateStatusBar();

        board = new Tetrominoes[BOARD_WIDTH * BOARD_HEIGHT];
        for (int i = 0; i < BOARD_WIDTH * BOARD_HEIGHT; i++) {
            board[i] = Tetrominoes.NoShape;
        }

        newPiece();
        timer = new javax.swing.Timer(400, new GameCycle());
        timer.start();

        if (musicEnabled && backgroundMusic != null && !backgroundMusic.isRunning()) {
            backgroundMusic.start();
        }
    }

    private void updateStatusBar() {
        statusbar.setText("<html><div style='text-align: center;'>"
                + "🎯 PONTUAÇÃO<br><span style='font-size: 24px; color: #00FF88;'>"
                + numLinesRemoved + "</span></div></html>");
    }

    void pause() {
        if (!isStarted) return;

        isPaused = !isPaused;
        if (isPaused) {
            timer.stop();
            if (musicEnabled && backgroundMusic != null && backgroundMusic.isRunning()) {
                backgroundMusic.stop();
            }
        } else {
            timer.start();
            if (musicEnabled && backgroundMusic != null && !backgroundMusic.isRunning()) {
                backgroundMusic.start();
            }
        }
        repaint();
    }

    private void newPiece() {
        currentPiece = new Shape();
        currentPiece.setRandomShape();
        currentX = BOARD_WIDTH / 2;
        currentY = BOARD_HEIGHT - 1 + currentPiece.minY();

        if (!tryMove(currentPiece, currentX, currentY - 1)) {
            currentPiece.setShape(Tetrominoes.NoShape);
            timer.stop();
            isStarted = false;
            playSoundEffect(4);
            gameOver();
        }
    }

    private void oneLineDown() {
        if (!tryMove(currentPiece, currentX, currentY - 1)) {
            pieceDropped();
        }
    }

    private void pieceDropped() {
        for (int i = 0; i < 4; i++) {
            int x = currentX + currentPiece.x(i);
            int y = currentY - currentPiece.y(i);
            if (y >= 0 && y < BOARD_HEIGHT && x >= 0 && x < BOARD_WIDTH) {
                board[(y * BOARD_WIDTH) + x] = currentPiece.getShape();
            }
        }

        removeFullLines();

        if (!isFallingFinished) {
            newPiece();
        }
    }

    private void removeFullLines() {
        int numFullLines = 0;

        for (int i = BOARD_HEIGHT - 1; i >= 0; i--) {
            boolean lineIsFull = true;

            for (int j = 0; j < BOARD_WIDTH; j++) {
                if (shapeAt(j, i) == Tetrominoes.NoShape) {
                    lineIsFull = false;
                    break;
                }
            }

            if (lineIsFull) {
                numFullLines++;
                for (int k = i; k < BOARD_HEIGHT - 1; k++) {
                    for (int j = 0; j < BOARD_WIDTH; j++) {
                        board[(k * BOARD_WIDTH) + j] = shapeAt(j, k + 1);
                    }
                }
                for (int j = 0; j < BOARD_WIDTH; j++) {
                    board[((BOARD_HEIGHT - 1) * BOARD_WIDTH) + j] = Tetrominoes.NoShape;
                }
            }
        }

        if (numFullLines > 0) {
            numLinesRemoved += numFullLines;
            updateStatusBar();
            isFallingFinished = true;
            currentPiece.setShape(Tetrominoes.NoShape);

            playSoundEffect(3);

            int newSpeed = Math.max(100, 400 - (numLinesRemoved / 5) * 25);
            timer.setDelay(newSpeed);
        }
    }

    private boolean tryMove(Shape newPiece, int newX, int newY) {
        for (int i = 0; i < 4; i++) {
            int x = newX + newPiece.x(i);
            int y = newY - newPiece.y(i);

            if (x < 0 || x >= BOARD_WIDTH || y < 0 || y >= BOARD_HEIGHT) {
                return false;
            }

            if (shapeAt(x, y) != Tetrominoes.NoShape) {
                return false;
            }
        }

        currentPiece = newPiece;
        currentX = newX;
        currentY = newY;

        playSoundEffect(2);
        return true;
    }

    void dropDown() {
        int newY = currentY;
        while (newY > 0) {
            if (!tryMove(currentPiece, currentX, newY - 1)) {
                break;
            }
            newY--;
        }
        pieceDropped();
    }

    class Board extends JPanel {

        @Override
        public void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2d = (Graphics2D) g;
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Fundo com gradiente
            GradientPaint gradient = new GradientPaint(0, 0, new Color(30, 30, 60),
                    getWidth(), getHeight(), new Color(20, 20, 40));
            g2d.setPaint(gradient);
            g2d.fillRect(0, 0, getWidth(), getHeight());

            drawBoard(g2d);

            if (isStarted && currentPiece.getShape() != Tetrominoes.NoShape) {
                drawPiece(g2d, currentPiece, currentX, currentY);
            }

            // Borda do tabuleiro
            g2d.setColor(ACCENT_COLOR);
            g2d.setStroke(new BasicStroke(3));
            g2d.drawRect(0, 0, BOARD_WIDTH * BLOCK_SIZE, BOARD_HEIGHT * BLOCK_SIZE);

            // Mensagem de pausa
            if (isPaused) {
                g2d.setColor(new Color(0, 0, 0, 180));
                g2d.fillRect(0, 0, getWidth(), getHeight());

                g2d.setColor(ACCENT_COLOR);
                g2d.setFont(new Font("Arial", Font.BOLD, 32));
                String msg = "JOGO PAUSADO";
                FontMetrics fm = g2d.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(msg)) / 2;
                int y = getHeight() / 2;

                // Sombra do texto
                g2d.setColor(new Color(0, 0, 0, 150));
                g2d.drawString(msg, x + 2, y + 2);

                g2d.setColor(Color.WHITE);
                g2d.drawString(msg, x, y);

                g2d.setFont(new Font("Arial", Font.PLAIN, 16));
                String subMsg = "Pressione P para continuar";
                FontMetrics fm2 = g2d.getFontMetrics();
                int x2 = (getWidth() - fm2.stringWidth(subMsg)) / 2;
                g2d.drawString(subMsg, x2, y + 40);
            }
        }

        private void drawBoard(Graphics2D g2d) {
            // Grade sutil
            g2d.setColor(new Color(255, 255, 255, 30));
            for (int i = 0; i <= BOARD_WIDTH; i++) {
                g2d.drawLine(i * squareWidth(), 0, i * squareWidth(), BOARD_HEIGHT * squareHeight());
            }
            for (int i = 0; i <= BOARD_HEIGHT; i++) {
                g2d.drawLine(0, i * squareHeight(), BOARD_WIDTH * squareWidth(), i * squareHeight());
            }

            // Peças fixadas
            for (int i = 0; i < BOARD_HEIGHT; i++) {
                for (int j = 0; j < BOARD_WIDTH; j++) {
                    Tetrominoes shape = shapeAt(j, BOARD_HEIGHT - i - 1);
                    if (shape != Tetrominoes.NoShape) {
                        drawSquare(g2d, j * squareWidth(), i * squareHeight(), shape);
                    }
                }
            }
        }

        private void drawPiece(Graphics2D g2d, Shape piece, int x, int y) {
            for (int i = 0; i < 4; i++) {
                int dx = x + piece.x(i);
                int dy = y - piece.y(i);
                if (dy < BOARD_HEIGHT) {
                    drawSquare(g2d, dx * squareWidth(), (BOARD_HEIGHT - dy - 1) * squareHeight(),
                            piece.getShape());
                }
            }
        }

        private void drawSquare(Graphics2D g2d, int x, int y, Tetrominoes shape) {
            if (shape == Tetrominoes.NoShape) return;

            int shapeIndex = shape.ordinal() - 1; // -1 porque NoShape é o primeiro
            if (shapeIndex >= 0 && shapeIndex < BLOCK_GRADIENTS.length) {
                g2d.setPaint(BLOCK_GRADIENTS[shapeIndex]);
            } else {
                g2d.setColor(Color.WHITE);
            }

            // Bloco principal
            g2d.fillRoundRect(x + 2, y + 2, squareWidth() - 4, squareHeight() - 4, 8, 8);

            // Brilho no canto superior esquerdo
            g2d.setColor(new Color(255, 255, 255, 100));
            g2d.fillRoundRect(x + 4, y + 4, squareWidth() - 12, squareHeight() - 12, 6, 6);

            // Borda
            g2d.setColor(new Color(255, 255, 255, 50));
            g2d.setStroke(new BasicStroke(2));
            g2d.drawRoundRect(x + 2, y + 2, squareWidth() - 4, squareHeight() - 4, 8, 8);

            // Sombra
            g2d.setColor(new Color(0, 0, 0, 100));
            g2d.setStroke(new BasicStroke(1));
            g2d.drawRoundRect(x + 3, y + 3, squareWidth() - 6, squareHeight() - 6, 6, 6);
        }

        public Board() {
            addKeyListener(new TAdapter());
            setBackground(PANEL_COLOR);
            setPreferredSize(new Dimension(BOARD_WIDTH * BLOCK_SIZE, BOARD_HEIGHT * BLOCK_SIZE));
            setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        }

        private int squareWidth() {
            return BLOCK_SIZE;
        }

        private int squareHeight() {
            return BLOCK_SIZE;
        }
    }

    class TAdapter extends KeyAdapter {
        @Override
        public void keyPressed(KeyEvent e) {
            if (!isStarted) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    start();
                }
                return;
            }

            int keycode = e.getKeyCode();

            if (keycode == KeyEvent.VK_P) {
                pause();
                return;
            }

            if (keycode == KeyEvent.VK_M) {
                toggleMusic();
                return;
            }

            if (keycode == KeyEvent.VK_R) {
                start();
                return;
            }

            if (keycode == KeyEvent.VK_H) {
                showHighScores();
                return;
            }

            if (isPaused) return;

            switch (keycode) {
                case KeyEvent.VK_LEFT:
                case KeyEvent.VK_A:
                    tryMove(currentPiece, currentX - 1, currentY);
                    break;

                case KeyEvent.VK_RIGHT:
                case KeyEvent.VK_D:
                    tryMove(currentPiece, currentX + 1, currentY);
                    break;

                case KeyEvent.VK_DOWN:
                case KeyEvent.VK_S:
                    tryMove(currentPiece.rotateRight(), currentX, currentY);
                    playSoundEffect(1);
                    break;

                case KeyEvent.VK_UP:
                case KeyEvent.VK_W:
                    tryMove(currentPiece.rotateLeft(), currentX, currentY);
                    playSoundEffect(1);
                    break;

                case KeyEvent.VK_SPACE:
                    dropDown();
                    break;

                case KeyEvent.VK_ENTER:
                    if (!isStarted) start();
                    break;
            }
            repaint();
        }
    }

    class Shape {
        private Tetrominoes pieceShape;
        private int coords[][];
        private int[][][] coordsTable;

        public Shape() {
            coords = new int[4][2];
            setShape(Tetrominoes.NoShape);
        }

        public void setShape(Tetrominoes shape) {
            coordsTable = new int[][][] {
                    { { 0, 0 },   { 0, 0 },   { 0, 0 },   { 0, 0 } },  // NoShape
                    { { 0, -1 },  { 0, 0 },   { -1, 0 },  { -1, 1 } }, // ZShape
                    { { 0, -1 },  { 0, 0 },   { 1, 0 },   { 1, 1 } },  // SShape
                    { { 0, -1 },  { 0, 0 },   { 0, 1 },   { 0, 2 } },  // LineShape
                    { { -1, 0 },  { 0, 0 },   { 1, 0 },   { 0, 1 } },  // TShape
                    { { 0, 0 },   { 1, 0 },   { 0, 1 },   { 1, 1 } },  // SquareShape
                    { { -1, -1 }, { 0, -1 },  { 0, 0 },   { 0, 1 } },  // LShape
                    { { 1, -1 },  { 0, -1 },  { 0, 0 },   { 0, 1 } }   // MirroredLShape
            };

            for (int i = 0; i < 4; i++) {
                for (int j = 0; j < 2; j++) {
                    coords[i][j] = coordsTable[shape.ordinal()][i][j];
                }
            }

            pieceShape = shape;
        }

        private void setX(int index, int x) {
            coords[index][0] = x;
        }

        private void setY(int index, int y) {
            coords[index][1] = y;
        }

        public int x(int index) {
            return coords[index][0];
        }

        public int y(int index) {
            return coords[index][1];
        }

        public Tetrominoes getShape() {
            return pieceShape;
        }

        public void setRandomShape() {
            Random r = new Random();
            int x = Math.abs(r.nextInt()) % 7 + 1;
            Tetrominoes[] values = Tetrominoes.values();
            setShape(values[x]);
        }

        public int minX() {
            int m = coords[0][0];
            for (int i = 0; i < 4; i++) {
                m = Math.min(m, coords[i][0]);
            }
            return m;
        }

        public int minY() {
            int m = coords[0][1];
            for (int i = 0; i < 4; i++) {
                m = Math.min(m, coords[i][1]);
            }
            return m;
        }

        public Shape rotateLeft() {
            if (pieceShape == Tetrominoes.SquareShape) {
                return this;
            }

            Shape result = new Shape();
            result.pieceShape = pieceShape;

            for (int i = 0; i < 4; i++) {
                result.setX(i, y(i));
                result.setY(i, -x(i));
            }

            return result;
        }

        public Shape rotateRight() {
            if (pieceShape == Tetrominoes.SquareShape) {
                return this;
            }

            Shape result = new Shape();
            result.pieceShape = pieceShape;

            for (int i = 0; i < 4; i++) {
                result.setX(i, -y(i));
                result.setY(i, x(i));
            }

            return result;
        }
    }

    class Score {
        private String name;
        private int score;
        private String date;

        public Score(String name, int score, String date) {
            this.name = name;
            this.score = score;
            this.date = date;
        }

        public String getName() { return name; }
        public int getScore() { return score; }
        public String getDate() { return date; }
    }

    private void setupDatabase() {
        try {
            Class.forName("org.sqlite.JDBC");
            try (Connection conn = DriverManager.getConnection("jdbc:sqlite:tetris_scores.db")) {
                useDatabase = true;
                System.out.println(" SQLite conectado com sucesso!");
                try (Statement stmt = conn.createStatement()) {
                    stmt.execute("CREATE TABLE IF NOT EXISTS scores (" +
                            "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                            "name TEXT, score INTEGER, date TEXT DEFAULT CURRENT_TIMESTAMP)");
                }
            }
        } catch (Exception e) {
            useDatabase = false;
            System.out.println("SQLite não disponível. Usando armazenamento em memória.");
        }
    }

    private void saveScore(String name, int score) {
        if (useDatabase) {
            try (Connection conn = DriverManager.getConnection("jdbc:sqlite:tetris_scores.db");
                 PreparedStatement pstmt = conn.prepareStatement("INSERT INTO scores(name, score) VALUES(?, ?)")) {
                pstmt.setString(1, name);
                pstmt.setInt(2, score);
                pstmt.executeUpdate();
            } catch (Exception e) {
                highScores.add(new Score(name, score, new java.util.Date().toString()));
            }
        } else {
            highScores.add(new Score(name, score, new java.util.Date().toString()));
        }
        highScores.sort((s1, s2) -> Integer.compare(s2.getScore(), s1.getScore()));
    }

    private void showHighScores() {
        if (useDatabase) {
            loadScoresFromDatabase();
        }

        // Cria um painel personalizado para o ranking
        JPanel scorePanel = new JPanel();
        scorePanel.setLayout(new BoxLayout(scorePanel, BoxLayout.Y_AXIS));
        scorePanel.setBackground(new Color(30, 30, 50));
        scorePanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel title = new JLabel(" MELHORES PONTUAÇÕES ");
        title.setFont(new Font("Arial", Font.BOLD, 20));
        title.setForeground(ACCENT_COLOR);
        title.setAlignmentX(CENTER_ALIGNMENT);
        scorePanel.add(title);

        scorePanel.add(Box.createRigidArea(new Dimension(0, 15)));

        if (highScores.isEmpty()) {
            JLabel emptyLabel = new JLabel("Nenhuma pontuação registrada ainda!");
            emptyLabel.setFont(new Font("Arial", Font.ITALIC, 14));
            emptyLabel.setForeground(TEXT_COLOR);
            emptyLabel.setAlignmentX(CENTER_ALIGNMENT);
            scorePanel.add(emptyLabel);
        } else {
            for (int i = 0; i < Math.min(10, highScores.size()); i++) {
                Score score = highScores.get(i);
                String medal = "";
                Color rowColor = TEXT_COLOR;

                if (i == 0) {
                    medal = " ";
                    rowColor = new Color(255, 215, 0); // Ouro
                } else if (i == 1) {
                    medal = " ";
                    rowColor = new Color(192, 192, 192); // Prata
                } else if (i == 2) {
                    medal = " ";
                    rowColor = new Color(205, 127, 50); // Bronze
                }

                JLabel scoreLabel = new JLabel(medal + (i + 1) + ". " + score.getName() + " - " + score.getScore() + " pontos");
                scoreLabel.setFont(new Font("Arial", Font.BOLD, 14));
                scoreLabel.setForeground(rowColor);
                scoreLabel.setAlignmentX(CENTER_ALIGNMENT);
                scorePanel.add(scoreLabel);
                scorePanel.add(Box.createRigidArea(new Dimension(0, 5)));
            }
        }

        JOptionPane.showMessageDialog(this, scorePanel, "Ranking", JOptionPane.PLAIN_MESSAGE);
    }

    private void loadScoresFromDatabase() {
        if (!useDatabase) return;
        highScores.clear();
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:tetris_scores.db");
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT name, score, date FROM scores ORDER BY score DESC LIMIT 10")) {
            while (rs.next()) {
                highScores.add(new Score(rs.getString("name"), rs.getInt("score"), rs.getString("date")));
            }
        } catch (Exception e) {
            System.out.println(" Erro ao carregar do banco: " + e.getMessage());
        }
    }

    private void gameOver() {
        // Painel personalizado para game over
        JPanel gameOverPanel = new JPanel();
        gameOverPanel.setLayout(new BoxLayout(gameOverPanel, BoxLayout.Y_AXIS));
        gameOverPanel.setBackground(new Color(30, 30, 50));
        gameOverPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel title = new JLabel("🎮 FIM DE JOGO! 🎮");
        title.setFont(new Font("Arial", Font.BOLD, 24));
        title.setForeground(new Color(255, 100, 100));
        title.setAlignmentX(CENTER_ALIGNMENT);

        JLabel scoreLabel = new JLabel("Pontuação Final: " + numLinesRemoved);
        scoreLabel.setFont(new Font("Arial", Font.BOLD, 18));
        scoreLabel.setForeground(ACCENT_COLOR);
        scoreLabel.setAlignmentX(CENTER_ALIGNMENT);

        JTextField nameField = new JTextField(15);
        nameField.setMaximumSize(new Dimension(200, 30));
        nameField.setFont(new Font("Arial", Font.PLAIN, 14));
        nameField.setAlignmentX(CENTER_ALIGNMENT);

        gameOverPanel.add(title);
        gameOverPanel.add(Box.createRigidArea(new Dimension(0, 15)));
        gameOverPanel.add(scoreLabel);
        gameOverPanel.add(Box.createRigidArea(new Dimension(0, 15)));
        gameOverPanel.add(new JLabel("Digite seu nome:"));
        gameOverPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        gameOverPanel.add(nameField);

        int result = JOptionPane.showConfirmDialog(this, gameOverPanel, "Game Over",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION && !nameField.getText().trim().isEmpty()) {
            saveScore(nameField.getText().trim(), numLinesRemoved);
        }

        showHighScores();

        Object[] options = {"🎮 Jogar Novamente", " Sair"};
        int choice = JOptionPane.showOptionDialog(this,
                "Deseja jogar novamente?",
                "Tetris ",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                options[0]);

        if (choice == JOptionPane.YES_OPTION) {
            start();
        } else {
            statusbar.setText("<html><div style='text-align: center;'>"
                    + " PONTUAÇÃO FINAL<br><span style='font-size: 24px; color: #00FF88;'>"
                    + numLinesRemoved + "</span></div></html>");
        }
    }

    private class GameCycle implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            doGameCycle();
        }
    }

    private void doGameCycle() {
        update();
        repaint();
    }

    private void update() {
        if (isFallingFinished) {
            isFallingFinished = false;
            newPiece();
        } else {
            oneLineDown();
        }
    }

    public static void main(String[] args) {
        // Tela de boas-vindas personalizada
        JPanel welcomePanel = new JPanel();
        welcomePanel.setLayout(new BoxLayout(welcomePanel, BoxLayout.Y_AXIS));
        welcomePanel.setBackground(new Color(25, 25, 50));
        welcomePanel.setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));

        JLabel title = new JLabel(" TETRIS");
        title.setFont(new Font("Arial", Font.BOLD, 28));
        title.setForeground(new Color(0, 200, 255));
        title.setAlignmentX(CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel("A versão mais épica do clássico!");
        subtitle.setFont(new Font("Arial", Font.ITALIC, 16));
        subtitle.setForeground(Color.WHITE);
        subtitle.setAlignmentX(CENTER_ALIGNMENT);

        JPanel controlsPanel = new JPanel();
        controlsPanel.setLayout(new BoxLayout(controlsPanel, BoxLayout.Y_AXIS));
        controlsPanel.setBackground(new Color(40, 40, 70));
        controlsPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0, 200, 255), 2),
                BorderFactory.createEmptyBorder(15, 20, 15, 20)
        ));

        JLabel controlsTitle = new JLabel(" CONTROLES DO JOGO");
        controlsTitle.setFont(new Font("Arial", Font.BOLD, 18));
        controlsTitle.setForeground(new Color(0, 200, 255));
        controlsTitle.setAlignmentX(CENTER_ALIGNMENT);

        String[] controls = {
                "← → : Mover para esquerda/direita",
                "↑ ↓ : Rotacionar peça",
                "Espaço : Cair rapidamente",
                "P : Pausar/Continuar",
                "M : Ligar/Desligar música",
                "R : Reiniciar jogo",
                "H : Ver ranking"
        };

        controlsPanel.add(controlsTitle);
        controlsPanel.add(Box.createRigidArea(new Dimension(0, 10)));

        for (String control : controls) {
            JLabel label = new JLabel(control);
            label.setFont(new Font("Arial", Font.PLAIN, 14));
            label.setForeground(Color.WHITE);
            label.setAlignmentX(CENTER_ALIGNMENT);
            controlsPanel.add(label);
        }

        welcomePanel.add(title);
        welcomePanel.add(Box.createRigidArea(new Dimension(0, 10)));
        welcomePanel.add(subtitle);
        welcomePanel.add(Box.createRigidArea(new Dimension(0, 20)));
        welcomePanel.add(controlsPanel);
        welcomePanel.add(Box.createRigidArea(new Dimension(0, 20)));

        JLabel enjoyLabel = new JLabel("Aproveite o jogo! ");
        enjoyLabel.setFont(new Font("Arial", Font.BOLD, 16));
        enjoyLabel.setForeground(new Color(0, 255, 150));
        enjoyLabel.setAlignmentX(CENTER_ALIGNMENT);
        welcomePanel.add(enjoyLabel);

        JOptionPane.showMessageDialog(null, welcomePanel, "Bem-vindo ao Tetris!",
                JOptionPane.PLAIN_MESSAGE);

        javax.swing.SwingUtilities.invokeLater(() -> {
            Main game = new Main();
            game.setVisible(true);
            game.start();
        });
    }
}