import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import javax.swing.SwingUtilities;

/**
 * Runs the simulation (Game Logic layer). It never talks to the GUI or the
 * result file directly; RunController reads its results when it finishes.
 *
 * Each round:
 *   1. For each turn, agents are selected using the interaction rate, paired up
 *      at random, and each decides whether to help its partner (see Agent).
 *   2. Every surviving agent pays the living cost for the round.
 *   3. Agents with zero resources or less are removed from the game.
 *   4. Survivors gain the resource refresh amount.
 *   5. A summary of the round is recorded.
 */
public class Simulation {
    /** Resources every agent uses up each round just to survive. */
    public static final double LIVING_COST_PER_ROUND = 1.0;

    public static final String[] BEHAVIOR_TYPES = { Agent.ALTRUIST, Agent.SELFISH, Agent.RECIPROCAL };

    private List<Agent> agents;
    private SimulationSettings settings;
    private volatile int currentRound;
    private int currentTurn;
    private int totalInteractions;
    private int totalCooperations;
    private int roundInteractions;
    private int roundCooperations;
    private List<String> roundResults;
    private volatile boolean simulationRunning;
    private boolean stoppedByUser;
    private Random random;

    // Population trends, one entry per completed round
    private List<Integer> populationHistory;
    private Map<String, List<Integer>> behaviorHistory;
    private List<Double> averageResourceHistory;
    private List<Double> cooperationRateHistory;

    // Starting counts, used for survival rates
    private int initialPopulation;
    private Map<String, Integer> initialBehaviorCounts;

    public Simulation() {
        this.agents = new ArrayList<>();
        this.roundResults = new ArrayList<>();
        this.random = new Random();
        this.populationHistory = new ArrayList<>();
        this.behaviorHistory = new LinkedHashMap<>();
        for (String type : BEHAVIOR_TYPES) {
            this.behaviorHistory.put(type, new ArrayList<Integer>());
        }
        this.averageResourceHistory = new ArrayList<>();
        this.cooperationRateHistory = new ArrayList<>();
        this.initialBehaviorCounts = new LinkedHashMap<>();
    }

    public Simulation(List<Agent> agents, SimulationSettings settings) {
        this();
        this.agents = agents;
        this.settings = settings;
        recordInitialCounts();
    }

    /** Same as above but with a fixed random seed, so a run can be repeated exactly. */
    public Simulation(List<Agent> agents, SimulationSettings settings, long seed) {
        this(agents, settings);
        this.random = new Random(seed);
    }

    private void recordInitialCounts() {
        initialPopulation = agents == null ? 0 : agents.size();
        Map<String, Integer> counts = countBehaviors();
        initialBehaviorCounts.clear();
        initialBehaviorCounts.putAll(counts);
    }

    // Runs the given number of rounds; throws IllegalStateException if anything is wrong or missing
    public void runSimulation() {
        validateReadyToRun();

        currentRound = 0;
        totalInteractions = 0;
        totalCooperations = 0;
        roundResults.clear();
        populationHistory.clear();
        for (List<Integer> history : behaviorHistory.values()) {
            history.clear();
        }
        averageResourceHistory.clear();
        cooperationRateHistory.clear();
        recordInitialCounts();
        stoppedByUser = false;
        simulationRunning = true;

        while (shouldStartNextRound()) {
            currentRound++;
            executeRound();
        }

        simulationRunning = false;
    }

    // Runs 1 round; throws IllegalStateException if something is wrong
    public void executeRound() {
        validateReadyToRun();

        roundInteractions = 0;
        roundCooperations = 0;
        currentTurn = 0;
        while (shouldStartNextTurn()) {
            currentTurn++;
            executeTurn();
        }

        applyLivingCost();
        population();
        refreshResources();
        recordRoundResults();
    }

    // Checks that everything needed to run is there
    private void validateReadyToRun() {
        if (settings == null) {
            throw new IllegalStateException("Simulation settings have not been provided.");
        }
        if (agents == null) {
            throw new IllegalStateException("Simulation agents have not been provided.");
        }
        if (getNumberOfRounds() <= 0) {
            throw new IllegalStateException(
                    "Number of rounds must be positive, but was " + getNumberOfRounds() + ".");
        }
        if (getNumberOfTurns() <= 0) {
            throw new IllegalStateException(
                    "Number of turns must be positive, but was " + getNumberOfTurns() + ".");
        }
    }

    private boolean shouldStartNextRound() {
        boolean roundsRemain = currentRound < getNumberOfRounds();
        return simulationRunning && roundsRemain && hasRemainingAgents();
    }

    private boolean shouldStartNextTurn() {
        boolean turnsRemain = currentTurn < getNumberOfTurns();
        return simulationRunning && turnsRemain && hasRemainingAgents();
    }

    private boolean hasRemainingAgents() {
        return !agents.isEmpty();
    }

    // SimulationSettings fields are private, so read them through getParameters
    public int getNumberOfRounds() {
        return (int) settings.getParameters("numberOfRounds");
    }

    public int getNumberOfTurns() {
        return (int) settings.getParameters("numberOfTurns");
    }

    // One turn: selected agents pair up and interact
    public void executeTurn() {
        agentInteractions();
    }

