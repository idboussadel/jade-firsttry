import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.core.behaviours.TickerBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.HashSet;
import java.awt.Point;

public class RobotAgent extends Agent {
    // Beliefs (Croyances)
    private int x, y;
    private int maxX = 9, maxY = 9;
    private List<MineLocation> knownMines;
    private List<ObstacleLocation> knownObstacles;
    private int carriedStones;
    private int maxCarryingCapacity = 5;
    private MothershipLocation nearestMothership;
    private boolean hasReturnedToMothership;
    
    // Exploration tracking
    private Set<String> exploredAreas;
    private Set<String> globalExploredAreas; // Shared knowledge from other robots
    private List<Point> explorationQueue;
    private Point currentTarget;
    private static Set<String> occupiedCells = new HashSet<>(); // Shared between all robots
    
    // Desires (Désirs)
    private boolean desireToFindStones = true;
    private boolean desireToReturnToMothership = false;
    private boolean desireToAvoidObstacles = true;
    
    // Intentions (Intentions)
    private boolean intentionToExplore = true;
    private boolean intentionToCollectStones = false;
    private boolean intentionToReturnHome = false;
    
    private Random random = new Random();
    // Removed old explorationTargetX, explorationTargetY - now using currentTarget
    
    protected void setup() {
        Object[] args = getArguments();
        if (args != null && args.length >= 2) {
            this.x = (Integer) args[0];
            this.y = (Integer) args[1];
        }
        
        this.knownMines = new ArrayList<>();
        this.knownObstacles = new ArrayList<>();
        this.carriedStones = 0;
        this.hasReturnedToMothership = false;
        
        // Initialize exploration tracking
        this.exploredAreas = new HashSet<>();
        this.globalExploredAreas = new HashSet<>();
        this.explorationQueue = new ArrayList<>();
        this.currentTarget = null;
        
        // Mark initial position as occupied
        occupiedCells.add(x + "," + y);
        
        // Initialize with actual mine locations from simulation
        initializeMines();
        initializeObstacles();
        initializeExplorationQueue();
        
        System.out.println("Robot " + getLocalName() + " initialisé à la position (" + x + ", " + y + ")");
        
        // Comportement pour explorer
        addBehaviour(new ExplorationBehaviour(this, 3000));
        
        // Comportement pour recevoir les messages
        addBehaviour(new MessageReceivingBehaviour());
        
        // Comportement pour collecter des pierres
        addBehaviour(new StoneCollectionBehaviour());
        
        // Comportement pour retourner au vaisseau
        addBehaviour(new ReturnToMothershipBehaviour());
    }
    
    @Override
    protected void takeDown() {
        // Remove robot from occupied cells when it's destroyed
        String currentPos = x + "," + y;
        occupiedCells.remove(currentPos);
        System.out.println("Robot " + getLocalName() + " shutting down and freeing position (" + x + ", " + y + ")");
    }
    
    private void initializeMines() {
        // Initialize with the same mine locations as SimulationGUI
        knownMines.add(new MineLocation(1, 1, 5));
        knownMines.add(new MineLocation(2, 4, 6));
        knownMines.add(new MineLocation(6, 1, 5));
        knownMines.add(new MineLocation(7, 1, 5));
        knownMines.add(new MineLocation(9, 1, 1));
        knownMines.add(new MineLocation(9, 3, 6));
        knownMines.add(new MineLocation(8, 6, 1));
    }
    
    private void initializeObstacles() {
        // Initialize with the same obstacle locations as SimulationGUI
        knownObstacles.add(new ObstacleLocation(1, 2));
        knownObstacles.add(new ObstacleLocation(3, 2));
        knownObstacles.add(new ObstacleLocation(8, 2));
        knownObstacles.add(new ObstacleLocation(6, 3));
        knownObstacles.add(new ObstacleLocation(6, 4));
        knownObstacles.add(new ObstacleLocation(6, 5));
        knownObstacles.add(new ObstacleLocation(9, 6));
        knownObstacles.add(new ObstacleLocation(3, 8));
        knownObstacles.add(new ObstacleLocation(8, 8));
    }
    
