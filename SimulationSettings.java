import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Stores and validates the user's simulation parameters (Setup layer).
 * Parameters start unset; the simulation cannot run until every one has been
 * entered and the three behavior proportions add up to 1.
 */
public class SimulationSettings {
   /** Every parameter name, in the order they are shown to the user. */
   public static final String[] PARAMETER_NAMES = {
         "populationSize", "numberOfRounds", "numberOfTurns",
         "altruisticProportion", "selfishProportion", "reciprocalProportion",
         "helpCost", "helpBenefit", "interactionProbability",
         "resourceRefreshRate", "initialResources" };

   /** Upper limits keep a run small enough to finish on a normal computer. */
   public static final int MAX_POPULATION = 100000;
   public static final int MAX_ROUNDS = 100000;
   public static final int MAX_TURNS = 10000;

   private int populationSize;
   private int numberOfRounds;
   private int numberOfTurns;
   private double altruisticProportion;
   private double selfishProportion;
   private double reciprocalProportion;
   private double helpCost;
   private double helpBenefit;
   private double interactionProbability;
   private double resourceRefreshRate;
   private double initialResources;

   /** Names of the parameters the user has entered since the last reset. */
   private Set<String> parametersSet = new LinkedHashSet<>();

   public SimulationSettings() {
   }

   /** Copy constructor, so results keep the exact settings they were run with. */
   public SimulationSettings(SimulationSettings other) {
      this.populationSize = other.populationSize;
      this.numberOfRounds = other.numberOfRounds;
      this.numberOfTurns = other.numberOfTurns;
      this.altruisticProportion = other.altruisticProportion;
      this.selfishProportion = other.selfishProportion;
      this.reciprocalProportion = other.reciprocalProportion;
      this.helpCost = other.helpCost;
      this.helpBenefit = other.helpBenefit;
      this.interactionProbability = other.interactionProbability;
      this.resourceRefreshRate = other.resourceRefreshRate;
      this.initialResources = other.initialResources;
      this.parametersSet = new LinkedHashSet<>(other.parametersSet);
   }

   public boolean validateSettings() {
      return getValidationErrors().isEmpty();
   }

   /** Lists every reason the settings cannot be run (empty list = valid). */
   public List<String> getValidationErrors() {
      List<String> errors = new ArrayList<>();
      List<String> missing = getMissingParameters();
      if (!missing.isEmpty()) {
         StringBuilder names = new StringBuilder();
         for (String name : missing) {
            if (names.length() > 0) {
               names.append(", ");
            }
            names.append(getDisplayName(name));
         }
         errors.add("Missing inputs: " + names);
         return errors;
      }
      for (String name : PARAMETER_NAMES) {
         if (!validateParameter(name, getParameters(name))) {
            errors.add(getDisplayName(name) + " has an invalid value.");
         }
      }
      double totalProportion = altruisticProportion + selfishProportion + reciprocalProportion;
      if (Math.abs(totalProportion - 1.0) >= 0.001) {
         errors.add("Behavior proportions must add up to 1 (currently "
               + String.format(Locale.US, "%.3f", totalProportion) + ").");
      }
      return errors;
   }

   /** Parameters the user has not entered yet. */
   public List<String> getMissingParameters() {
      List<String> missing = new ArrayList<>();
      for (String name : PARAMETER_NAMES) {
         if (!parametersSet.contains(name)) {
            missing.add(name);
         }
      }
      return missing;
   }

   public boolean isParameterSet(String name) {
      return parametersSet.contains(name);
   }

   public boolean validateParameter(String name, double value) {
      if (name == null || !Double.isFinite(value)) {
         return false;
      }
      if (name.equals("populationSize")) {
         return isWholeNumber(value) && value >= 1 && value <= MAX_POPULATION;
      }
      if (name.equals("numberOfRounds")) {
         return isWholeNumber(value) && value >= 1 && value <= MAX_ROUNDS;
      }
      if (name.equals("numberOfTurns")) {
         return isWholeNumber(value) && value >= 1 && value <= MAX_TURNS;
      }
      if (name.equals("altruisticProportion")
            || name.equals("selfishProportion")
            || name.equals("reciprocalProportion")
            || name.equals("interactionProbability")) {
         return isValidProportion(value);
      }
      if (name.equals("helpCost")
            || name.equals("helpBenefit")
            || name.equals("resourceRefreshRate")) {
         return value >= 0;
      }
      if (name.equals("initialResources")) {
         return value > 0; // agents with no resources would be removed immediately
      }
      return false;
   }

   private boolean isWholeNumber(double value) {
      return value == Math.floor(value);
   }

   private boolean isValidProportion(double value) {
      return Double.isFinite(value) && value >= 0 && value <= 1;
   }

