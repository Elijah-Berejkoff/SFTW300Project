import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Turns raw simulation data into results people can read (Results Processing layer).
 * Also analyzes the saved result file so several runs can be compared (UC4).
 */
public class ResultsProcessor {
   public static final String RUN_START = "==================== SIMULATION RUN ====================";
   public static final String RUN_END = "====================== END OF RUN ======================";

   /** How many round lines to show on screen before sampling (the saved file keeps all). */
   private static final int MAX_DISPLAYED_ROUNDS = 25;

   private Simulation simulation;
   private SimulationSettings settings;

   public void setSimulation(Simulation simulation, SimulationSettings settings) {
      this.simulation = simulation;
      this.settings = settings;
   }

   /** True if a completed run is available to display or save. */
   public boolean hasResults() {
      return simulation != null && settings != null && !simulation.getRoundResults().isEmpty();
   }

   // ---------------------------------------------------------------- calculations

   /** Fraction of possible helping acts that actually happened (2 chances per interaction). */
   public double calculateCooperationRate() {
      if (simulation == null || simulation.getTotalInteractions() == 0) {
         return 0;
      }
      return (double) simulation.getTotalCooperations() / (simulation.getTotalInteractions() * 2.0);
   }

   public double calculateSurvivalRate() {
      if (simulation == null || simulation.getInitialPopulation() == 0) {
         return 0;
      }
      return (double) simulation.getAgents().size() / simulation.getInitialPopulation();
   }

   /** Survival rate for one behavior type, or -1 if the run started with none of that type. */
   public double calculateSurvivalRate(String behaviorType) {
      if (simulation == null) {
         return -1;
      }
      int initial = simulation.getInitialBehaviorCount(behaviorType);
      if (initial == 0) {
         return -1;
      }
      return (double) countSurvivors(behaviorType) / initial;
   }

   private int countSurvivors(String behaviorType) {
      int count = 0;
      for (Agent agent : simulation.getAgents()) {
         if (behaviorType.equals(agent.getBehavior())) {
            count++;
         }
      }
      return count;
   }

   public List<Double> calculateResourceDistribution() {
      List<Double> resources = new ArrayList<>();
      if (simulation == null) {
         return resources;
      }
      for (Agent agent : simulation.getAgents()) {
         resources.add(agent.getResources());
      }
      return resources;
   }

   public List<Double> calculateIndividualScores() {
      List<Double> scores = new ArrayList<>();
      if (simulation == null) {
         return scores;
      }
      for (Agent agent : simulation.getAgents()) {
         scores.add(agent.calculateScore());
      }
      return scores;
   }

   public double calculateGroupScores() {
      double groupScore = 0;
      for (double score : calculateIndividualScores()) {
         groupScore += score;
      }
      return groupScore;
   }

   private double averageOf(List<Double> values) {
      if (values.isEmpty()) {
         return 0;
      }
      double total = 0;
      for (double value : values) {
         total += value;
      }
      return total / values.size();
   }

   private double medianOf(List<Double> values) {
      if (values.isEmpty()) {
         return 0;
      }
      List<Double> sorted = new ArrayList<>(values);
      Collections.sort(sorted);
      int middle = sorted.size() / 2;
      if (sorted.size() % 2 == 0) {
         return (sorted.get(middle - 1) + sorted.get(middle)) / 2.0;
      }
      return sorted.get(middle);
   }

   /** Average resources, score and help given/received for each behavior type among survivors. */
   public String summarizeBehaviorOutcomes() {
      if (simulation == null) {
         return "No simulation data available.";
      }
      StringBuilder text = new StringBuilder();
      text.append(String.format(Locale.US, "%-11s %7s %9s %9s %12s %10s %10s%n",
            "Behavior", "Start", "Survived", "Survival", "Avg resource", "Avg score", "Avg helped"));
      for (String type : Simulation.BEHAVIOR_TYPES) {
         int start = simulation.getInitialBehaviorCount(type);
         int survived = countSurvivors(type);
         double resources = 0;
         double score = 0;
         double helped = 0;
         for (Agent agent : simulation.getAgents()) {
            if (type.equals(agent.getBehavior())) {
               resources += agent.getResources();
               score += agent.calculateScore();
               helped += agent.getCooperationCount();
            }
         }
         double survival = calculateSurvivalRate(type);
         text.append(String.format(Locale.US, "%-11s %7d %9d %9s %12s %10s %10s%n",
               type, start, survived,
               survival < 0 ? "n/a" : format(survival * 100) + "%",
               survived == 0 ? "-" : format(resources / survived),
               survived == 0 ? "-" : format(score / survived),
               survived == 0 ? "-" : format(helped / survived)));
      }
      return text.toString();
   }