    private void initializeExplorationQueue() {
        // Create systematic exploration pattern - start from robot's area and expand outward
        int startX = x;
        int startY = y;
        
        // Add nearby areas first, then expand outward
        for (int radius = 1; radius <= Math.max(maxX, maxY); radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dy = -radius; dy <= radius; dy++) {
                    if (Math.abs(dx) == radius || Math.abs(dy) == radius) { // Only border of current radius
                        int targetX = startX + dx;
                        int targetY = startY + dy;
                        if (isValidPosition(targetX, targetY) && !isObstacle(targetX, targetY)) {
                            explorationQueue.add(new Point(targetX, targetY));
                        }
                    }
                }
            }
        }
    }
    
    // Comportement d'exploration
    class ExplorationBehaviour extends TickerBehaviour {
        public ExplorationBehaviour(Agent a, long period) {
            super(a, period);
        }
        
        protected void onTick() {
            if (intentionToExplore && !intentionToCollectStones && !intentionToReturnHome) {
                explore();
            }
        }
    }
    
    // Comportement pour recevoir les messages
    class MessageReceivingBehaviour extends CyclicBehaviour {
        public void action() {
            MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.INFORM);
            ACLMessage msg = receive(mt);
            
            if (msg != null) {
                String content = msg.getContent();
                String sender = msg.getSender().getLocalName();
                
                if (content.startsWith("SIGNAL:")) {
                    // Recevoir le signal de guidage du vaisseau
                    String[] parts = content.split(":");
                    int mothershipX = Integer.parseInt(parts[1]);
                    int mothershipY = Integer.parseInt(parts[2]);
                    int signalStrength = Integer.parseInt(parts[3]);
                    
                    updateMothershipLocation(mothershipX, mothershipY, signalStrength);
                    
                } else if (content.startsWith("GUIDANCE:")) {
                    // Recevoir des instructions de guidance
                    String[] parts = content.split(":");
                    int targetX = Integer.parseInt(parts[1]);
                    int targetY = Integer.parseInt(parts[2]);
                    setExplorationTarget(targetX, targetY);
                    
                } else if (content.startsWith("MINE_INFO:")) {
                    // Recevoir des informations sur une mine d'un autre robot
                    String[] parts = content.split(":");
                    int mineX = Integer.parseInt(parts[1]);
                    int mineY = Integer.parseInt(parts[2]);
                    int stones = Integer.parseInt(parts[3]);
                    addKnownMine(mineX, mineY, stones);
                    
                } else if (content.startsWith("EXPLORED:")) {
                    // Recevoir des informations sur une zone explorée par un autre robot
                    String[] parts = content.split(":");
                    int exploredX = Integer.parseInt(parts[1]);
                    int exploredY = Integer.parseInt(parts[2]);
                    addGlobalExploredArea(exploredX, exploredY);
                    
                } else if (content.startsWith("NO_MINERAL:")) {
                    // Recevoir des informations qu'il n'y a pas de minéraux dans cette zone
                    String[] parts = content.split(":");
                    int noMineralX = Integer.parseInt(parts[1]);
                    int noMineralY = Integer.parseInt(parts[2]);
                    addGlobalExploredArea(noMineralX, noMineralY);
                }
            } else {
                block();
            }
        }
    }
    
    // Comportement pour collecter des pierres
    class StoneCollectionBehaviour extends TickerBehaviour {
        public StoneCollectionBehaviour() {
            super(RobotAgent.this, 2000);
        }
        
        protected void onTick() {
            if (intentionToCollectStones) {
                collectStones();
            }
        }
    }
    
    // Comportement pour retourner au vaisseau
    class ReturnToMothershipBehaviour extends TickerBehaviour {
        public ReturnToMothershipBehaviour() {
            super(RobotAgent.this, 2000);
        }
        
        protected void onTick() {
            if (intentionToReturnHome && nearestMothership != null) {
                returnToMothership();
            }
        }
    }
    
    private void explore() {
        // Mark current position as explored
        String currentPos = x + "," + y;
        if (!exploredAreas.contains(currentPos)) {
            exploredAreas.add(currentPos);
            broadcastExploredArea(x, y);
            
            // Update GUI with explored area
            try {
                if (Main.getGUI() != null) {
                    Main.getGUI().markExploredArea(x, y);
                    Main.getGUI().logMessage("Robot " + getLocalName() + " a exploré la zone (" + x + ", " + y + ")");
                }
            } catch (Exception e) {
                // GUI may not be initialized yet
            }
        }
        
        // Check current area for resources  
        exploreCurrentArea();
        
        // Don't continue exploration if we're collecting or returning
        if (intentionToCollectStones || intentionToReturnHome) {
            return;
        }
        
        // Find next target intelligently
        if (currentTarget == null || (x == currentTarget.x && y == currentTarget.y)) {
            currentTarget = findNextExplorationTarget();
        }
        
        // Move towards target (with safety check)
        if (currentTarget != null && isValidPosition(currentTarget.x, currentTarget.y)) {
            // Check if target is not already explored
            String targetPos = currentTarget.x + "," + currentTarget.y;
            if (!exploredAreas.contains(targetPos) && !globalExploredAreas.contains(targetPos)) {
                moveTowards(currentTarget.x, currentTarget.y);
            } else {
                // Target already explored, find new one
                currentTarget = null;
            }
        } else if (currentTarget != null) {
            // Invalid target - clear it
            System.out.println("Robot " + getLocalName() + " detected invalid target (" + currentTarget.x + ", " + currentTarget.y + "), clearing...");
            currentTarget = null;
        }
    }
    
    private Point findNextExplorationTarget() {
        // First priority: unexplored areas from our queue
        for (Point target : explorationQueue) {
            String targetPos = target.x + "," + target.y;
            if (!exploredAreas.contains(targetPos) && !globalExploredAreas.contains(targetPos)) {
                return target;
            }
        }
        
        // Second priority: any unexplored valid position nearby
        for (int radius = 1; radius <= 3; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dy = -radius; dy <= radius; dy++) {
                    int targetX = x + dx;
                    int targetY = y + dy;
                    String targetPos = targetX + "," + targetY;
                    
                    if (isValidPosition(targetX, targetY) && 
                        !isObstacle(targetX, targetY) && 
                        !exploredAreas.contains(targetPos) && 
                        !globalExploredAreas.contains(targetPos)) {
                        return new Point(targetX, targetY);
                    }
                }
            }
        }
        
        // Fallback: continue systematic exploration
        return getNextSystematicTarget();
    }
    
    private Point getNextSystematicTarget() {
        // Find the nearest unexplored area on the entire map
        Point nearest = null;
        double minDistance = Double.MAX_VALUE;
        
        for (int targetX = 0; targetX <= maxX; targetX++) {
            for (int targetY = 0; targetY <= maxY; targetY++) {
                String targetPos = targetX + "," + targetY;
                if (isValidPosition(targetX, targetY) && 
                    !isObstacle(targetX, targetY) && 
                    !exploredAreas.contains(targetPos) && 
                    !globalExploredAreas.contains(targetPos)) {
                    
                    double distance = Math.sqrt(Math.pow(targetX - x, 2) + Math.pow(targetY - y, 2));
                    if (distance < minDistance) {
                        minDistance = distance;
                        nearest = new Point(targetX, targetY);
                    }
                }
            }
        }
        
        return nearest;
    }
    
    private void addGlobalExploredArea(int x, int y) {
        globalExploredAreas.add(x + "," + y);
    }
    
    private void broadcastExploredArea(int x, int y) {
        ACLMessage exploredInfo = new ACLMessage(ACLMessage.INFORM);
        exploredInfo.setContent("EXPLORED:" + x + ":" + y);
        exploredInfo.addReceiver(getAID("Robot1"));
        exploredInfo.addReceiver(getAID("Robot2"));
        exploredInfo.addReceiver(getAID("Robot3"));
        send(exploredInfo);
    }
    
    private void setExplorationTarget(int targetX, int targetY) {
        currentTarget = new Point(targetX, targetY);
    }
    
    private void broadcastNoMineralInfo(int x, int y) {
        ACLMessage noMineralInfo = new ACLMessage(ACLMessage.INFORM);
        noMineralInfo.setContent("NO_MINERAL:" + x + ":" + y);
        noMineralInfo.addReceiver(getAID("Robot1"));
        noMineralInfo.addReceiver(getAID("Robot2"));
        noMineralInfo.addReceiver(getAID("Robot3"));
        send(noMineralInfo);
    }
    
    private boolean isFullyExplored() {
        int totalCells = (maxX + 1) * (maxY + 1);
        int exploredCells = exploredAreas.size() + globalExploredAreas.size();
        int obstacleCells = knownObstacles.size();
        
        // Consider map fully explored if we've covered 90% of accessible cells
        int accessibleCells = totalCells - obstacleCells;
        return exploredCells >= (accessibleCells * 0.9);
    }
    
    private void exploreCurrentArea() {
        // Vérifier s'il y a une mine dans cette zone
        if (hasMine(x, y)) {
            int stones = getMineStones(x, y);
            if (stones > 0) {
                addKnownMine(x, y, stones);
                intentionToCollectStones = true;
                intentionToExplore = false;
                System.out.println("Robot " + getLocalName() + " a trouvé une mine à (" + x + ", " + y + ") avec " + stones + " pierres");
                
                // Update GUI if available
                try {
                    if (Main.getGUI() != null) {
                        Main.getGUI().logMessage("Robot " + getLocalName() + " a découvert une mine à (" + x + ", " + y + ") avec " + stones + " pierres");
                    }
                } catch (Exception e) {
                    // GUI may not be initialized yet
                }
                
                // Informer les autres robots
                broadcastMineInfo(x, y, stones);
                
                // Immediately start collecting
                collectStones();
            }
        } else {
            // No mine found - broadcast this information
            broadcastNoMineralInfo(x, y);
        }
        
        // Check if all areas are explored
        if (isFullyExplored()) {
            intentionToExplore = false;
            intentionToReturnHome = true;
            System.out.println("Robot " + getLocalName() + " a terminé l'exploration et retourne au vaisseau");
            
            try {
                if (Main.getGUI() != null) {
                    Main.getGUI().logMessage("Robot " + getLocalName() + " a terminé l'exploration complète");
                }
            } catch (Exception e) {
                // GUI may not be initialized yet
            }
        }
    }
    
    private void collectStones() {
        if (hasMine(x, y) && carriedStones < maxCarryingCapacity) {
            int currentMineStones = getMineStones(x, y);
            int stonesToCollect = Math.min(currentMineStones, maxCarryingCapacity - carriedStones);
            carriedStones += stonesToCollect;
            
            // Calculate remaining stones BEFORE updating internal mine
            int remainingStones = currentMineStones - stonesToCollect;
            
            // Update internal mine data
            updateMine(x, y, remainingStones);
            
            System.out.println("Robot " + getLocalName() + " a collecté " + stonesToCollect + " pierres. Total: " + carriedStones);
            
            // Update GUI with remaining stones (this will hide mine if 0)
            try {
                if (Main.getGUI() != null) {
                    Main.getGUI().updateMine(x, y, remainingStones);
                    Main.getGUI().logMessage("Robot " + getLocalName() + " a collecté " + stonesToCollect + " pierres à (" + x + ", " + y + ")");
                    if (remainingStones == 0) {
                        Main.getGUI().logMessage("Mine à (" + x + ", " + y + ") épuisée!");
                    }
                }
            } catch (Exception e) {
                // GUI may not be initialized yet
            }
            
            // Si on a atteint la capacité maximale, retourner au vaisseau
            if (carriedStones >= maxCarryingCapacity) {
                intentionToCollectStones = false;
                intentionToReturnHome = true;
                System.out.println("Robot " + getLocalName() + " retourne au vaisseau avec " + carriedStones + " pierres");
            } else {
                // Continue exploring after collecting stones if mine is empty
                if (remainingStones == 0) {
                    intentionToCollectStones = false;
                    intentionToExplore = true;
                    System.out.println("Robot " + getLocalName() + " mine épuisée, reprend l'exploration");
                }
            }
        } else if (hasMine(x, y) && getMineStones(x, y) == 0) {
            // Mine is empty, resume exploration
            intentionToCollectStones = false;
            intentionToExplore = true;
            System.out.println("Robot " + getLocalName() + " mine vide, reprend l'exploration");
        } else if (carriedStones >= maxCarryingCapacity) {
            // Robot is at max capacity, can't collect more
            intentionToCollectStones = false;
            intentionToReturnHome = true;
            System.out.println("Robot " + getLocalName() + " capacité maximale atteinte, retourne au vaisseau");
        }
    }
    
    private void returnToMothership() {
        if (nearestMothership != null) {
            moveTowards(nearestMothership.x, nearestMothership.y);
            
            // Vérifier si on est arrivé au vaisseau
            if (x == nearestMothership.x && y == nearestMothership.y) {
                // Livrer les pierres
                deliverStones();
                intentionToReturnHome = false;
                
                // Resume exploration if not fully explored, otherwise stay at mothership
                if (!isFullyExplored()) {
                    intentionToExplore = true;
                }
                hasReturnedToMothership = true;
            }
        }
    }
    
    private void deliverStones() {
        if (carriedStones > 0) {
            // Envoyer les pierres au vaisseau
            ACLMessage delivery = new ACLMessage(ACLMessage.INFORM);
            delivery.setContent("STONES_COLLECTED:" + carriedStones);
            delivery.addReceiver(getAID("Mothership1"));
            delivery.addReceiver(getAID("Mothership2"));
            send(delivery);
            
            System.out.println("Robot " + getLocalName() + " a livré " + carriedStones + " pierres au vaisseau");
            
            // Update GUI if available
            try {
                if (Main.getGUI() != null) {
                    Main.getGUI().logMessage("Robot " + getLocalName() + " a livré " + carriedStones + " pierres au vaisseau mère");
                }
            } catch (Exception e) {
                // GUI may not be initialized yet
            }
            
            carriedStones = 0;
        }
    }
    
    private void moveTowards(int targetX, int targetY) {
        // Safety check for target bounds
        if (!isValidPosition(targetX, targetY)) {
            System.out.println("Robot " + getLocalName() + " WARNING: Invalid target (" + targetX + ", " + targetY + ")");
            currentTarget = null;
            return;
        }
        
        // Remove current position from occupied cells
        String currentPos = x + "," + y;
        occupiedCells.remove(currentPos);
        
        int newX = x;
        int newY = y;
        
        // Move only one step at a time - prioritize X movement first
        if (x < targetX && x < maxX) {
            newX = x + 1;
        } else if (x > targetX && x > 0) {
            newX = x - 1;
        } else if (y < targetY && y < maxY) {
            newY = y + 1;
        } else if (y > targetY && y > 0) {
            newY = y - 1;
        }
        
        String newPos = newX + "," + newY;
        
        // Check bounds, obstacles, and collisions before moving
        if (isValidPosition(newX, newY) && !isObstacle(newX, newY) && !occupiedCells.contains(newPos)) {
            x = newX;
            y = newY;
            
            // Double-check that we haven't gone out of bounds after movement
            if (!isValidPosition(x, y)) {
                System.out.println("CRITICAL ERROR: Robot " + getLocalName() + " went out of bounds to (" + x + ", " + y + ")! Resetting to previous position.");
                x = Integer.parseInt(currentPos.split(",")[0]);
                y = Integer.parseInt(currentPos.split(",")[1]);
                occupiedCells.add(currentPos);
                return;
            }
            
            occupiedCells.add(newPos); // Mark new position as occupied
            System.out.println("Robot " + getLocalName() + " déplacé vers (" + x + ", " + y + ")");
            
            // Update GUI if available
            try {
                if (Main.getGUI() != null) {
                    Main.getGUI().updateAgentPosition(getLocalName(), x, y);
                }
            } catch (Exception e) {
                // GUI may not be initialized yet
            }
            
            // Informer le vaisseau de la nouvelle position
            sendPositionUpdate();
        } else {
            // If direct movement is blocked, try alternative paths
            occupiedCells.add(currentPos);
            
            if (occupiedCells.contains(newPos)) {
                System.out.println("Robot " + getLocalName() + " collision avoided at (" + newX + ", " + newY + "), trying alternative path");
            } else if (!isValidPosition(newX, newY)) {
                System.out.println("Robot " + getLocalName() + " bounds violation prevented at (" + newX + ", " + newY + ")");
            } else if (isObstacle(newX, newY)) {
                System.out.println("Robot " + getLocalName() + " obstacle detected at (" + newX + ", " + newY + "), trying alternative path");
            }
            
            // Try alternative movement directions to avoid getting stuck
            if (!tryAlternativeMovement(targetX, targetY)) {
                // If no alternative movement possible, clear target
                currentTarget = null;
                System.out.println("Robot " + getLocalName() + " no alternative path found, clearing target");
            }
        }
    }
    
    private boolean tryAlternativeMovement(int targetX, int targetY) {
        String currentPos = x + "," + y;
        occupiedCells.remove(currentPos);
        
        // Try all 4 directions to find a valid move
        int[][] directions = {{1,0}, {-1,0}, {0,1}, {0,-1}}; // right, left, down, up
        
        for (int[] dir : directions) {
            int newX = x + dir[0];
            int newY = y + dir[1];
            String newPos = newX + "," + newY;
            
            if (isValidPosition(newX, newY) && !isObstacle(newX, newY) && !occupiedCells.contains(newPos)) {
                x = newX;
                y = newY;
                occupiedCells.add(newPos);
                System.out.println("Robot " + getLocalName() + " alternative movement to (" + x + ", " + y + ")");
                
                // Update GUI
                try {
                    if (Main.getGUI() != null) {
                        Main.getGUI().updateAgentPosition(getLocalName(), x, y);
                    }
                } catch (Exception e) {
                    // GUI may not be initialized yet
                }
                
                sendPositionUpdate();
                return true;
            }
        }
        
        // No alternative movement found
        occupiedCells.add(currentPos);
        return false;
    }
    
    private boolean isValidPosition(int x, int y) {
        boolean valid = x >= 0 && x <= maxX && y >= 0 && y <= maxY;
        if (!valid) {
            System.out.println("Robot " + getLocalName() + " INVALID POSITION CHECK: (" + x + ", " + y + ") - maxX=" + maxX + ", maxY=" + maxY);
        }
        return valid;
    }
    
    private boolean isObstacle(int x, int y) {
        // Vérifier les obstacles connus
        for (ObstacleLocation obstacle : knownObstacles) {
            if (obstacle.x == x && obstacle.y == y) {
                return true;
            }
        }
        return false;
    }
    
    private boolean hasMine(int x, int y) {
        // Vérifier les mines connues
        for (MineLocation mine : knownMines) {
            if (mine.x == x && mine.y == y && mine.stones > 0) {
                return true;
            }
        }
        return false;
    }
    
    private int getMineStones(int x, int y) {
        for (MineLocation mine : knownMines) {
            if (mine.x == x && mine.y == y) {
                return mine.stones;
            }
        }
        return 0;
    }
    
    private void updateMine(int x, int y, int newStones) {
        for (MineLocation mine : knownMines) {
            if (mine.x == x && mine.y == y) {
                mine.stones = newStones;
                break;
            }
        }
    }
    
    private void addKnownMine(int x, int y, int stones) {
        // Vérifier si on connaît déjà cette mine
        for (MineLocation mine : knownMines) {
            if (mine.x == x && mine.y == y) {
                mine.stones = stones;
                return;
            }
        }
        knownMines.add(new MineLocation(x, y, stones));
    }
    
    private void updateMothershipLocation(int x, int y, int signalStrength) {
        if (nearestMothership == null || signalStrength > nearestMothership.signalStrength) {
            nearestMothership = new MothershipLocation(x, y, signalStrength);
        }
    }
    
    private void sendPositionUpdate() {
        ACLMessage position = new ACLMessage(ACLMessage.INFORM);
        position.setContent("POSITION:" + x + ":" + y);
        position.addReceiver(getAID("Mothership1"));
        position.addReceiver(getAID("Mothership2"));
        send(position);
    }
    
    private void broadcastMineInfo(int x, int y, int stones) {
        ACLMessage mineInfo = new ACLMessage(ACLMessage.INFORM);
        mineInfo.setContent("MINE_INFO:" + x + ":" + y + ":" + stones);
        mineInfo.addReceiver(getAID("Robot1"));
        mineInfo.addReceiver(getAID("Robot2"));
        mineInfo.addReceiver(getAID("Robot3"));
        send(mineInfo);
    }
    
    // Classes pour stocker les informations
    class MineLocation {
        int x, y, stones;
        
        public MineLocation(int x, int y, int stones) {
            this.x = x;
            this.y = y;
            this.stones = stones;
        }
    }
    
    class ObstacleLocation {
        int x, y;
        
        public ObstacleLocation(int x, int y) {
            this.x = x;
            this.y = y;
        }
    }
    
    class MothershipLocation {
        int x, y, signalStrength;
        
        public MothershipLocation(int x, int y, int signalStrength) {
            this.x = x;
            this.y = y;
            this.signalStrength = signalStrength;
        }
    }
}
