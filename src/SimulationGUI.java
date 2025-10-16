import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;
import jade.wrapper.AgentContainer;

public class SimulationGUI extends JFrame {
    private static final int GRID_SIZE = 10;
    private static final int CELL_SIZE = 80; // Increased from 50 to 80 for better visibility
    private GridPanel gridPanel;
    private JTextArea logArea;
    private AgentContainer container;
    private List<Mine> mines;
    private List<Obstacle> obstacles;
    private Set<String> exploredAreas;
    
    // Image icons
    private BufferedImage rocketImage;
    private BufferedImage mineImage;
    private BufferedImage mothershipImage;
    
    public SimulationGUI(AgentContainer container) {
        this.container = container;
        this.mines = new ArrayList<>();
        this.obstacles = new ArrayList<>();
        this.exploredAreas = new HashSet<>();
        
        loadImages();
        initializeComponents();
        setupMines();
        setupObstacles();
        
        setTitle("Simulation Agents BDI - Collecte de Pierres Rares");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(true); // Make it resizable
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }
    
    private void loadImages() {
        try {
            rocketImage = ImageIO.read(new File("images/rocket.png"));
            mineImage = ImageIO.read(new File("images/mines.png"));
            mothershipImage = ImageIO.read(new File("images/mother-ship.png"));
        } catch (Exception e) {
            System.out.println("Could not load images: " + e.getMessage());
            // Images will be null and we'll fall back to shapes
        }
    }
    
