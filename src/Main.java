import jade.core.Profile;
import jade.core.ProfileImpl;
import jade.core.Runtime;
import jade.wrapper.AgentContainer;
import jade.wrapper.AgentController;
import jade.wrapper.StaleProxyException;
import javax.swing.SwingUtilities;

public class Main {
    private static SimulationGUI gui;
    private static AgentContainer container;
    
    public static SimulationGUI getGUI() {
        return gui;
    }
    
    public static AgentContainer getContainer() {
        return container;
    }
    
    public static void main(String[] args) {
        // Initialiser JADE
        Runtime rt = Runtime.instance();
        Profile p = new ProfileImpl();
        p.setParameter(Profile.MAIN_HOST, "localhost");
        p.setParameter(Profile.GUI, "true");
        // Activer le sniffer (Profile.SNIF is not a constant in JADE API)
        p.setParameter("jade.core.Profile.SNIF", "true");
        
        container = rt.createMainContainer(p);
        
        try {
            // Créer l'interface graphique
            SwingUtilities.invokeLater(() -> {
                gui = new SimulationGUI(container);
            });
            
            // Attendre un peu pour que l'interface se charge
            Thread.sleep(2000);
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    public static void createAgents() throws StaleProxyException {
        // Créer 2 motherships at positions matching the GUI
        AgentController mothership1 = container.createNewAgent("Mothership1", "MothershipAgent", new Object[]{0, 5});
        AgentController mothership2 = container.createNewAgent("Mothership2", "MothershipAgent", new Object[]{9, 9});
        
        // Créer 3 agents robots
        AgentController agent1 = container.createNewAgent("Robot1", "RobotAgent", new Object[]{0, 0});
        AgentController agent2 = container.createNewAgent("Robot2", "RobotAgent", new Object[]{0, 1});
        AgentController agent3 = container.createNewAgent("Robot3", "RobotAgent", new Object[]{0, 2});
        
        // Démarrer les agents
        mothership1.start();
        mothership2.start();
        agent1.start();
        agent2.start();
        agent3.start();
        
        if (gui != null) {
            gui.logMessage("Agents créés et démarrés!");
        }
    }
}