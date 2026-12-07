package com.example.agenteventas;

import com.example.agenteventas.config.ChartConfiguration;
import com.example.agenteventas.services.ChartService;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.general.DefaultPieDataset;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.ResolvableType;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChartServiceTests {

    @TempDir
    Path outputDirectory;

    private AnnotationConfigApplicationContext context;
    private ChartService chartService;

    @BeforeEach
    void setUp() {
        context = new AnnotationConfigApplicationContext(ChartConfiguration.class);
        chartService = new ChartService(
                context.getBeanProvider(DefaultCategoryDataset.class),
                pieDatasetProvider(),
                outputDirectory.toString());
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    @Test
    void generateBarChartWritesValidPngToOutputDirectory() throws Exception {
        ArrayList<Double> values = new ArrayList<>(List.of(12.5, 23.0, 9.75));
        ArrayList<String> categories = new ArrayList<>(List.of("Enero", "Febrero", "Marzo"));

        String fileName = chartService.generateBarChart(values, categories, "Ventas");
        Path chartFile = outputDirectory.resolve(fileName);

        assertTrue(fileName.endsWith(".png"));
        assertTrue(Files.isRegularFile(chartFile));
        assertTrue(Files.size(chartFile) > 0);
        assertNotNull(ImageIO.read(new ByteArrayInputStream(Files.readAllBytes(chartFile))));
    }

    @Test
    void generateBarChartIsExposedAsSpringAiTool() throws NoSuchMethodException {
        Tool tool = ChartService.class
                .getMethod("generateBarChart", ArrayList.class, ArrayList.class, String.class)
                .getAnnotation(Tool.class);

        assertNotNull(tool);
        assertEquals("generateBarChart", tool.name());
    }

    @Test
    void datasetBeanProvidesIndependentDatasets() {
        DefaultCategoryDataset first = context.getBean(DefaultCategoryDataset.class);
        DefaultCategoryDataset second = context.getBean(DefaultCategoryDataset.class);

        assertNotSame(first, second);
    }

    @Test
    void generateLineChartWritesValidPngToOutputDirectory() throws Exception {
        String fileName = chartService.generateLineChart(
                new ArrayList<>(List.of(12.5, 23.0, 9.75)),
                new ArrayList<>(List.of("Enero", "Febrero", "Marzo")),
                "Ventas");

        assertValidPng(outputDirectory.resolve(fileName));
    }

    @Test
    void generatePieChartWritesValidPngToOutputDirectory() throws Exception {
        String fileName = chartService.generatePieChart(
                new ArrayList<>(List.of(45.0, 30.0, 25.0)),
                new ArrayList<>(List.of("Bogotá", "Medellín", "Cali")),
                "Ventas por sede");

        assertValidPng(outputDirectory.resolve(fileName));
    }

    @Test
    void generateLineChartAndPieChartPersistImagesForInspection() throws Exception {
        Path inspectionDirectory = Path.of("target/test-charts");
        ChartService inspectionChartService = new ChartService(
                context.getBeanProvider(DefaultCategoryDataset.class),
                pieDatasetProvider(),
                inspectionDirectory.toString());
        ArrayList<Double> values = new ArrayList<>(List.of(1500000.0, 900000.0, 975000.0));
        ArrayList<String> categories = new ArrayList<>(List.of("Bogotá", "Medellín", "Cali"));

        String lineChart = inspectionChartService.generateLineChart(values, categories, "Ventas por sede");
        String pieChart = inspectionChartService.generatePieChart(values, categories, "Ventas por sede");

        assertValidPng(inspectionDirectory.resolve(lineChart));
        assertValidPng(inspectionDirectory.resolve(pieChart));
    }

    @Test
    void lineAndPieMethodsAreExposedAsSpringAiTools() throws NoSuchMethodException {
        Tool lineTool = ChartService.class
                .getMethod("generateLineChart", ArrayList.class, ArrayList.class, String.class)
                .getAnnotation(Tool.class);
        Tool pieTool = ChartService.class
                .getMethod("generatePieChart", ArrayList.class, ArrayList.class, String.class)
                .getAnnotation(Tool.class);

        assertNotNull(lineTool);
        assertEquals("generateLineChart", lineTool.name());
        assertNotNull(pieTool);
        assertEquals("generatePieChart", pieTool.name());
    }

    private static void assertValidPng(Path chartFile) throws Exception {
        assertTrue(chartFile.getFileName().toString().endsWith(".png"));
        assertTrue(Files.isRegularFile(chartFile));
        assertTrue(Files.size(chartFile) > 0);
        assertNotNull(ImageIO.read(new ByteArrayInputStream(Files.readAllBytes(chartFile))));
    }

    @Test
    void generateRealBarChartToInspect() throws Exception {
        Path realOut = Path.of("target/test-charts");
        Files.createDirectories(realOut);

        ChartService localChartService = new ChartService(
                context.getBeanProvider(DefaultCategoryDataset.class),
                pieDatasetProvider(),
                realOut.toString()
        );

        ArrayList<Double> values = new ArrayList<>(List.of(1500000.0, 90000.0, 975000.0));
        ArrayList<String> categories = new ArrayList<>(List.of("Bogotá", "Medellín", "Cali"));

        String fileName = localChartService.generateBarChart(values, categories, "Ventas por sede");
        Path generatedPng = realOut.resolve(fileName);

        System.out.println("Imagen generada en: " + generatedPng.toAbsolutePath());
        assertTrue(Files.isRegularFile(generatedPng));
    }

    private org.springframework.beans.factory.ObjectProvider<DefaultPieDataset<String>> pieDatasetProvider() {
        return context.<DefaultPieDataset<String>>getBeanProvider(
                ResolvableType.forClassWithGenerics(DefaultPieDataset.class, String.class));
    }
}