   public List<String> calculatePopulationTrends() {
      if (simulation == null) {
         return new ArrayList<>();
      }
      return simulation.getRoundResults();
   }

   /** Short description of how the population changed over the run. */
   private String describeTrend() {
      List<Integer> history = simulation.getPopulationHistory();
      if (history.isEmpty()) {
         return "No rounds were completed.";
      }
      int start = simulation.getInitialPopulation();
      int end = history.get(history.size() - 1);
      int lowest = Collections.min(history);
      int lowestRound = history.indexOf(lowest) + 1;
      String direction = end > start ? "grew" : end < start ? "shrank" : "stayed the same";
      StringBuilder text = new StringBuilder();
      text.append("Population ").append(direction).append(" from ").append(start)
            .append(" to ").append(end).append(".\n");
      if (lowest < end) {
         text.append("Lowest population was ").append(lowest).append(" in round ").append(lowestRound).append(".\n");
      }
      for (String type : Simulation.BEHAVIOR_TYPES) {
         List<Integer> typeHistory = simulation.getBehaviorHistory(type);
         int typeStart = simulation.getInitialBehaviorCount(type);
         if (typeStart == 0) {
            continue;
         }
         int typeEnd = typeHistory.get(typeHistory.size() - 1);
         if (typeEnd == 0) {
            int extinctRound = typeHistory.indexOf(0) + 1;
            text.append(type).append(" agents died out in round ").append(extinctRound).append(".\n");
         }
      }
      return text.toString();
   }

   // ---------------------------------------------------------------- display and export

   public String generateSummary() {
      if (simulation == null || settings == null) {
         return "No simulation data available.";
      }
      List<Double> resources = calculateResourceDistribution();
      StringBuilder summary = new StringBuilder();
      summary.append("Simulation Results\n");
      summary.append("-------------------------\n");
      summary.append("End reason: ").append(simulation.getEndReason()).append("\n");
      summary.append("Rounds completed: ").append(simulation.getCurrentRound())
            .append(" of ").append(simulation.getNumberOfRounds()).append("\n");
      summary.append("Starting population: ").append(simulation.getInitialPopulation()).append("\n");
      summary.append("Final population: ").append(simulation.getAgents().size()).append("\n");
      summary.append("Survival rate: ").append(format(calculateSurvivalRate() * 100)).append("%\n");
      summary.append("Cooperation rate: ").append(format(calculateCooperationRate() * 100)).append("%\n");
      summary.append("Total interactions: ").append(simulation.getTotalInteractions()).append("\n");
      summary.append("Total cooperations: ").append(simulation.getTotalCooperations()).append("\n");
      summary.append("Group score: ").append(format(calculateGroupScores())).append("\n");
      summary.append("Average resources: ").append(format(averageOf(resources))).append("\n");
      summary.append("Median resources: ").append(format(medianOf(resources))).append("\n");
      summary.append("Min resources: ").append(resources.isEmpty() ? "0.00" : format(Collections.min(resources))).append("\n");
      summary.append("Max resources: ").append(resources.isEmpty() ? "0.00" : format(Collections.max(resources))).append("\n");
      for (String type : Simulation.BEHAVIOR_TYPES) {
         double rate = calculateSurvivalRate(type);
         summary.append(type).append(" survival rate: ")
               .append(rate < 0 ? "n/a" : format(rate * 100) + "%").append("\n");
      }
      summary.append("\nBehavioral Outcomes\n");
      summary.append("-------------------------\n");
      summary.append(summarizeBehaviorOutcomes());
      summary.append("\nPopulation Trend\n");
      summary.append("-------------------------\n");
      summary.append(describeTrend());
      return summary.toString();
   }

