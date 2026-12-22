package com.gy.logsnap.config;

import java.net.URI;
import java.net.URISyntaxException;

/**
 * Converts the single-URL database connection strings that hosting platforms hand out
 * ({@code mysql://user:pass@host:3306/db}, e.g. Railway's {@code MYSQL_URL}) into a JDBC URL plus credentials.
 * Kept free of Spring so it can be unit-tested.
 */
public final class DatabaseUrl {

    /** Appended when missing: store/read timestamps as UTC and use utf8 on the wire. */
    private static final String[][] DEFAULT_PARAMS = {
            {"connectionTimeZone", "UTC"},
            {"characterEncoding", "UTF-8"},
    };

    public record Target(String jdbcUrl, String username, String password) {
    }

    private DatabaseUrl() {
    }

    public static Target parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("DATABASE_URL is empty");
        }
        String value = raw.trim();
        if (value.startsWith("jdbc:")) {
            return new Target(value, "", "");     // already JDBC: credentials come from SPRING_DATASOURCE_*
        }
        URI uri;
        try {
            uri = new URI(value);
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("DATABASE_URL is not a valid URL. Percent-encode special characters "
                    + "(@ : / ? #) inside the user name or password.", e);
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase();
        if (!scheme.equals("mysql") && !scheme.equals("mariadb")) {
            throw new IllegalArgumentException("DATABASE_URL must start with mysql:// (got '" + scheme + "://')");
        }
        if (uri.getHost() == null) {
            throw new IllegalArgumentException("DATABASE_URL has no host");
        }
        String path = uri.getPath() == null ? "" : uri.getPath();
        if (path.length() <= 1) {
            throw new IllegalArgumentException("DATABASE_URL has no database name (expected .../dbname)");
        }

        int port = uri.getPort() == -1 ? 3306 : uri.getPort();
        StringBuilder jdbc = new StringBuilder("jdbc:mysql://").append(uri.getHost()).append(':').append(port).append(path);
        String query = uri.getQuery() == null ? "" : uri.getQuery();
        StringBuilder params = new StringBuilder(query);
        for (String[] def : DEFAULT_PARAMS) {
            if (!hasParam(query, def[0])) {
                if (params.length() > 0) {
                    params.append('&');
                }
                params.append(def[0]).append('=').append(def[1]);
            }
        }
        jdbc.append('?').append(params);

        String userInfo = uri.getUserInfo();          // already percent-decoded by java.net.URI
        String user = "";
        String password = "";
        if (userInfo != null) {
            String[] parts = userInfo.split(":", 2);
            user = parts[0];
            password = parts.length > 1 ? parts[1] : "";
        }
        return new Target(jdbc.toString(), user, password);
    }

    private static boolean hasParam(String query, String name) {
        for (String pair : query.split("&")) {
            if (pair.equalsIgnoreCase(name) || pair.toLowerCase().startsWith(name.toLowerCase() + "=")) {
                return true;
            }
        }
        return false;
    }
}
