package com.example.agenteventas.services;

import com.opencsv.CSVWriter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
public class CsvExcelService {

    private static final Logger log = LoggerFactory.getLogger(CsvExcelService.class);
    private final ObjectProvider<XSSFWorkbook> workbookProvider;
    private final ObjectProvider<CSVWriter> csvWriterProvider;
    private final Path outputDirectory;

    public CsvExcelService(
            ObjectProvider<XSSFWorkbook> workbookProvider,
            ObjectProvider<CSVWriter> csvWriterProvider,
            @Value("${app.output-dir:./output}") String outputDirectory) {
        this.workbookProvider = workbookProvider;
        this.csvWriterProvider = csvWriterProvider;
        this.outputDirectory = Path.of(outputDirectory);
    }

    @Tool(name = "generateExcel", description = "solo si te lo piden, genera un archivo XLSX con las filas y celdas proporcionadas. Devuelve el nombre del archivo creado.")
    public String generateExcel(
            @ToolParam(description = "Nombre de la hoja de cálculo") String sheetName,
            @ToolParam(description = "Filas de datos; cada lista interna contiene las celdas de una fila") ArrayList<ArrayList<String>> rows) {
        log.info("Invocación de herramienta 'generateExcel', sheetName={}, rows={}", sheetName, rows);
        validateSheet(sheetName, rows);
        createOutputDirectory();

        String fileName = "report-" + UUID.randomUUID() + ".xlsx";
        Path file = outputDirectory.resolve(fileName);
        try (XSSFWorkbook workbook = workbookProvider.getObject()) {
            Sheet sheet = workbook.createSheet(sheetName);
            for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
                Row row = sheet.createRow(rowIndex);
                ArrayList<String> cellValues = rows.get(rowIndex);
                for (int columnIndex = 0; columnIndex < cellValues.size(); columnIndex++) {
                    row.createCell(columnIndex).setCellValue(cellValues.get(columnIndex));
                }
            }
            try (var output = Files.newOutputStream(file)) {
                workbook.write(output);
            }
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo crear el archivo Excel en " + file, e);
        }
        log.info("Archivo Excel generado: {}", fileName);
        return fileName;
    }

    @Tool(name = "generateCsv", description = "solo si te lo piden, genera un archivo CSV con la línea indicada y las filas proporcionadas. Devuelve el nombre del archivo creado.")
    public String generateCsv(
            @ToolParam(description = "Primera línea a escribir, normalmente los encabezados") String[] nextLine,
            @ToolParam(description = "Filas adicionales del CSV; cada arreglo representa una fila") List<String[]> allLines) {
        log.info("Invocación de herramienta 'generateCsv', nextLine={}, allLines={}",
                Arrays.toString(nextLine), allLines == null ? null : allLines.stream().map(Arrays::toString).toList());
        if (nextLine == null || allLines == null) {
            throw new IllegalArgumentException("La primera línea y la lista de filas no pueden ser nulas.");
        }
        createOutputDirectory();

        String fileName = "report-" + UUID.randomUUID() + ".csv";
        Path file = outputDirectory.resolve(fileName);
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8);
             CSVWriter csvWriter = csvWriterProvider.getObject(writer)) {
            csvWriter.writeNext(nextLine);
            csvWriter.writeAll(allLines);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo crear el archivo CSV en " + file, e);
        }
        log.info("Archivo CSV generado: {}", fileName);
        return fileName;
    }

    private void createOutputDirectory() {
        try {
            Files.createDirectories(outputDirectory);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo crear el directorio de salida " + outputDirectory, e);
        }
    }

    private static void validateSheet(String sheetName, ArrayList<ArrayList<String>> rows) {
        if (sheetName == null || sheetName.isBlank()) {
            throw new IllegalArgumentException("El nombre de la hoja no puede estar vacío.");
        }
        if (rows == null || rows.isEmpty()) {
            throw new IllegalArgumentException("El archivo Excel debe contener al menos una fila.");
        }
        if (rows.stream().anyMatch(row -> row == null || row.stream().anyMatch(cell -> cell == null))) {
            throw new IllegalArgumentException("Las filas y celdas del Excel no pueden ser nulas.");
        }
    }
}
