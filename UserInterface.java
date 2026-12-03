import java.awt.*;
import javax.swing.*;

/**
 * The graphical user interface (GUI and Run Control layer). This is the only
 * class that talks to the user; every request is passed to the RunController.
 */
public class UserInterface {
   RunController controller;
   String currentScreen;
   double inputValues;
   String statusMessage;
   boolean simulationRunning;
   JTextArea outputArea;
   JTextArea setupOutputArea;

   JFrame frame;
   JFrame setupFrame;
   Font buttonFont = new Font("Arial", Font.BOLD, 30);
   Font resultsFont = new Font("Monospaced", Font.PLAIN, 18);

   public UserInterface() {
      controller = new RunController();
      currentScreen = "Main Menu";

      frame = new JFrame("Altruism Simulation");
      frame.setSize(2000, 1000);
      frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
      frame.setLayout(new BorderLayout());
      outputArea = new JTextArea();
      outputArea.setEditable(false);
      frame.add(new JScrollPane(outputArea), BorderLayout.CENTER);

      JPanel buttonPanel = new JPanel(new GridLayout(1, 2, 10, 10));
      buttonPanel.setLayout(new BoxLayout(buttonPanel, BoxLayout.Y_AXIS));
      buttonPanel.setPreferredSize(new Dimension(2000, 300));
      JPanel topRow = new JPanel(new GridLayout(1, 3, 10, 10));
      JPanel bottomRow = new JPanel(new GridLayout(1, 3, 10, 10));

      JButton setBtn = new JButton("Test Case Setup");
      JButton strtBtn = new JButton("Start Simulation");
      JButton saveBtn = new JButton("Save data to file");
      JButton anylBtn = new JButton("Analyze Results");
      JButton rstBtn = new JButton("Reset data");
      JButton exitBtn = new JButton("Exit");
      setBtn.setFont(buttonFont);
      strtBtn.setFont(buttonFont);
      saveBtn.setFont(buttonFont);
      anylBtn.setFont(buttonFont);
      rstBtn.setFont(buttonFont);
      exitBtn.setFont(buttonFont);
      topRow.add(setBtn);
      topRow.add(strtBtn);
      topRow.add(saveBtn);
      bottomRow.add(anylBtn);
      bottomRow.add(rstBtn);
      bottomRow.add(exitBtn);
      buttonPanel.add(topRow);
      buttonPanel.add(bottomRow);
      frame.add(buttonPanel, BorderLayout.SOUTH);
      outputArea.setFont(new Font("Monospaced", Font.PLAIN, 40));
      outputArea.setText("Welcome to the Altruism Simulation!\n");
      outputArea.append("Use Test Case Setup to enter the parameters,\nthen press Start Simulation.\n");

      setBtn.addActionListener(e -> setupMenu());
      strtBtn.addActionListener(e -> startSimulation());
      saveBtn.addActionListener(e -> saveData());
      anylBtn.addActionListener(e -> analyzeResults());
      rstBtn.addActionListener(e -> resetData());
      exitBtn.addActionListener(e -> {
         controller.reqStopSimulation();
         System.exit(0);
      });
      frame.setVisible(true);
   }

   // ------------------------------------------------------------------ UC1: setup

