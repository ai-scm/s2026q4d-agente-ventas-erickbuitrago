package com.example.agenteventas.controllers;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@RestController
@RequestMapping("/api/images")
public class ImageController {

    private final Path outputDirectory;

    public ImageController(@Value("${app.output-dir:./output}") String outputDirectory) {
        this.outputDirectory = Path.of(outputDirectory);
    }

    @GetMapping("/{filename:.+}")
    public ResponseEntity<byte[]> getImage(@PathVariable String filename) {
        if (!filename.matches("[A-Za-z0-9][A-Za-z0-9._-]*\\.png")) {
            throw new ResponseStatusException(NOT_FOUND, "No se encontró la imagen.");
        }

        try {
            if (!Files.isDirectory(outputDirectory)) {
                throw new ResponseStatusException(NOT_FOUND, "No se encontró la imagen.");
            }

            Path realOutputDirectory = outputDirectory.toRealPath();
            Path image = outputDirectory.resolve(filename).normalize();
            if (!image.startsWith(outputDirectory.normalize())) {
                throw new ResponseStatusException(NOT_FOUND, "No se encontró la imagen.");
            }

            Path realImage = image.toRealPath();
            if (!realImage.startsWith(realOutputDirectory) || !Files.isRegularFile(realImage)) {
                throw new ResponseStatusException(NOT_FOUND, "No se encontró la imagen.");
            }

            return ResponseEntity.ok()
                    .contentType(MediaType.IMAGE_PNG)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                    .body(Files.readAllBytes(realImage));
        } catch (IOException e) {
            if (e instanceof java.nio.file.NoSuchFileException) {
                throw new ResponseStatusException(NOT_FOUND, "No se encontró la imagen.");
            }
            throw new ResponseStatusException(INTERNAL_SERVER_ERROR, "No se pudo leer la imagen.", e);
        }
    }
}
