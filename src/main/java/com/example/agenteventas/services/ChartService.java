package com.example.agenteventas.services;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.ChartUtils;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.general.DefaultPieDataset;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Objects;
import java.util.UUID;

@Service
public class ChartService {

    private static final Logger log = LoggerFactory.getLogger(ChartService.class);
    private static final int CHART_WIDTH = 800;
    private static final int CHART_HEIGHT = 600;

    private final ObjectProvider<DefaultCategoryDataset> datasetProvider;
    private final ObjectProvider<DefaultPieDataset<String>> pieDatasetProvider;
    private final Path outputDirectory;

    public ChartService(
            ObjectProvider<DefaultCategoryDataset> datasetProvider,
            ObjectProvider<DefaultPieDataset<String>> pieDatasetProvider,
            @Value("${app.output-dir:./output}") String outputDirectory) {
        this.datasetProvider = datasetProvider;
        this.pieDatasetProvider = pieDatasetProvider;
        this.outputDirectory = Path.of(outputDirectory);
    }

    @Tool(name = "generateBarChart", description = "solo si te lo piden, genera un gráfico de barras PNG con valores, categorías y nombre de serie especificados. Devuelve el nombre del archivo creado en output.")
    public String generateBarChart(
            @ToolParam(description = "Valores numéricos del eje Y, uno por cada categoría") ArrayList<Double> values,
            @ToolParam(description = "Categorías del eje X, una por cada valor") ArrayList<String> categories,
            @ToolParam(description = "Nombre de la serie del conjunto de datos") String series) {
        log.info("Invocación de herramienta 'generateBarChart', values={}, categories={}, series={}",
                values, categories, series);
        validateInput(values, categories, series);

        DefaultCategoryDataset dataset = datasetProvider.getObject();
        for (int i = 0; i < values.size(); i++) {
            dataset.addValue(values.get(i), series, categories.get(i));
        }

        JFreeChart chart = ChartFactory.createBarChart(
                series,
                "Categoría",
                "Valor",
                dataset);
        return writeChart(chart, "bar-chart");
    }

    @Tool(name = "generateLineChart", description = "solo si te lo piden, genera un gráfico de líneas PNG a partir de valores, categorías y nombre de serie. Devuelve el nombre del archivo creado.")
    public String generateLineChart(
            @ToolParam(description = "Valores numéricos del eje Y, uno por cada categoría") ArrayList<Double> values,
            @ToolParam(description = "Categorías del eje X, una por cada valor") ArrayList<String> categories,
            @ToolParam(description = "Nombre de la serie del conjunto de datos y título del gráfico") String series) {
        log.info("Invocación de herramienta 'generateLineChart', values={}, categories={}, series={}",
                values, categories, series);
        validateInput(values, categories, series);

        DefaultCategoryDataset dataset = datasetProvider.getObject();
        for (int i = 0; i < values.size(); i++) {
            dataset.addValue(values.get(i), series, categories.get(i));
        }

        JFreeChart chart = ChartFactory.createLineChart(
                series,
                "Categoría",
                "Valor",
                dataset);
        return writeChart(chart, "line-chart");
    }

    @Tool(name = "generatePieChart", description = "solo si te lo piden, genera un gráfico circular PNG a partir de valores y categorías. La serie se usa como título del gráfico. Devuelve el nombre del archivo creado.")
    public String generatePieChart(
            @ToolParam(description = "Valores positivos de cada sección") ArrayList<Double> values,
            @ToolParam(description = "Categorías que identifican cada sección") ArrayList<String> categories,
            @ToolParam(description = "Nombre de la serie y título del gráfico") String series) {
        log.info("Invocación de herramienta 'generatePieChart', values={}, categories={}, series={}",
                values, categories, series);
        validateInput(values, categories, series);
        if (values.stream().anyMatch(value -> value < 0)
                || values.stream().allMatch(value -> value == 0)) {
            throw new IllegalArgumentException("Los valores del gráfico circular deben ser no negativos y sumar más que cero.");
        }

        DefaultPieDataset<String> dataset = pieDatasetProvider.getObject();
        for (int i = 0; i < values.size(); i++) {
            dataset.setValue(categories.get(i), values.get(i));
        }

        JFreeChart chart = ChartFactory.createPieChart(series, dataset, true, true, false);
        return writeChart(chart, "pie-chart");
    }

    private String writeChart(JFreeChart chart, String filePrefix) {
        String fileName = filePrefix + "-" + UUID.randomUUID() + ".png";
        Path chartFile = outputDirectory.resolve(fileName);
        byte[] pngBytes;
        try (ByteArrayOutputStream image = new ByteArrayOutputStream()) {
            ChartUtils.writeChartAsPNG(image, chart, CHART_WIDTH, CHART_HEIGHT);
            pngBytes = image.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo codificar el gráfico como PNG.", e);
        }

        try {
            Files.createDirectories(outputDirectory);
            Files.write(chartFile, pngBytes);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar el gráfico en " + chartFile, e);
        }
        log.info("Archivo de gráfico generado: {}", fileName);
        return fileName;
    }

    private static void validateInput(ArrayList<Double> values, ArrayList<String> categories, String series) {
        if (values == null || categories == null || values.isEmpty()) {
            throw new IllegalArgumentException("Valores y categorías deben contener al menos un elemento.");
        }
        if (values.size() != categories.size()) {
            throw new IllegalArgumentException("Debe existir una categoría por cada valor.");
        }
        if (series == null || series.isBlank()) {
            throw new IllegalArgumentException("El nombre de la serie no puede estar vacío.");
        }
        if (values.stream().anyMatch(Objects::isNull) || categories.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Los valores y las categorías no pueden contener elementos nulos.");
        }
        if (values.stream().anyMatch(value -> !Double.isFinite(value))) {
            throw new IllegalArgumentException("Los valores deben ser números finitos.");
        }
    }
}
