import java.util.List;

/**
 * Coordinates the program (GUI and Run Control layer). The UserInterface only
 * talks to this class; this class talks to every other layer.
 */
public class RunController {
	private SimulationSettings settings;
	private SimulationSetup setup;
	private Simulation simulation;
	private ResultsProcessor resultsProcessor;
	private FileManager fileManager;
	private volatile boolean simulationRunning;
	private String lastMessage;

	public RunController() {
		this.settings = new SimulationSettings();
		this.setup = new SimulationSetup(this.settings);
		this.resultsProcessor = new ResultsProcessor();
		this.fileManager = new FileManager();
		this.simulationRunning = false;
	}

	/**
	 * Checks the parameters and builds a new population and Simulation.
	 * Returns false (with getLastMessage() explaining why) if the run cannot start.
	 * Call runSimulation() afterwards to actually run it.
	 */
	public boolean startSimulation() {
		if (this.simulationRunning) {
			lastMessage = "A simulation is already running.";
			return false;
		}
		if (!validateParameters()) {
			lastMessage = String.join("\n", getValidationErrors());
			return false;
		}
		// Use a copy so changing settings later does not change this run or its saved results
		SimulationSettings runSettings = new SimulationSettings(this.settings);
		this.setup = new SimulationSetup(runSettings);
		if (!this.setup.initializeSimulation()) {
			lastMessage = "The population could not be created from these settings.";
			return false;
		}
		this.simulation = new Simulation(this.setup.getAgents(), runSettings);
		this.resultsProcessor.clearResults();
		lastMessage = "Simulation ready";
		return true;
	}

	/**
	 * Runs the simulation prepared by startSimulation(). This can take a while,
	 * so the GUI calls it from a background thread. Returns true if it finished
	 * (including when stopped early by the user).
	 */
	public boolean runSimulation() {
		if (this.simulation == null) {
			lastMessage = "No simulation has been prepared.";
			return false;
		}
		this.simulationRunning = true;
		try {
			this.simulation.runSimulation();
			this.resultsProcessor.setSimulation(this.simulation, this.simulation.getSettings());
			lastMessage = this.simulation.getEndReason();
			return true;
		} catch (IllegalStateException e) {
			lastMessage = "Simulation error: " + e.getMessage();
			return false;
		} catch (OutOfMemoryError e) {
			this.simulation = null;
			lastMessage = "The computer ran out of memory. Try a smaller population.";
			return false;
		} finally {
			this.simulationRunning = false;
		}
	}

	public void reqStopSimulation() {
		if (this.simulationRunning && this.simulation != null) {
			this.simulation.stopSimulation();
		}
	}

	/** Settings are edited directly through getSettings(); this re-checks them. */
	public void updateSettings() {
		validateParameters();
	}

	public boolean validateParameters() {
		return this.settings != null && this.settings.validateSettings();
	}

	public List<String> getValidationErrors() {
		return this.settings.getValidationErrors();
	}

	public boolean hasResults() {
		return this.resultsProcessor.hasResults();
	}

	/** Results formatted for the screen. */
	public String getResultsDisplay() {
		return this.resultsProcessor.getResultsForDisplay();
	}

	/** Results exactly as they will be written to the file. */
	public String getResultsForExport() {
		return this.resultsProcessor.getResultsForExport();
	}

	/**
	 * Adds the latest results to the result file. If writing fails the results
	 * stay in memory so the user can try again.
	 */
	public boolean saveResults() {
		if (!hasResults()) {
			lastMessage = "There are no simulation results to save. Run a simulation first.";
			return false;
		}
		boolean saved = this.fileManager.appendResults(this.resultsProcessor.getResultsForExport());
		lastMessage = saved
				? "Results saved to " + this.fileManager.getAbsolutePath()
				: "Error saving results: " + this.fileManager.getLastErrorMessage();
		return saved;
	}

	public String loadResults() {
		String data = this.fileManager.loadResults();
		if (!this.fileManager.getOperationalStatus()) {
			lastMessage = this.fileManager.getLastErrorMessage();
		}
		return data;
	}

	/**
	 * Reads the saved result file and compares every run in it.
	 * Returns null (with getLastMessage() explaining why) if there is nothing to analyze.
	 */
	public String analyzeResults() {
		String data = this.fileManager.loadResults();
		if (!this.fileManager.getOperationalStatus()) {
			lastMessage = this.fileManager.getLastErrorMessage();
			return null;
		}
		String analysis = this.resultsProcessor.analyzeSavedResults(data);
		if (analysis == null) {
			lastMessage = "The result file " + this.fileManager.getAbsolutePath()
					+ " has no saved runs. Run a simulation and save it first.";
		}
		return analysis;
	}

	/**
	 * Clears the settings, the results held in memory and the result file.
	 * Returns false if the result file could not be cleared.
	 */
	public boolean resetData() {
		reqStopSimulation();
		this.simulation = null;
		this.settings.resetToDefaults();
		if (this.setup != null) {
			this.setup.resetPopulation();
		}
		this.resultsProcessor.clearResults();
		boolean fileCleared = this.fileManager.clearResults();
		lastMessage = fileCleared
				? "All data has been reset."
				: "Settings and results were reset, but the result file could not be cleared: "
						+ this.fileManager.getLastErrorMessage();
		return fileCleared;
	}

	public void returnToMainMenu() {
		reqStopSimulation();
	}

	public boolean isSimulationRunning() {
		return simulationRunning;
	}

	/** Round the current run has reached, for the progress display. */
	public int getCurrentRound() {
		return this.simulation == null ? 0 : this.simulation.getCurrentRound();
	}

	public String getResultFilePath() {
		return this.fileManager.getAbsolutePath();
	}

	public String getLastMessage() {
		return lastMessage;
	}

	public void setSettings(SimulationSettings settings) {
		this.settings = settings;
	}

	public SimulationSettings getSettings() {
		return settings;
	}
}
