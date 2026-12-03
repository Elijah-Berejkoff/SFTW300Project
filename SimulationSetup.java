import java.util.ArrayList;
import java.util.List;

/**
 * Creates the population of agents from the settings before a run (Setup layer).
 */
public class SimulationSetup {
    private boolean initialized;
    private List<Agent> agents;
    SimulationSettings settings;

    public SimulationSetup(SimulationSettings settings) {
        this.initialized = false;
        this.agents = new ArrayList<>();
        this.settings = settings;
    }

    public boolean initialize() {
        if (this.settings == null || !this.settings.validateSettings()) {
            return false;
        }
        int population = (int) this.settings.getParameters("populationSize");
        double initialResources = this.settings.getParameters("initialResources");

        // Round the proportions to whole agents; whoever is left over is Reciprocal
        int altruisticCount = (int) Math.round(population * this.settings.getParameters("altruisticProportion"));
        int selfishCount = (int) Math.round(population * this.settings.getParameters("selfishProportion"));
        altruisticCount = Math.min(altruisticCount, population);
        selfishCount = Math.min(selfishCount, population - altruisticCount);
        if (this.settings.getParameters("reciprocalProportion") == 0) {
            // No reciprocal agents requested: give rounding leftovers to the selfish group
            selfishCount = population - altruisticCount;
        }

        this.agents = new ArrayList<>();
        for (int i = 0; i < population; i++) {
            String behavior;
            if (i < altruisticCount) {
                behavior = Agent.ALTRUIST;
            } else if (i < altruisticCount + selfishCount) {
                behavior = Agent.SELFISH;
            } else {
                behavior = Agent.RECIPROCAL;
            }
            this.agents.add(new Agent(i, behavior, initialResources));
        }
        this.initialized = true;
        return true;
    }

    public boolean initializeSimulation() {
        return this.initialize();
    }

    public void resetPopulation() {
        this.agents = new ArrayList<>();
        this.initialized = false;
    }

    public boolean isInitialized() {
        return this.initialized;
    }

    public List<Agent> getAgents() {
        return this.agents;
    }

    public SimulationSettings getSettings() {
        return this.settings;
    }
}
