package com.example.agenteventas.config;

import com.opencsv.CSVWriter;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;

import java.io.Writer;

@Configuration
public class FileGenerationConfiguration {

    @Bean
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    public XSSFWorkbook xssfWorkbook() {
        return new XSSFWorkbook();
    }

    @Bean
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    public CSVWriter csvWriter(Writer writer) {
        return new CSVWriter(writer);
    }
}