   private void setupMenu() {
      // Only one setup window at a time
      if (setupFrame != null && setupFrame.isDisplayable()) {
         setupFrame.toFront();
         return;
      }
      currentScreen = "Setup";
      setupFrame = new JFrame("Setup");
      setupFrame.setSize(2000, 1000);
      setupFrame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
      setupFrame.setLayout(new BorderLayout());
      setupOutputArea = new JTextArea();
      setupOutputArea.setEditable(false);
      setupFrame.add(new JScrollPane(setupOutputArea), BorderLayout.CENTER);

      JPanel setupButtonPanel = new JPanel(new GridLayout(1, 2, 10, 10));
      setupButtonPanel.setLayout(new BoxLayout(setupButtonPanel, BoxLayout.Y_AXIS));
      setupButtonPanel.setPreferredSize(new Dimension(2000, 300));
      JPanel setupRow1 = new JPanel(new GridLayout(1, 3, 10, 10));
      JPanel setupRow2 = new JPanel(new GridLayout(1, 3, 10, 10));
      JPanel setupRow3 = new JPanel(new GridLayout(1, 3, 10, 10));
      JPanel setupRow4 = new JPanel(new FlowLayout(FlowLayout.CENTER));

      JButton popBtn = new JButton("Population Size");
      JButton roundBtn = new JButton("Number of Rounds");
      JButton propBtn = new JButton("Proportions of behavior");
      JButton costBtn = new JButton("Cost of helping");
      JButton benefitBtn = new JButton("Benefit of helping");
      JButton turnsBtn = new JButton("Number of turns");
      JButton interactionBtn = new JButton("Interaction rate");
      JButton refreshBtn = new JButton("Resource refresh rate");
      JButton resourcesBtn = new JButton("Amount of resources");
      JButton exitBtn = new JButton("Exit");
      popBtn.setFont(buttonFont);
      roundBtn.setFont(buttonFont);
      propBtn.setFont(buttonFont);
      costBtn.setFont(buttonFont);
      benefitBtn.setFont(buttonFont);
      turnsBtn.setFont(buttonFont);
      interactionBtn.setFont(buttonFont);
      refreshBtn.setFont(buttonFont);
      resourcesBtn.setFont(buttonFont);
      exitBtn.setFont(buttonFont);
      setupRow1.add(popBtn);
      setupRow1.add(roundBtn);
      setupRow1.add(propBtn);
      setupRow2.add(costBtn);
      setupRow2.add(benefitBtn);
      setupRow2.add(turnsBtn);
      setupRow3.add(interactionBtn);
      setupRow3.add(refreshBtn);
      setupRow3.add(resourcesBtn);
      setupRow4.add(exitBtn);
      setupButtonPanel.add(setupRow1);
      setupButtonPanel.add(setupRow2);
      setupButtonPanel.add(setupRow3);
      setupButtonPanel.add(setupRow4);
      setupFrame.add(setupButtonPanel, BorderLayout.SOUTH);
      setupOutputArea.setFont(new Font("Monospaced", Font.PLAIN, 30));
      setupOutputArea.setText("Setup Menu\n");
      setupOutputArea.append("Please configure the simulation parameters here.\n\n");
      setupOutputArea.append("Current settings:\n");
      setupOutputArea.append(controller.getSettings().getSettingsSummary());
      setupOutputArea.append("\n");

      exitBtn.addActionListener(e -> {
         setupFrame.dispose();
         currentScreen = "Main Menu";
      });
      popBtn.addActionListener(e -> editParameter("populationSize", "population size"));
      roundBtn.addActionListener(e -> editParameter("numberOfRounds", "number of rounds"));
      propBtn.addActionListener(e -> editProportions());
      costBtn.addActionListener(e -> editParameter("helpCost", "cost of helping"));
      benefitBtn.addActionListener(e -> editParameter("helpBenefit", "benefit of helping"));
      turnsBtn.addActionListener(e -> editParameter("numberOfTurns", "number of turns"));
      interactionBtn.addActionListener(e -> editParameter("interactionProbability", "interaction rate"));
      refreshBtn.addActionListener(e -> editParameter("resourceRefreshRate", "resource refresh rate"));
      resourcesBtn.addActionListener(e -> editParameter("initialResources", "amount of resources"));
      setupFrame.setVisible(true);
   }

   /** Prompts for one parameter, validates it, and saves it to the settings. */
   private void editParameter(String parameterName, String label) {
      Double value = changePrompt(parameterName, label);
      if (value == null) {
         setupOutputArea.append(capitalize(label) + " not changed.\n");
         return;
      }
      SimulationSettings settings = controller.getSettings();
      if (settings.updateParameter(parameterName, value)) {
         setupOutputArea.append(capitalize(label) + " set to: " + settings.getDisplayValue(parameterName) + "\n");
      } else {
         setupOutputArea.append("Invalid, try again\n");
      }
   }

   /**
    * Asks the user for a new value, showing the current one. Invalid input
    * (negative numbers, letters, empty, out of range) shows an error and asks
    * again. Returns null if the user cancels.
    */
   private Double changePrompt(String parameterName, String label) {
      SimulationSettings settings = controller.getSettings();
      String message = "Current " + label + ": " + settings.getDisplayValue(parameterName) + "\n"
            + "Enter a new " + label + " (" + describeAllowedValues(parameterName) + "):";
      while (true) {
         String input = JOptionPane.showInputDialog(setupFrame, message);
         if (input == null) {
            return null; // user cancelled
         }
         String error = checkInput(input, parameterName);
         if (error == null) {
            return Double.parseDouble(input.trim());
         }
         JOptionPane.showMessageDialog(setupFrame, error + "\nPlease try again.",
               "Invalid input", JOptionPane.ERROR_MESSAGE);
      }
   }

