package com.example.agenteventas;

import com.example.agenteventas.config.FileGenerationConfiguration;
import com.example.agenteventas.services.CsvExcelService;
import com.opencsv.CSVReader;
import com.opencsv.CSVWriter;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvExcelServiceTests {

    @TempDir
    Path outputDirectory;

    private AnnotationConfigApplicationContext context;
    private CsvExcelService csvExcelService;

    @BeforeEach
    void setUp() {
        context = new AnnotationConfigApplicationContext(FileGenerationConfiguration.class);
        csvExcelService = new CsvExcelService(
                context.getBeanProvider(XSSFWorkbook.class),
                context.getBeanProvider(CSVWriter.class),
                outputDirectory.toString());
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    @Test
    void generateExcelCreatesWorkbookWithRows() throws Exception {
        ArrayList<ArrayList<String>> rows = new ArrayList<>(List.of(
                new ArrayList<>(List.of("Sede", "Ventas")),
                new ArrayList<>(List.of("Bogotá", "1500000")),
                new ArrayList<>(List.of("Cali", "975000"))));

        String fileName = csvExcelService.generateExcel("Ventas", rows);
        Path file = outputDirectory.resolve(fileName);

        assertTrue(fileName.endsWith(".xlsx"));
        assertTrue(Files.isRegularFile(file));
        try (XSSFWorkbook workbook = new XSSFWorkbook(Files.newInputStream(file))) {
            assertEquals("Ventas", workbook.getSheetAt(0).getSheetName());
            assertEquals("Sede", workbook.getSheetAt(0).getRow(0).getCell(0).getStringCellValue());
            assertEquals("1500000", workbook.getSheetAt(0).getRow(1).getCell(1).getStringCellValue());
            assertEquals("Cali", workbook.getSheetAt(0).getRow(2).getCell(0).getStringCellValue());
        }
    }

    @Test
    void generateCsvCreatesFileWithFirstLineAndAllRows() throws Exception {
        String fileName = csvExcelService.generateCsv(
                new String[]{"Sede", "Ventas"},
                List.of(new String[]{"Bogotá", "1500000"}, new String[]{"Cali", "975000"}));
        Path file = outputDirectory.resolve(fileName);

        assertTrue(fileName.endsWith(".csv"));
        assertTrue(Files.isRegularFile(file));
        try (CSVReader reader = new CSVReader(Files.newBufferedReader(file, StandardCharsets.UTF_8))) {
            assertEquals("Sede", reader.readNext()[0]);
            assertEquals("1500000", reader.readNext()[1]);
            assertEquals("975000", reader.readNext()[1]);
        }
    }

    @Test
    void excelAndCsvToolsAreExposedToSpringAi() throws NoSuchMethodException {
        Tool excelTool = CsvExcelService.class
                .getMethod("generateExcel", String.class, ArrayList.class)
                .getAnnotation(Tool.class);
        Tool csvTool = CsvExcelService.class
                .getMethod("generateCsv", String[].class, List.class)
                .getAnnotation(Tool.class);

        assertNotNull(excelTool);
        assertEquals("generateExcel", excelTool.name());
        assertNotNull(csvTool);
        assertEquals("generateCsv", csvTool.name());
    }

    @Test
    void generatedExcelAndCsvCanBeSavedForInspection() throws Exception {
        Path inspectionDirectory = Path.of("target/csv-excel");
        CsvExcelService inspectionService = new CsvExcelService(
                context.getBeanProvider(XSSFWorkbook.class),
                context.getBeanProvider(CSVWriter.class),
                inspectionDirectory.toString());

        String excel = inspectionService.generateExcel(
                "Ventas",
                new ArrayList<>(List.of(
                        new ArrayList<>(List.of("Sede", "Ventas")),
                        new ArrayList<>(List.of("Bogotá", "1500000")),
                        new ArrayList<>(List.of("Cali", "975000")))));
        String csv = inspectionService.generateCsv(
                new String[]{"Sede", "Ventas"},
                List.of(new String[]{"Bogotá", "1500000"}, new String[]{"Cali", "975000"}));

        assertTrue(Files.isRegularFile(inspectionDirectory.resolve(excel)));
        assertTrue(Files.size(inspectionDirectory.resolve(excel)) > 0);
        try (XSSFWorkbook workbook = new XSSFWorkbook(Files.newInputStream(inspectionDirectory.resolve(excel)))) {
            assertEquals(3, workbook.getSheetAt(0).getPhysicalNumberOfRows());
            assertEquals("Cali", workbook.getSheetAt(0).getRow(2).getCell(0).getStringCellValue());
        }
        assertTrue(Files.isRegularFile(inspectionDirectory.resolve(csv)));
        assertTrue(Files.readString(inspectionDirectory.resolve(csv)).contains("Bogotá"));
    }

    @Test
    void workbookBeanProvidesIndependentInstances() throws Exception {
        ObjectProvider<XSSFWorkbook> provider = context.getBeanProvider(XSSFWorkbook.class);
        try (XSSFWorkbook first = provider.getObject(); XSSFWorkbook second = provider.getObject()) {
            assertNotNull(first);
            assertNotNull(second);
            assertTrue(first != second);
        }
    }
}
