/**
 * One individual in the population (Game Logic layer).
 *
 * Behavior types:
 *   Altruist   - helps every partner it can afford to help.
 *   Selfish    - never helps anyone.
 *   Reciprocal - helps partners with a good reputation (partners who have helped
 *                at least half the time, or who have no history yet).
 *
 * Resource threshold: no agent will help if paying the cost would leave it with
 * zero resources or less. This is the point where an agent makes a "selfish"
 * survival decision instead of a cooperative one.
 */
public class Agent {
	public static final String ALTRUIST = "Altruist";
	public static final String SELFISH = "Selfish";
	public static final String RECIPROCAL = "Reciprocal";

	public static final String COOPERATE = "Cooperate";
	public static final String DEFECT = "Defect";

	/** Score bonus for each time an agent helped someone else. */
	public static final double COOPERATION_SCORE_BONUS = 2.0;

	private int agentID;
	private String behaviorType;
	private boolean isAlive;
	private double resources;
	private int cooperationCount;   // times this agent helped a partner
	private int interactionCount;   // times this agent was paired with a partner
	private int helpReceivedCount;  // times a partner helped this agent
	private double individualScore;

	public Agent(int agentID, String behaviorType, double resources) {
		this.agentID = agentID;
		this.behaviorType = behaviorType;
		this.isAlive = resources > 0;
		this.resources = resources;
		this.cooperationCount = 0;
		this.interactionCount = 0;
		this.helpReceivedCount = 0;
		this.individualScore = 0.0;
	}

	/**
	 * Pairs this agent with another. Both decide at the same time, then the
	 * cost of helping and benefit of receiving help are applied.
	 *
	 * @return the number of cooperative acts in this interaction (0, 1 or 2)
	 */
	public int interact(Agent other, double cost, double benefit) {
		if (other == null || other == this || !this.isAlive || !other.isAlive) {
			return 0;
		}

		// Decide before anyone's resources change so the choices are simultaneous
		String myChoice = this.decideBehavior(other, cost);
		String otherChoice = other.decideBehavior(this, cost);

		this.interactionCount++;
		other.interactionCount++;

		int cooperations = 0;
		if (COOPERATE.equals(myChoice)) {
			this.giveHelp(other, cost, benefit);
			cooperations++;
		}
		if (COOPERATE.equals(otherChoice)) {
			other.giveHelp(this, cost, benefit);
			cooperations++;
		}
		return cooperations;
	}

	/** Decides whether to help the given partner, returning COOPERATE or DEFECT. */
	public String decideBehavior(Agent partner, double cost) {
		if (!canAffordToHelp(cost)) {
			return DEFECT;
		}
		if (ALTRUIST.equals(this.behaviorType)) {
			return COOPERATE;
		}
		if (RECIPROCAL.equals(this.behaviorType)) {
			return partner.hasGoodReputation() ? COOPERATE : DEFECT;
		}
		return DEFECT; // Selfish
	}

	/** True if helping would still leave this agent with resources above zero. */
	public boolean canAffordToHelp(double cost) {
		return this.resources - cost > 0;
	}

	/** A partner with no history gets the benefit of the doubt. */
	public boolean hasGoodReputation() {
		if (this.interactionCount == 0) {
			return true;
		}
		return getCooperationRate() >= 0.5;
	}

	/** Fraction of this agent's interactions in which it helped its partner. */
	public double getCooperationRate() {
		if (this.interactionCount == 0) {
			return 0.0;
		}
		return (double) this.cooperationCount / this.interactionCount;
	}

	/** This agent pays the cost of helping and the receiver gains the benefit. */
	public void giveHelp(Agent receiver, double cost, double benefit) {
		this.updateResources(-cost);
		receiver.updateResources(benefit);
		this.cooperationCount++;
		receiver.helpReceivedCount++;
	}

	public void updateResources(double amount) {
		this.resources += amount;
	}

	/** Updates and returns whether the agent still has resources left. */
	public boolean checkSurvival() {
		this.isAlive = this.resources > 0.0;
		return this.isAlive;
	}

	public double calculateScore() {
		this.individualScore = this.resources + (this.cooperationCount * COOPERATION_SCORE_BONUS);
		return this.individualScore;
	}

	public int getAgentID() {
		return this.agentID;
	}

	public String getBehavior() {
		return this.behaviorType;
	}

	public double getResources() {
		return this.resources;
	}

	public boolean isAlive() {
		return this.isAlive;
	}

	public int getCooperationCount() {
		return this.cooperationCount;
	}

	public int getInteractionCount() {
		return this.interactionCount;
	}

	public int getHelpReceivedCount() {
		return this.helpReceivedCount;
	}
}