   /** Returns an error message for bad input, or null if the input is valid. */
   private String checkInput(String input, String parameterName) {
      String text = input.trim();
      if (text.isEmpty()) {
         return "Input cannot be empty.";
      }
      double value;
      try {
         value = Double.parseDouble(text);
      } catch (NumberFormatException e) {
         return "\"" + text + "\" is not a number. Letters are not allowed.";
      }
      if (Double.isNaN(value) || Double.isInfinite(value)) {
         return "Please enter a regular number.";
      }
      if (value < 0) {
         return "Negative numbers are not allowed.";
      }
      if (!controller.getSettings().validateParameter(parameterName, value)) {
         return "The value must be a " + describeAllowedValues(parameterName) + ".";
      }
      return null;
   }

   private String describeAllowedValues(String parameterName) {
      if (parameterName.equals("populationSize")) {
         return "whole number from 1 to " + SimulationSettings.MAX_POPULATION;
      }
      if (parameterName.equals("numberOfRounds")) {
         return "whole number from 1 to " + SimulationSettings.MAX_ROUNDS;
      }
      if (parameterName.equals("numberOfTurns")) {
         return "whole number from 1 to " + SimulationSettings.MAX_TURNS;
      }
      if (parameterName.equals("interactionProbability")
            || parameterName.endsWith("Proportion")) {
         return "number from 0 to 1";
      }
      if (parameterName.equals("initialResources")) {
         return "number greater than 0";
      }
      return "number 0 or greater";
   }

