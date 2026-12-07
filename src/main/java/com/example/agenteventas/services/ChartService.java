package com.example.agenteventas.services;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.ChartUtils;
import org.jfree.data.category.DefaultCategoryDataset;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Objects;
import java.util.UUID;

@Service
public class ChartService {

    private static final int CHART_WIDTH = 800;
    private static final int CHART_HEIGHT = 600;

    private final ObjectProvider<DefaultCategoryDataset> datasetProvider;
    private final Path outputDirectory;

    public ChartService(
            ObjectProvider<DefaultCategoryDataset> datasetProvider,
            @Value("${app.output-dir:./output}") String outputDirectory) {
        this.datasetProvider = datasetProvider;
        this.outputDirectory = Path.of(outputDirectory);
    }

    @Tool(name = "generateBarChart", description = "Genera un gráfico de barras PNG con valores, categorías y nombre de serie especificados. Devuelve el nombre del archivo creado en output.")
    public String generateBarChart(
            @ToolParam(description = "Valores numéricos del eje Y, uno por cada categoría") ArrayList<Double> values,
            @ToolParam(description = "Categorías del eje X, una por cada valor") ArrayList<String> categories,
            @ToolParam(description = "Nombre de la serie del conjunto de datos") String series) {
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
        String fileName = "bar-chart-" + UUID.randomUUID() + ".png";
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
    }
}
