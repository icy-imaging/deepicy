package org.bioimageanalysis.icy.deepicy.ui.model_results;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import javax.swing.SwingUtilities;

public class ModelResultsPanelController
{

    public static class Builder
    {

        private ModelResultsPanel modelResultsPanel;

        public Builder(ModelResultsPanel modelResultsPanel)
        {
            Objects.requireNonNull(modelResultsPanel, "Results panel is null");
            this.modelResultsPanel = modelResultsPanel;
        }

        public ModelResultsPanelController build()
        {
            ModelResultsPanelController controller = new ModelResultsPanelController();
            controller.setPanel(modelResultsPanel);
            return controller;
        }

    }

    private List<ActionListener> modelRerunListeners;
    private List<ActionListener> modelEditListeners;

    public ModelResultsPanelController()
    {
        modelRerunListeners = new ArrayList<>();
        modelEditListeners = new ArrayList<>();
    }

    private ModelResultsPanel panel;

    public void setPanel(ModelResultsPanel modelResultsPanel)
    {
        panel = modelResultsPanel;
        panel.addButtonReRunActionListener(this::notifyRerunRequest);
        panel.addButtonEditParametersActionListener(this::notifyEditParametersRequest);
    }

    public void addOnModelRerunListener(ActionListener listener)
    {
        modelRerunListeners.add(listener);
    }

    public void removeOnModelRerunListener(ActionListener listener)
    {
        modelRerunListeners.remove(listener);
    }

    private void notifyRerunRequest(ActionEvent e)
    {
        modelRerunListeners.forEach(l -> l.actionPerformed(e));
    }

    public void addOnModelEditListener(ActionListener listener)
    {
        modelEditListeners.add(listener);
    }

    public void removeOnModelEditListener(ActionListener listener)
    {
        modelEditListeners.remove(listener);
    }

    private void notifyEditParametersRequest(ActionEvent e)
    {
        modelEditListeners.forEach(l -> l.actionPerformed(e));
    }

    private String logHtmlText;

    public void setLog(String logText)
    {
        logHtmlText = Arrays.stream(logText.split("\n")).collect(Collectors.joining("<br>", "<p style=\"font-family:monospace;\">", "</p>"));

    }

    private String chronometersHtmlText;

    public void setChronometers(List<Entry<String, Long>> chronometers)
    {

        chronometersHtmlText =
                chronometers.stream()
                        .map(e -> "<li>" + e.getKey() + ": " + TimeUnit.NANOSECONDS.toMillis(e.getValue())
                                + " milliseconds</li>")
                        .collect(Collectors.joining("", "<ul>", "</ul>"));
    }

    public void printResults()
    {
        SwingUtilities.invokeLater(() -> {
            String resultHtml = "<html><h1>Results</h1><h2>Execution times</h2>" + chronometersHtmlText
                    + "<h2>Execution Log</h2>" + logHtmlText + "</html>";
            panel.setResults(resultHtml);
        });
    }

}
