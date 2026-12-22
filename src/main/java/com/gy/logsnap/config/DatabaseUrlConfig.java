package com.gy.logsnap.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import javax.sql.DataSource;

/**
 * Optional: when {@code DATABASE_URL} is set (Railway: {@code DATABASE_URL=${{MySQL.MYSQL_URL}}}) the data
 * source is built from it. Otherwise the regular {@code spring.datasource.*} properties apply.
 */
@Configuration
@Profile("prod")
@ConditionalOnProperty(name = "DATABASE_URL")
public class DatabaseUrlConfig {

    @Bean
    public DataSource dataSource(@Value("${DATABASE_URL}") String databaseUrl,
                                 @Value("${spring.datasource.username:}") String fallbackUser,
                                 @Value("${spring.datasource.password:}") String fallbackPassword,
                                 @Value("${DB_POOL_SIZE:10}") int poolSize) {
        DatabaseUrl.Target target = DatabaseUrl.parse(databaseUrl);

        HikariDataSource ds = new HikariDataSource();
        ds.setJdbcUrl(target.jdbcUrl());
        ds.setUsername(target.username().isEmpty() ? fallbackUser : target.username());
        ds.setPassword(target.password().isEmpty() ? fallbackPassword : target.password());
        ds.setMaximumPoolSize(poolSize);
        ds.setConnectionTimeout(20_000);
        return ds;
    }
}