   /** Summary plus settings and a sample of the round-by-round results, for the screen. */
   public String getResultsForDisplay() {
      if (simulation == null || settings == null) {
         return "No simulation data available.";
      }
      StringBuilder text = new StringBuilder();
      text.append(generateSummary());
      text.append("\nSimulation Parameters\n");
      text.append("-------------------------\n");
      text.append(settings.getSettingsSummary());
      text.append("Living cost per round: ").append(format(Simulation.LIVING_COST_PER_ROUND)).append("\n");
      text.append("\nRound Results\n");
      text.append("-------------------------\n");
      List<String> rounds = simulation.getRoundResults();
      if (rounds.size() <= MAX_DISPLAYED_ROUNDS) {
         for (String round : rounds) {
            text.append(round).append("\n");
         }
      } else {
         // Show evenly spaced rounds, always including the first and last
         text.append("(Showing ").append(MAX_DISPLAYED_ROUNDS).append(" of ").append(rounds.size())
               .append(" rounds. Save to file to keep every round.)\n");
         int lastShown = -1;
         for (int i = 0; i < MAX_DISPLAYED_ROUNDS; i++) {
            int index = (int) Math.round(i * (rounds.size() - 1) / (double) (MAX_DISPLAYED_ROUNDS - 1));
            if (index != lastShown) {
               text.append(rounds.get(index)).append("\n");
               lastShown = index;
            }
         }
      }
      return text.toString();
   }

   /** Full text written to the result file: parameters, summary statistics and every round. */
   public String getResultsForExport() {
      if (simulation == null || settings == null) {
         return "No simulation data available.";
      }
      String timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
      StringBuilder results = new StringBuilder();
      results.append(RUN_START).append("\n");
      results.append("Saved: ").append(timestamp).append("\n\n");
      results.append("Simulation Parameters\n");
      results.append("-------------------------\n");
      results.append(settings.getSettingsSummary());
      results.append("Living cost per round: ").append(format(Simulation.LIVING_COST_PER_ROUND)).append("\n\n");
      results.append(generateSummary()).append("\n");
      results.append("Round Results\n");
      results.append("------------------------\n");
      for (String round : simulation.getRoundResults()) {
         results.append(round).append("\n");
      }
      results.append(RUN_END).append("\n\n");
      return results.toString();
   }

   // ---------------------------------------------------------------- analysis of saved runs

   /**
    * Reads every run saved in the result file and compares them. Returns null if
    * the text contains no saved runs.
    */
   public String analyzeSavedResults(String fileContents) {
      List<Map<String, String>> runs = parseSavedRuns(fileContents);
      if (runs.isEmpty()) {
         return null;
      }

      StringBuilder text = new StringBuilder();
      text.append("Analysis of Saved Results\n");
      text.append("-------------------------\n");
      text.append("Runs found: ").append(runs.size()).append("\n\n");

      text.append(String.format(Locale.US, "%-4s %-19s %6s %7s %7s %7s %6s %7s %9s %9s %8s%n",
            "Run", "Saved", "Pop", "Altr", "Self", "Recip", "Cost", "Benefit",
            "Survival", "Coop", "AvgRes"));
      for (int i = 0; i < runs.size(); i++) {
         Map<String, String> run = runs.get(i);
         text.append(String.format(Locale.US, "%-4d %-19s %6s %7s %7s %7s %6s %7s %9s %9s %8s%n",
               i + 1,
               value(run, "Saved"),
               value(run, "Population size"),
               value(run, "Altruistic proportion"),
               value(run, "Selfish proportion"),
               value(run, "Reciprocal proportion"),
               value(run, "Cost of helping"),
               value(run, "Benefit of helping"),
               value(run, "Survival rate"),
               value(run, "Cooperation rate"),
               value(run, "Average resources")));
      }

      text.append("\nSurvival by behavior\n");
      text.append(String.format(Locale.US, "%-4s %10s %10s %11s %-22s%n",
            "Run", "Altruist", "Selfish", "Reciprocal", "End reason"));
      for (int i = 0; i < runs.size(); i++) {
         Map<String, String> run = runs.get(i);
         text.append(String.format(Locale.US, "%-4d %10s %10s %11s %-22s%n",
               i + 1,
               value(run, "Altruist survival rate"),
               value(run, "Selfish survival rate"),
               value(run, "Reciprocal survival rate"),
               value(run, "End reason")));
      }

      text.append("\nFindings\n");
      text.append("-------------------------\n");
      appendBest(text, runs, "Survival rate", "Highest survival rate");
      appendBest(text, runs, "Cooperation rate", "Highest cooperation rate");
      appendBest(text, runs, "Average resources", "Highest average resources");
      appendBest(text, runs, "Group score", "Highest group score");

      double survivalSum = 0;
      double coopSum = 0;
      int counted = 0;
      for (Map<String, String> run : runs) {
         double survival = number(run, "Survival rate");
         double coop = number(run, "Cooperation rate");
         if (!Double.isNaN(survival) && !Double.isNaN(coop)) {
            survivalSum += survival;
            coopSum += coop;
            counted++;
         }
      }
      if (counted > 0) {
         text.append("Average survival rate across runs: ").append(format(survivalSum / counted)).append("%\n");
         text.append("Average cooperation rate across runs: ").append(format(coopSum / counted)).append("%\n");
      }
      if (runs.size() >= 3) {
         double correlation = correlation(runs, "Cooperation rate", "Survival rate");
         if (!Double.isNaN(correlation)) {
            text.append("Correlation between cooperation and survival: ")
                  .append(String.format(Locale.US, "%.2f", correlation))
                  .append(describeCorrelation(correlation)).append("\n");
         }
      }
      return text.toString();
   }

