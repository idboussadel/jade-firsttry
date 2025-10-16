import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.core.behaviours.TickerBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.lang.acl.UnreadableException;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class MothershipAgent extends Agent {
    // Beliefs (Croyances)
    private int x, y;
    private List<RobotInfo> knownRobots;
    private int collectedStones;
    private boolean signalActive;
    
    // Desires (Désirs)
    private boolean desireToCollectStones = true;
    private boolean desireToGuideRobots = true;
    
    // Intentions (Intentions)
    private boolean intentionToEmitSignal = true;
    private boolean intentionToCoordinateRobots = true;
    
    protected void setup() {
        Object[] args = getArguments();
        if (args != null && args.length >= 2) {
            this.x = (Integer) args[0];
            this.y = (Integer) args[1];
        }
        
        this.knownRobots = new ArrayList<>();
        this.collectedStones = 0;
        this.signalActive = true;
        
        System.out.println("Mothership " + getLocalName() + " initialisée à la position (" + x + ", " + y + ")");
        
        // Comportement pour émettre le signal de guidage
        addBehaviour(new SignalEmissionBehaviour(this, 2000));
        
        // Comportement pour recevoir les messages des robots
        addBehaviour(new MessageReceivingBehaviour());
        
        // Comportement pour coordonner les robots
        addBehaviour(new RobotCoordinationBehaviour());
    }
    
    // Comportement pour émettre le signal de guidage
    class SignalEmissionBehaviour extends TickerBehaviour {
        public SignalEmissionBehaviour(Agent a, long period) {
            super(a, period);
        }
        
        protected void onTick() {
            if (intentionToEmitSignal && signalActive) {
                // Émettre un signal de guidage
                ACLMessage signal = new ACLMessage(ACLMessage.INFORM);
                signal.setContent("SIGNAL:" + x + ":" + y + ":" + getSignalStrength());
                signal.addReceiver(getAID("Robot1"));
                signal.addReceiver(getAID("Robot2"));
                signal.addReceiver(getAID("Robot3"));
                send(signal);
                
                System.out.println("Mothership " + getLocalName() + " émet un signal de guidage");
            }
        }
        
        private int getSignalStrength() {
            // Le signal est plus fort quand on est plus proche
            return 100; // Force maximale pour simplifier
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
                
                if (content.startsWith("POSITION:")) {
                    // Mettre à jour la position d'un robot
                    String[] parts = content.split(":");
                    int robotX = Integer.parseInt(parts[1]);
                    int robotY = Integer.parseInt(parts[2]);
                    updateRobotPosition(sender, robotX, robotY);
                    
                } else if (content.startsWith("STONES_COLLECTED:")) {
                    // Un robot a collecté des pierres
                    String[] parts = content.split(":");
                    int stones = Integer.parseInt(parts[1]);
                    collectedStones += stones;
                    System.out.println("Mothership " + getLocalName() + " a reçu " + stones + " pierres de " + sender);
                    
                } else if (content.startsWith("MINE_FOUND:")) {
                    // Un robot a trouvé une mine
                    String[] parts = content.split(":");
                    int mineX = Integer.parseInt(parts[1]);
                    int mineY = Integer.parseInt(parts[2]);
                    int stones = Integer.parseInt(parts[3]);
                    System.out.println("Robot " + sender + " a trouvé une mine à (" + mineX + ", " + mineY + ") avec " + stones + " pierres");
                }
            } else {
                block();
            }
        }
    }
    
    // Comportement pour coordonner les robots
    class RobotCoordinationBehaviour extends TickerBehaviour {
        public RobotCoordinationBehaviour() {
            super(MothershipAgent.this, 5000);
        }
        
        protected void onTick() {
            if (intentionToCoordinateRobots) {
                // Envoyer des instructions de coordination
                for (RobotInfo robot : knownRobots) {
                    if (robot.needsGuidance) {
                        sendGuidanceToRobot(robot);
                    }
                }
            }
        }
    }
    
    private void updateRobotPosition(String robotName, int x, int y) {
        // Mettre à jour ou ajouter les informations du robot
        RobotInfo robot = findRobot(robotName);
        if (robot == null) {
            robot = new RobotInfo(robotName, x, y);
            knownRobots.add(robot);
        } else {
            robot.x = x;
            robot.y = y;
        }
        
        // Calculer la distance pour déterminer si le robot a besoin de guidance
        double distance = Math.sqrt(Math.pow(x - this.x, 2) + Math.pow(y - this.y, 2));
        robot.needsGuidance = distance > 3; // Besoin de guidance si trop loin
    }
    
    private RobotInfo findRobot(String name) {
        for (RobotInfo robot : knownRobots) {
            if (robot.name.equals(name)) {
                return robot;
            }
        }
        return null;
    }
    
    private void sendGuidanceToRobot(RobotInfo robot) {
        ACLMessage guidance = new ACLMessage(ACLMessage.INFORM);
        guidance.setContent("GUIDANCE:" + x + ":" + y);
        guidance.addReceiver(getAID(robot.name));
        send(guidance);
        
        System.out.println("Mothership " + getLocalName() + " envoie des instructions à " + robot.name);
    }
    
    // Classe pour stocker les informations des robots
    class RobotInfo implements Serializable {
        String name;
        int x, y;
        boolean needsGuidance;
        
        public RobotInfo(String name, int x, int y) {
            this.name = name;
            this.x = x;
            this.y = y;
            this.needsGuidance = true;
        }
    }
}