   public boolean updateParameter(String name, double value) {
      if (!this.validateParameter(name, value)) {
         return false;
      }

      if (name.equals("populationSize")) {
         this.populationSize = (int) value;
      } else if (name.equals("numberOfRounds")) {
         this.numberOfRounds = (int) value;
      } else if (name.equals("numberOfTurns")) {
         this.numberOfTurns = (int) value;
      } else if (name.equals("altruisticProportion")) {
         this.altruisticProportion = value;
      } else if (name.equals("selfishProportion")) {
         this.selfishProportion = value;
      } else if (name.equals("reciprocalProportion")) {
         this.reciprocalProportion = value;
      } else if (name.equals("helpCost")) {
         this.helpCost = value;
      } else if (name.equals("helpBenefit")) {
         this.helpBenefit = value;
      } else if (name.equals("interactionProbability")) {
         this.interactionProbability = value;
      } else if (name.equals("resourceRefreshRate")) {
         this.resourceRefreshRate = value;
      } else if (name.equals("initialResources")) {
         this.initialResources = value;
      } else {
         return false;
      }
      parametersSet.add(name);
      return true;
   }

   /**
    * Sets all three behavior proportions together. They must each be between
    * 0 and 1 and add up to 1; otherwise nothing changes.
    */
   public boolean updateProportions(double altruistic, double selfish, double reciprocal) {
      if (!isValidProportion(altruistic) || !isValidProportion(selfish) || !isValidProportion(reciprocal)) {
         return false;
      }
      if (Math.abs(altruistic + selfish + reciprocal - 1.0) >= 0.001) {
         return false;
      }
      updateParameter("altruisticProportion", altruistic);
      updateParameter("selfishProportion", selfish);
      updateParameter("reciprocalProportion", reciprocal);
      return true;
   }

   public boolean setValue(String name, double value) {
      return this.updateParameter(name, value);
   }

   /** Clears every parameter back to the unset default state. */
   public void resetToDefaults() {
      this.populationSize = 0;
      this.numberOfRounds = 0;
      this.numberOfTurns = 0;
      this.altruisticProportion = 0;
      this.selfishProportion = 0;
      this.reciprocalProportion = 0;
      this.helpCost = 0;
      this.helpBenefit = 0;
      this.interactionProbability = 0;
      this.resourceRefreshRate = 0;
      this.initialResources = 0;
      this.parametersSet.clear();
   }

   public int getNumberOfRounds() {
      return this.numberOfRounds;
   }

   public double getParameters(String name) {
      if (name == null) {
         return -1;
      } else if (name.equals("populationSize")) {
         return this.populationSize;
      } else if (name.equals("numberOfRounds")) {
         return this.numberOfRounds;
      } else if (name.equals("numberOfTurns")) {
         return this.numberOfTurns;
      } else if (name.equals("altruisticProportion")) {
         return this.altruisticProportion;
      } else if (name.equals("selfishProportion")) {
         return this.selfishProportion;
      } else if (name.equals("reciprocalProportion")) {
         return this.reciprocalProportion;
      } else if (name.equals("helpCost")) {
         return this.helpCost;
      } else if (name.equals("helpBenefit")) {
         return this.helpBenefit;
      } else if (name.equals("interactionProbability")) {
         return this.interactionProbability;
      } else if (name.equals("resourceRefreshRate")) {
         return this.resourceRefreshRate;
      } else if (name.equals("initialResources")) {
         return this.initialResources;
      }
      return -1;
   }

   /** Human-readable label for a parameter name. */
   public static String getDisplayName(String name) {
      if (name.equals("populationSize")) return "Population size";
      if (name.equals("numberOfRounds")) return "Number of rounds";
      if (name.equals("numberOfTurns")) return "Number of turns";
      if (name.equals("altruisticProportion")) return "Altruistic proportion";
      if (name.equals("selfishProportion")) return "Selfish proportion";
      if (name.equals("reciprocalProportion")) return "Reciprocal proportion";
      if (name.equals("helpCost")) return "Cost of helping";
      if (name.equals("helpBenefit")) return "Benefit of helping";
      if (name.equals("interactionProbability")) return "Interaction rate";
      if (name.equals("resourceRefreshRate")) return "Resource refresh rate";
      if (name.equals("initialResources")) return "Amount of resources";
      return name;
   }

   /** Current value as text, or "not set". */
   public String getDisplayValue(String name) {
      if (!parametersSet.contains(name)) {
         return "not set";
      }
      double value = getParameters(name);
      if (name.endsWith("Proportion")) {
         // Behavior mix is shown as a percentage of the population
         double percent = Math.round(value * 10000) / 100.0;
         return (percent == Math.floor(percent) ? String.valueOf((long) percent) : String.valueOf(percent)) + "%";
      }
      if (value == Math.floor(value) && Math.abs(value) < 1e15) {
         return String.valueOf((long) value);
      }
      return String.format(Locale.US, "%.4f", value).replaceAll("0+$", "");
   }

   public String getSettingsSummary() {
      StringBuilder summary = new StringBuilder();
      for (String name : PARAMETER_NAMES) {
         summary.append(getDisplayName(name)).append(": ").append(getDisplayValue(name)).append("\n");
      }
      return summary.toString();
   }
}