   /** Splits the file into runs and reads each "Key: value" line. */
   private List<Map<String, String>> parseSavedRuns(String fileContents) {
      List<Map<String, String>> runs = new ArrayList<>();
      if (fileContents == null) {
         return runs;
      }
      Map<String, String> current = null;
      for (String rawLine : fileContents.split("\\r?\\n")) {
         String line = rawLine.trim();
         if (line.equals(RUN_START)) {
            current = new LinkedHashMap<>();
         } else if (line.equals(RUN_END)) {
            if (current != null) {
               runs.add(current);
            }
            current = null;
         } else if (current != null && !line.startsWith("Round ")) {
            int colon = line.indexOf(": ");
            if (colon > 0 && !current.containsKey(line.substring(0, colon))) {
               current.put(line.substring(0, colon), line.substring(colon + 2).trim());
            }
         }
      }
      return runs;
   }

   private void appendBest(StringBuilder text, List<Map<String, String>> runs, String key, String label) {
      int best = -1;
      double bestValue = Double.NEGATIVE_INFINITY;
      for (int i = 0; i < runs.size(); i++) {
         double value = number(runs.get(i), key);
         if (!Double.isNaN(value) && value > bestValue) {
            bestValue = value;
            best = i;
         }
      }
      if (best >= 0) {
         text.append(label).append(": Run ").append(best + 1)
               .append(" (").append(value(runs.get(best), key)).append(")\n");
      }
   }

   private double correlation(List<Map<String, String>> runs, String keyX, String keyY) {
      List<double[]> pairs = new ArrayList<>();
      for (Map<String, String> run : runs) {
         double x = number(run, keyX);
         double y = number(run, keyY);
         if (!Double.isNaN(x) && !Double.isNaN(y)) {
            pairs.add(new double[] { x, y });
         }
      }
      if (pairs.size() < 3) {
         return Double.NaN;
      }
      double meanX = 0;
      double meanY = 0;
      for (double[] pair : pairs) {
         meanX += pair[0];
         meanY += pair[1];
      }
      meanX /= pairs.size();
      meanY /= pairs.size();
      double covariance = 0;
      double varianceX = 0;
      double varianceY = 0;
      for (double[] pair : pairs) {
         covariance += (pair[0] - meanX) * (pair[1] - meanY);
         varianceX += (pair[0] - meanX) * (pair[0] - meanX);
         varianceY += (pair[1] - meanY) * (pair[1] - meanY);
      }
      if (varianceX == 0 || varianceY == 0) {
         return Double.NaN;
      }
      return covariance / Math.sqrt(varianceX * varianceY);
   }

   private String describeCorrelation(double r) {
      if (r >= 0.5) return " (runs with more cooperation tended to have higher survival)";
      if (r <= -0.5) return " (runs with more cooperation tended to have lower survival)";
      return " (no strong relationship)";
   }

   private String value(Map<String, String> run, String key) {
      String value = run.get(key);
      return value == null ? "-" : value;
   }

   /** Reads a number from a saved value such as "45.20%"; NaN if missing. */
   private double number(Map<String, String> run, String key) {
      String value = run.get(key);
      if (value == null) {
         return Double.NaN;
      }
      try {
         return Double.parseDouble(value.replace("%", "").trim());
      } catch (NumberFormatException e) {
         return Double.NaN;
      }
   }

   private static String format(double value) {
      return String.format(Locale.US, "%.2f", value);
   }

   public void clearResults() {
      simulation = null;
      settings = null;
   }
}
