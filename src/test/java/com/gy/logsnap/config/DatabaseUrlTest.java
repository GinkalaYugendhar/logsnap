package com.gy.logsnap.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DatabaseUrlTest {

    @Test
    void convertsRailwayStyleMysqlUrl() {
        DatabaseUrl.Target t = DatabaseUrl.parse("mysql://root:s3cret@containers-us-west.railway.app:6543/railway");
        assertEquals("jdbc:mysql://containers-us-west.railway.app:6543/railway?connectionTimeZone=UTC&characterEncoding=UTF-8",
                t.jdbcUrl());
        assertEquals("root", t.username());
        assertEquals("s3cret", t.password());
    }

    @Test
    void usesDefaultPortAndKeepsExistingQueryParameters() {
        DatabaseUrl.Target t = DatabaseUrl.parse("mysql://app:pw@db.internal/logsnap?useSSL=true&connectionTimeZone=Asia/Kolkata");
        assertEquals("jdbc:mysql://db.internal:3306/logsnap?useSSL=true&connectionTimeZone=Asia/Kolkata&characterEncoding=UTF-8",
                t.jdbcUrl());
    }

    @Test
    void decodesPercentEncodedCredentialsAndKeepsColonsInPasswords() {
        DatabaseUrl.Target t = DatabaseUrl.parse("mysql://user%40corp:p%40ss:w%2Ford@host:3306/db");
        assertEquals("user@corp", t.username());
        assertEquals("p@ss:w/ord", t.password());
    }

    @Test
    void acceptsMariadbSchemeAndMissingCredentials() {
        DatabaseUrl.Target t = DatabaseUrl.parse("mariadb://host:3307/db");
        assertTrue(t.jdbcUrl().startsWith("jdbc:mysql://host:3307/db?"));
        assertEquals("", t.username());
        assertEquals("", t.password());
    }

    @Test
    void passesThroughJdbcUrls() {
        DatabaseUrl.Target t = DatabaseUrl.parse("jdbc:mysql://h:3306/x?useSSL=false");
        assertEquals("jdbc:mysql://h:3306/x?useSSL=false", t.jdbcUrl());
    }

    @Test
    void rejectsUnusableValuesWithHelpfulMessages() {
        assertThrows(IllegalArgumentException.class, () -> DatabaseUrl.parse(null));
        assertThrows(IllegalArgumentException.class, () -> DatabaseUrl.parse("  "));
        IllegalArgumentException wrongScheme = assertThrows(IllegalArgumentException.class,
                () -> DatabaseUrl.parse("postgres://u:p@h:5432/db"));
        assertTrue(wrongScheme.getMessage().contains("mysql://"));
        assertThrows(IllegalArgumentException.class, () -> DatabaseUrl.parse("mysql://u:p@h:3306"));
        assertThrows(IllegalArgumentException.class, () -> DatabaseUrl.parse("mysql://u:p@h:3306/"));
        assertThrows(IllegalArgumentException.class, () -> DatabaseUrl.parse("mysql://u:p@w@h:3306/db"));
    }
}