    // Selects the agents that will interact this turn based on the interaction probability
    public List<Agent> selectAgents() {
        double interactionProbability = settings.getParameters("interactionProbability");
        List<Agent> selected = new ArrayList<>();
        for (Agent agent : agents) {
            if (random.nextDouble() < interactionProbability) {
                selected.add(agent);
            }
        }
        Collections.shuffle(selected, random);
        return selected;
    }

    // Applies behaviors, cost of helping, and benefit of receiving help to the selected agents
    public void agentInteractions() {
        double helpCost = settings.getParameters("helpCost");
        double helpBenefit = settings.getParameters("helpBenefit");
        List<Agent> selected = selectAgents();

        // Pairs agents up two at a time; an odd agent out sits this turn out
        for (int i = 0; i + 1 < selected.size(); i += 2) {
            Agent first = selected.get(i);
            Agent second = selected.get(i + 1);
            int cooperations = first.interact(second, helpCost, helpBenefit);
            totalInteractions++;
            roundInteractions++;
            totalCooperations += cooperations;
            roundCooperations += cooperations;
        }
    }

    // Every agent uses up the living cost each round
    public void applyLivingCost() {
        for (Agent agent : agents) {
            agent.updateResources(-LIVING_COST_PER_ROUND);
        }
    }

    // Adds the resource refresh rate to every surviving agent
    public void refreshResources() {
        double refreshRate = settings.getParameters("resourceRefreshRate");
        for (Agent agent : agents) {
            agent.updateResources(refreshRate);
        }
    }

    // Manages the population: agents that ran out of resources are removed
    public void population() {
        agents.removeIf(agent -> !agent.checkSurvival());
    }

    private Map<String, Integer> countBehaviors() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String type : BEHAVIOR_TYPES) {
            counts.put(type, 0);
        }
        if (agents != null) {
            for (Agent agent : agents) {
                Integer count = counts.get(agent.getBehavior());
                counts.put(agent.getBehavior(), count == null ? 1 : count + 1);
            }
        }
        return counts;
    }

    // Saves a one-line summary of the round plus trend data for the ResultsProcessor
    public void recordRoundResults() {
        Map<String, Integer> counts = countBehaviors();
        double totalResources = 0;
        for (Agent agent : agents) {
            totalResources += agent.getResources();
        }
        double averageResources = agents.isEmpty() ? 0 : totalResources / agents.size();
        double roundCooperationRate = roundInteractions == 0 ? 0
                : (double) roundCooperations / (roundInteractions * 2);

        populationHistory.add(agents.size());
        for (String type : BEHAVIOR_TYPES) {
            behaviorHistory.get(type).add(counts.get(type));
        }
        averageResourceHistory.add(averageResources);
        cooperationRateHistory.add(roundCooperationRate);

        roundResults.add(String.format(Locale.US,
                "Round %d: population=%d, altruists=%d, selfish=%d, reciprocal=%d, "
                        + "interactions=%d, cooperations=%d, cooperationRate=%.2f%%, avgResources=%.2f",
                currentRound, agents.size(),
                counts.get(Agent.ALTRUIST), counts.get(Agent.SELFISH), counts.get(Agent.RECIPROCAL),
                roundInteractions, roundCooperations, roundCooperationRate * 100, averageResources));
    }

    /** Asks the run to stop after the current turn. Safe to call from another thread. */
    public void stopSimulation() {
        if (simulationRunning) {
            stoppedByUser = true;
        }
        simulationRunning = false;
    }

    /** Explains why the run ended. */
    public String getEndReason() {
        if (stoppedByUser) {
            return "Stopped by user";
        }
        if (agents.isEmpty()) {
            return "Population died out";
        }
        if (currentRound >= getNumberOfRounds()) {
            return "All rounds completed";
        }
        return "Not finished";
    }

    // Returns round-by-round results for the ResultsProcessor
    public List<String> getRoundResults() {
        return roundResults;
    }

    public List<Agent> getAgents() {
        return agents;
    }

    public SimulationSettings getSettings() {
        return settings;
    }

    public int getCurrentRound() {
        return currentRound;
    }

    public int getTotalInteractions() {
        return totalInteractions;
    }

    public int getTotalCooperations() {
        return totalCooperations;
    }

    public boolean isSimulationRunning() {
        return simulationRunning;
    }

    public boolean wasStoppedByUser() {
        return stoppedByUser;
    }

    public int getInitialPopulation() {
        return initialPopulation;
    }

    public int getInitialBehaviorCount(String type) {
        Integer count = initialBehaviorCounts.get(type);
        return count == null ? 0 : count;
    }

    public List<Integer> getPopulationHistory() {
        return populationHistory;
    }

    public List<Integer> getBehaviorHistory(String type) {
        List<Integer> history = behaviorHistory.get(type);
        return history == null ? new ArrayList<Integer>() : history;
    }

    public List<Double> getAverageResourceHistory() {
        return averageResourceHistory;
    }

    public List<Double> getCooperationRateHistory() {
        return cooperationRateHistory;
    }

    // Program entry point: opens the GUI
    public static void main(String[] args) {
        SwingUtilities.invokeLater(UserInterface::new);
    }
}
