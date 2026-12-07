package com.example.agenteventas.config;

import org.jfree.data.category.DefaultCategoryDataset;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;

@Configuration
public class ChartConfiguration {

    @Bean
    @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
    public DefaultCategoryDataset defaultCategoryDataset() {
        return new DefaultCategoryDataset();
    }
}