   /**
    * Asks for all three behavior percentages at once (e.g. 50% altruistic,
    * 10% selfish, 40% reciprocal). They must add up to 100%.
    */
   private void editProportions() {
      SimulationSettings settings = controller.getSettings();
      String[] names = { "altruisticProportion", "selfishProportion", "reciprocalProportion" };
      String[] labels = { "Altruistic", "Selfish", "Reciprocal" };
      JTextField[] fields = new JTextField[3];
      JPanel panel = new JPanel(new GridLayout(0, 2, 5, 5));
      for (int i = 0; i < 3; i++) {
         String current = settings.isParameterSet(names[i])
               ? formatPercent(settings.getParameters(names[i]) * 100) : "";
         fields[i] = new JTextField(current, 8);
         panel.add(new JLabel(labels[i] + " % (0 to 100):"));
         panel.add(fields[i]);
      }
      JPanel wrapper = new JPanel(new BorderLayout(5, 5));
      wrapper.add(new JLabel("Enter the percentage of the population for each behavior. They must add up to 100%."),
            BorderLayout.NORTH);
      wrapper.add(panel, BorderLayout.CENTER);

      while (true) {
         int choice = JOptionPane.showConfirmDialog(setupFrame, wrapper, "Proportions of behavior",
               JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
         if (choice != JOptionPane.OK_OPTION) {
            setupOutputArea.append("Proportions of behavior not changed.\n");
            return;
         }
         double[] percents = new double[3];
         String error = null;
         for (int i = 0; i < 3 && error == null; i++) {
            error = checkPercentInput(fields[i].getText());
            if (error == null) {
               percents[i] = Double.parseDouble(fields[i].getText().trim().replace("%", "").trim());
            } else {
               error = labels[i] + ": " + error;
            }
         }
         double total = percents[0] + percents[1] + percents[2];
         if (error == null && Math.abs(total - 100.0) >= 0.1) {
            error = "The percentages add up to " + formatPercent(total) + "%, not 100%.";
         }
         if (error == null && settings.updateProportions(percents[0] / 100, percents[1] / 100, percents[2] / 100)) {
            setupOutputArea.append("Proportions of behavior set to: "
                  + formatPercent(percents[0]) + "% altruistic, "
                  + formatPercent(percents[1]) + "% selfish, "
                  + formatPercent(percents[2]) + "% reciprocal\n");
            return;
         }
         JOptionPane.showMessageDialog(setupFrame, (error == null ? "Invalid proportions." : error)
               + "\nPlease try again.", "Invalid input", JOptionPane.ERROR_MESSAGE);
      }
   }

   // ------------------------------------------------------------------ UC2: start simulation

   private void startSimulation() {
      if (controller.isSimulationRunning()) {
         JOptionPane.showMessageDialog(frame, "A simulation is already running.");
         return;
      }
      if (!controller.startSimulation()) {
         // Missing or invalid inputs: explain and send the user back to the setup menu
         JOptionPane.showMessageDialog(frame,
               "The simulation cannot start:\n" + controller.getLastMessage()
                     + "\n\nPlease enter the parameters in the setup menu.",
               "Cannot start simulation", JOptionPane.ERROR_MESSAGE);
         setupMenu();
         return;
      }
      currentScreen = "Running";
      simulationRunning = true;
      outputArea.setText("Simulation running...\n");
      int totalRounds = (int) controller.getSettings().getParameters("numberOfRounds");

      // Progress window with a Stop button (NON-4, SA.4)
      JDialog progressDialog = new JDialog(frame, "Simulation Running", true);
      progressDialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
      JLabel progressLabel = new JLabel("Round 0 of " + totalRounds);
      progressLabel.setFont(new Font("Arial", Font.PLAIN, 24));
      JProgressBar progressBar = new JProgressBar(0, totalRounds);
      progressBar.setStringPainted(true);
      JButton stopBtn = new JButton("Stop Simulation");
      stopBtn.setFont(new Font("Arial", Font.BOLD, 24));
      stopBtn.addActionListener(e -> {
         controller.reqStopSimulation();
         stopBtn.setEnabled(false);
         progressLabel.setText("Stopping...");
      });
      JPanel progressPanel = new JPanel(new BorderLayout(10, 10));
      progressPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
      progressPanel.add(progressLabel, BorderLayout.NORTH);
      progressPanel.add(progressBar, BorderLayout.CENTER);
      progressPanel.add(stopBtn, BorderLayout.SOUTH);
      progressDialog.add(progressPanel);
      progressDialog.setSize(600, 220);
      progressDialog.setLocationRelativeTo(frame);

      Timer progressTimer = new Timer(100, e -> {
         int round = controller.getCurrentRound();
         progressBar.setValue(round);
         if (stopBtn.isEnabled()) {
            progressLabel.setText("Round " + round + " of " + totalRounds);
         }
      });

      SwingWorker<Boolean, Void> worker = new SwingWorker<Boolean, Void>() {
         @Override
         protected Boolean doInBackground() {
            return controller.runSimulation();
         }

         @Override
         protected void done() {
            progressTimer.stop();
            progressDialog.dispose();
            simulationRunning = false;
            currentScreen = "Main Menu";
            boolean finished;
            try {
               finished = get();
            } catch (Exception ex) {
               finished = false;
            }
            if (finished) {
               outputArea.setText("Simulation finished: " + controller.getLastMessage() + "\n");
               outputArea.append("Results are shown in the results window.\n");
               outputArea.append("Use \"Save data to file\" to keep them.\n");
               showResultsWindow("Simulation Results", controller.getResultsDisplay(), true);
            } else {
               outputArea.setText("The simulation did not finish.\n");
               JOptionPane.showMessageDialog(frame, controller.getLastMessage(),
                     "Simulation error", JOptionPane.ERROR_MESSAGE);
            }
         }
      };
      progressTimer.start();
      worker.execute();
      progressDialog.setVisible(true); // blocks until done() closes it
   }

   // ------------------------------------------------------------------ UC3: save data

   private void saveData() {
      if (!controller.hasResults()) {
         JOptionPane.showMessageDialog(frame,
               "There is no simulation data to save.\nRun a simulation first.",
               "No data", JOptionPane.WARNING_MESSAGE);
         return;
      }
      // Show the data, then ask for confirmation before writing it
      JTextArea preview = new JTextArea(controller.getResultsForExport());
      preview.setEditable(false);
      preview.setFont(new Font("Monospaced", Font.PLAIN, 14));
      preview.setCaretPosition(0);
      JScrollPane scroll = new JScrollPane(preview);
      scroll.setPreferredSize(new Dimension(1000, 500));
      JPanel panel = new JPanel(new BorderLayout(5, 5));
      panel.add(scroll, BorderLayout.CENTER);
      panel.add(new JLabel("Save this data to " + controller.getResultFilePath() + "?"), BorderLayout.SOUTH);

      int choice = JOptionPane.showConfirmDialog(frame, panel, "Save data to file",
            JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
      if (choice != JOptionPane.YES_OPTION) {
         outputArea.setText("Data was not saved.\nThe results are still available.\n");
         return;
      }
      if (controller.saveResults()) {
         outputArea.setText("Data saved.\n");
         JOptionPane.showMessageDialog(frame, controller.getLastMessage(), "Saved",
               JOptionPane.INFORMATION_MESSAGE);
      } else {
         outputArea.setText("Saving failed. The results are still available.\n");
         JOptionPane.showMessageDialog(frame, controller.getLastMessage()
               + "\n\nThe results have been kept so you can try again.",
               "Save failed", JOptionPane.ERROR_MESSAGE);
      }
   }

   // ------------------------------------------------------------------ UC4: analyze results

   private void analyzeResults() {
      String analysis = controller.analyzeResults();
      if (analysis == null) {
         JOptionPane.showMessageDialog(frame, controller.getLastMessage(),
               "Cannot analyze results", JOptionPane.WARNING_MESSAGE);
         return;
      }
      showResultsWindow("Analysis of Saved Results", analysis, false);
   }

   // ------------------------------------------------------------------ UC5: reset data

   private void resetData() {
      int choice = JOptionPane.showConfirmDialog(frame,
            "This will clear all parameters, the current results, and the saved result file:\n"
                  + controller.getResultFilePath() + "\n\nAre you sure?",
            "Reset data", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
      if (choice != JOptionPane.YES_OPTION) {
         outputArea.setText("Reset cancelled. All data has been kept.\n");
         return;
      }
      boolean success = controller.resetData();
      if (setupFrame != null && setupFrame.isDisplayable()) {
         setupFrame.dispose();
      }
      if (success) {
         outputArea.setText("All data has been reset.\n");
         JOptionPane.showMessageDialog(frame, "All data has been deleted.", "Reset complete",
               JOptionPane.INFORMATION_MESSAGE);
      } else {
         outputArea.setText("Reset finished with an error.\n");
         JOptionPane.showMessageDialog(frame, controller.getLastMessage(), "Reset error",
               JOptionPane.ERROR_MESSAGE);
      }
      currentScreen = "Main Menu";
   }

   // ------------------------------------------------------------------ helpers

   /** Shows text in its own window with a button to return to the main menu. */
   private void showResultsWindow(String title, String text, boolean modal) {
      JDialog resultsDialog = new JDialog(frame, title, modal);
      resultsDialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
      resultsDialog.setLayout(new BorderLayout());

      JTextArea area = new JTextArea(text);
      area.setEditable(false);
      area.setFont(resultsFont);
      area.setCaretPosition(0);
      resultsDialog.add(new JScrollPane(area), BorderLayout.CENTER);

      JButton backBtn = new JButton("Return to Main Menu");
      backBtn.setFont(buttonFont);
      backBtn.addActionListener(e -> { resultsDialog.dispose(); });
      resultsDialog.add(backBtn, BorderLayout.SOUTH);
      resultsDialog.setSize(1400, 900);
      resultsDialog.setLocationRelativeTo(frame);
      resultsDialog.setVisible(true);
      resultsDialog.toFront();
      resultsDialog.requestFocus();
   }

   /** Returns an error message for a bad percentage (0 to 100, "%" allowed), or null if valid. */
   private String checkPercentInput(String input) {
      String text = input.trim().replace("%", "").trim();
      if (text.isEmpty()) {
         return "Input cannot be empty.";
      }
      double value;
      try {
         value = Double.parseDouble(text);
      } catch (NumberFormatException e) {
         return "\"" + input.trim() + "\" is not a number. Letters are not allowed.";
      }
      if (Double.isNaN(value) || Double.isInfinite(value)) {
         return "Please enter a regular number.";
      }
      if (value < 0) {
         return "Negative numbers are not allowed.";
      }
      if (value > 100) {
         return "The percentage cannot be more than 100.";
      }
      return null;
   }

   /** 50.0 -> "50", 33.333 -> "33.33" */
   private static String formatPercent(double percent) {
      double rounded = Math.round(percent * 100) / 100.0;
      if (rounded == Math.floor(rounded)) {
         return String.valueOf((long) rounded);
      }
      return String.valueOf(rounded);
   }

   private static String capitalize(String text) {
      return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
   }

   public static void main(String[] args) {
      SwingUtilities.invokeLater(UserInterface::new);
   }
}