    private void initializeComponents() {
        gridPanel = new GridPanel();
        logArea = new JTextArea(10, 30);
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        
        JScrollPane scrollPane = new JScrollPane(logArea);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        
        JButton startButton = new JButton("Démarrer Simulation");
        startButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                startSimulation();
            }
        });
        
        JPanel controlPanel = new JPanel();
        controlPanel.add(startButton);
        
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.add(gridPanel, BorderLayout.CENTER);
        mainPanel.add(scrollPane, BorderLayout.EAST);
        mainPanel.add(controlPanel, BorderLayout.SOUTH);
        
        add(mainPanel);
    }
    
    private void setupMines() {
        // Positionner les mines selon l'image
        mines.add(new Mine(1, 1, 5));
        mines.add(new Mine(2, 4, 6));
        mines.add(new Mine(6, 1, 5));
        mines.add(new Mine(7, 1, 5));
        mines.add(new Mine(9, 1, 1));
        mines.add(new Mine(9, 3, 6));
        mines.add(new Mine(8, 6, 1));
    }
    
    private void setupObstacles() {
        // Positionner les obstacles selon l'image
        obstacles.add(new Obstacle(1, 2));
        obstacles.add(new Obstacle(3, 2));
        obstacles.add(new Obstacle(8, 2));
        obstacles.add(new Obstacle(6, 3));
        obstacles.add(new Obstacle(6, 4));
        obstacles.add(new Obstacle(6, 5));
        obstacles.add(new Obstacle(9, 6));
        obstacles.add(new Obstacle(3, 8));
        obstacles.add(new Obstacle(8, 8));
    }
    
    private void startSimulation() {
        logArea.append("Démarrage de la simulation...\n");
        try {
            Main.createAgents();
            logArea.append("2 Motherships et 3 Robots agents créés\n");
            logArea.append("Recherche de pierres rares en cours...\n");
        } catch (Exception e) {
            logArea.append("Erreur lors de la création des agents: " + e.getMessage() + "\n");
            e.printStackTrace();
        }
    }
    
    public void logMessage(String message) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(message + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }
    
    public void updateAgentPosition(String agentName, int x, int y) {
        SwingUtilities.invokeLater(() -> {
            gridPanel.updateAgentPosition(agentName, x, y);
            repaint();
        });
    }
    
    public void markExploredArea(int x, int y) {
        SwingUtilities.invokeLater(() -> {
            exploredAreas.add(x + "," + y);
            repaint();
        });
    }
    
    public void updateMine(int x, int y, int stones) {
        SwingUtilities.invokeLater(() -> {
            gridPanel.updateMine(x, y, stones);
            repaint();
        });
    }
    
    class GridPanel extends JPanel {
        private int[][] grid;
        private java.util.Map<String, Point> agentPositions;
        
        public GridPanel() {
            setPreferredSize(new Dimension(GRID_SIZE * CELL_SIZE, GRID_SIZE * CELL_SIZE));
            setBackground(Color.WHITE);
            grid = new int[GRID_SIZE][GRID_SIZE];
            agentPositions = new java.util.HashMap<>();
            
            // Initialize agent positions
            agentPositions.put("Mothership1", new Point(0, 5));
            agentPositions.put("Mothership2", new Point(9, 9));
            agentPositions.put("Robot1", new Point(0, 0));
            agentPositions.put("Robot2", new Point(0, 1));
            agentPositions.put("Robot3", new Point(0, 2));
        }
        
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            
            // Draw explored areas first (as background)
            g.setColor(new Color(200, 255, 200, 100)); // Light green with transparency
            for (String exploredPos : exploredAreas) {
                String[] coords = exploredPos.split(",");
                int ex = Integer.parseInt(coords[0]);
                int ey = Integer.parseInt(coords[1]);
                g.fillRect(ex * CELL_SIZE + 1, ey * CELL_SIZE + 1, CELL_SIZE - 2, CELL_SIZE - 2);
            }
            
            // Dessiner la grille
            g.setColor(Color.BLACK);
            for (int i = 0; i <= GRID_SIZE; i++) {
                g.drawLine(i * CELL_SIZE, 0, i * CELL_SIZE, GRID_SIZE * CELL_SIZE);
                g.drawLine(0, i * CELL_SIZE, GRID_SIZE * CELL_SIZE, i * CELL_SIZE);
            }
            
            // Dessiner les obstacles
            g.setColor(Color.RED);
            for (Obstacle obstacle : obstacles) {
                g.fillRect(obstacle.x * CELL_SIZE + 1, obstacle.y * CELL_SIZE + 1, 
                          CELL_SIZE - 2, CELL_SIZE - 2);
            }
            
            // Dessiner les mines
            for (Mine mine : mines) {
                if (mine.stones > 0) {
                    if (mineImage != null) {
                        // Use mine image
                        g.drawImage(mineImage, mine.x * CELL_SIZE + 5, mine.y * CELL_SIZE + 5, 
                                   CELL_SIZE - 10, CELL_SIZE - 10, null);
                    } else {
                        // Fallback to gray circle
                        g.setColor(Color.GRAY);
                        g.fillOval(mine.x * CELL_SIZE + 5, mine.y * CELL_SIZE + 5, 
                                  CELL_SIZE - 10, CELL_SIZE - 10);
                    }
                    g.setColor(Color.BLACK);
                    g.drawString(String.valueOf(mine.stones), 
                               mine.x * CELL_SIZE + CELL_SIZE/2 - 5, 
                               mine.y * CELL_SIZE + CELL_SIZE/2 + 5);
                }
            }
            
            // Dessiner les agents
            drawAgents(g);
        }
        
        private void drawAgents(Graphics g) {
            // Dessiner les motherships
            Point m1Pos = agentPositions.get("Mothership1");
            if (m1Pos != null) {
                if (mothershipImage != null) {
                    g.drawImage(mothershipImage, m1Pos.x * CELL_SIZE + 5, m1Pos.y * CELL_SIZE + 5, 
                               CELL_SIZE - 10, CELL_SIZE - 10, null);
                } else {
                    g.setColor(Color.BLUE);
                    g.fillRect(m1Pos.x * CELL_SIZE + 10, m1Pos.y * CELL_SIZE + 10, CELL_SIZE - 20, CELL_SIZE - 20);
                }
                g.setColor(Color.WHITE);
                g.drawString("M1", m1Pos.x * CELL_SIZE + CELL_SIZE/2 - 8, m1Pos.y * CELL_SIZE + CELL_SIZE/2 + 5);
            }
            
            Point m2Pos = agentPositions.get("Mothership2");
            if (m2Pos != null) {
                if (mothershipImage != null) {
                    g.drawImage(mothershipImage, m2Pos.x * CELL_SIZE + 5, m2Pos.y * CELL_SIZE + 5, 
                               CELL_SIZE - 10, CELL_SIZE - 10, null);
                } else {
                    g.setColor(Color.BLUE);
                    g.fillRect(m2Pos.x * CELL_SIZE + 10, m2Pos.y * CELL_SIZE + 10, CELL_SIZE - 20, CELL_SIZE - 20);
                }
                g.setColor(Color.WHITE);
                g.drawString("M2", m2Pos.x * CELL_SIZE + CELL_SIZE/2 - 8, m2Pos.y * CELL_SIZE + CELL_SIZE/2 + 5);
            }
            
            // Dessiner les robots
            Point r1Pos = agentPositions.get("Robot1");
            if (r1Pos != null) {
                if (rocketImage != null) {
                    g.drawImage(rocketImage, r1Pos.x * CELL_SIZE + 10, r1Pos.y * CELL_SIZE + 10, 
                               CELL_SIZE - 20, CELL_SIZE - 20, null);
                } else {
                    g.setColor(Color.GREEN);
                    g.fillOval(r1Pos.x * CELL_SIZE + 15, r1Pos.y * CELL_SIZE + 15, CELL_SIZE - 30, CELL_SIZE - 30);
                }
                g.setColor(Color.BLACK);
                g.drawString("R1", r1Pos.x * CELL_SIZE + CELL_SIZE/2 - 8, r1Pos.y * CELL_SIZE + CELL_SIZE/2 + 5);
            }
            
            Point r2Pos = agentPositions.get("Robot2");
            if (r2Pos != null) {
                if (rocketImage != null) {
                    g.drawImage(rocketImage, r2Pos.x * CELL_SIZE + 10, r2Pos.y * CELL_SIZE + 10, 
                               CELL_SIZE - 20, CELL_SIZE - 20, null);
                } else {
                    g.setColor(Color.GREEN);
                    g.fillOval(r2Pos.x * CELL_SIZE + 15, r2Pos.y * CELL_SIZE + 15, CELL_SIZE - 30, CELL_SIZE - 30);
                }
                g.setColor(Color.BLACK);
                g.drawString("R2", r2Pos.x * CELL_SIZE + CELL_SIZE/2 - 8, r2Pos.y * CELL_SIZE + CELL_SIZE/2 + 5);
            }
            
            Point r3Pos = agentPositions.get("Robot3");
            if (r3Pos != null) {
                if (rocketImage != null) {
                    g.drawImage(rocketImage, r3Pos.x * CELL_SIZE + 10, r3Pos.y * CELL_SIZE + 10, 
                               CELL_SIZE - 20, CELL_SIZE - 20, null);
                } else {
                    g.setColor(Color.GREEN);
                    g.fillOval(r3Pos.x * CELL_SIZE + 15, r3Pos.y * CELL_SIZE + 15, CELL_SIZE - 30, CELL_SIZE - 30);
                }
                g.setColor(Color.BLACK);
                g.drawString("R3", r3Pos.x * CELL_SIZE + CELL_SIZE/2 - 8, r3Pos.y * CELL_SIZE + CELL_SIZE/2 + 5);
            }
        }
        
        public void updateAgentPosition(String agentName, int x, int y) {
            // Update agent position
            agentPositions.put(agentName, new Point(x, y));
            logArea.append("Agent " + agentName + " déplacé vers (" + x + ", " + y + ")\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
            repaint(); // Trigger a repaint to show the updated position
        }
        
        public void updateMine(int x, int y, int stones) {
            for (Mine mine : mines) {
                if (mine.x == x && mine.y == y) {
                    mine.stones = stones;
                    break;
                }
            }
        }
    }
    
    class Mine {
        int x, y, stones;
        
        public Mine(int x, int y, int stones) {
            this.x = x;
            this.y = y;
            this.stones = stones;
        }
    }
    
    class Obstacle {
        int x, y;
        
        public Obstacle(int x, int y) {
            this.x = x;
            this.y = y;
        }
    }
}
