package org.labs.genesis.config.langage.generator.project;

import org.labs.genesis.config.ProjectGenerationContext;
import org.labs.genesis.config.langage.Framework;
import org.labs.genesis.connexion.Credentials;
import org.labs.genesis.connexion.Database;
import org.labs.genesis.frontend.generator.FrontendFramework;
import org.labs.genesis.frontend.generator.frameworkFrontend.FrameworkFrontendMetadataProvider;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Generates the runtime configuration files that are not part of a framework skeleton. */
final class EnvironmentConfigurationGenerator {

    private EnvironmentConfigurationGenerator() {
    }

    static void generate(ProjectGenerationContext context) throws IOException {
        if (context == null || context.getFramework() == null) {
            return;
        }

        Path projectPath = Paths.get(context.getDestinationFolder());
        Path backendPath = projectPath.resolve(org.labs.utils.StringUtils.majStart(context.getProjectName()));
        writeBackendFiles(context, backendPath);

        if (context.isGenerateFrontendApp() && context.getFrontendFramework() != null) {
            writeFrontendFiles(context, Paths.get(FrameworkFrontendMetadataProvider.getWebappFolder(context)));
        }

        if (context.getDockerConfiguration() != null && context.getDockerConfiguration().isUseDocker()) {
            writeProjectFiles(context, projectPath);
        }
    }

    private static void writeBackendFiles(ProjectGenerationContext context, Path backendPath) throws IOException {
        Map<String, String> values = backendValues(context);
        writeEnvPair(backendPath, values, "# Backend runtime configuration.\n");
    }

    private static void writeFrontendFiles(ProjectGenerationContext context, Path frontendPath) throws IOException {
        FrontendFramework frontend = context.getFrontendFramework();
        String framework = frontend.getCoreFramework() == null
                ? ""
                : frontend.getCoreFramework().toLowerCase(Locale.ROOT);
        if (framework.contains("angular")) {
            // Angular CLI does not load .env files. Its generated environment.ts files are the
            // effective build-time configuration, so only Vite based frontends receive .env files.
            return;
        }

        Map<String, String> values = new LinkedHashMap<>();
        String apiUrl = "http://localhost:" + context.getProjectPort() + "/"
                + org.labs.utils.StringUtils.toKebabCase(context.getProjectName());
        values.put("VITE_API_BASE", apiUrl);
        values.put("VITE_APP_API_URL", apiUrl);
        values.put("VITE_APP_PORT", valueOrDefault(context.getFrontendPort(), frontend.getDefaultPort()));
        if (framework.contains("react")) {
            values.put("VITE_REFRESH_INTERVAL_MS", "60000");
        }
        writeEnvPair(frontendPath, values, "# Public frontend build-time configuration.\n");
    }

    private static void writeProjectFiles(ProjectGenerationContext context, Path projectPath) throws IOException {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("COMPOSE_PROJECT_NAME", org.labs.utils.StringUtils.toKebabCase(context.getProjectName()));
        values.put("BACKEND_PORT", valueOrDefault(context.getProjectPort(), "8080"));
        if (context.isGenerateFrontendApp()) {
            values.put("FRONTEND_PORT", valueOrDefault(context.getFrontendPort(), "5173"));
        }
        writeEnvPair(projectPath, values, "# Docker Compose interpolation values.\n");
        Path gitignore = projectPath.resolve(".gitignore");
        String existing = Files.exists(gitignore) ? Files.readString(gitignore) : "";
        String rules = "\n# Local environment files\n.env\n.env.*\n!.env.example\n";
        if (!existing.contains("!.env.example")) {
            Files.writeString(gitignore, existing + rules);
        }
    }

    private static Map<String, String> backendValues(ProjectGenerationContext context) {
        Map<String, String> values = new LinkedHashMap<>();
        Framework framework = context.getFramework();
        Database database = context.getDatabase();
        Credentials credentials = context.getCredentials();

        String coreFramework = valueOrDefault(framework.getCoreFramework(), "").toLowerCase(Locale.ROOT);
        String port = valueOrDefault(context.getProjectPort(), "8080");
        String portKey = coreFramework.contains("django") || coreFramework.contains("nest")
                ? (coreFramework.contains("nest") ? "APP_PORT" : "PORT")
                : coreFramework.contains(".net") ? "ASPNETCORE_URLS" : "SERVER_PORT";
        values.put(portKey, coreFramework.contains(".net") ? "http://localhost:" + port : port);

        if (context.isGenerateFrontendApp()) {
            values.put("CORS_ALLOWED_ORIGINS", "http://localhost:" + valueOrDefault(context.getFrontendPort(), "5173"));
        }
        if (framework.getUseEurekaServer()) {
            values.put("EUREKA_SERVER_URL", "http://localhost:8761/eureka/");
        }
        String cacheProvider = context.getFrameworkConfiguration() == null
                ? ""
                : String.valueOf(context.getFrameworkConfiguration().getOrDefault("cacheProvider", ""));
        if (cacheProvider.toLowerCase(Locale.ROOT).contains("redis")) {
            values.put("REDIS_URL", "redis://localhost:6379");
        }
        if (Boolean.TRUE.equals(framework.getIsGateway())) {
            Map<String, Object> options = context.getFrameworkConfiguration();
            Object clientId = options.get("client-id");
            Object clientSecret = options.get("client-secret");
            values.put("OAUTH_GOOGLE_CLIENT_ID", valueOrDefault(clientId == null ? null : clientId.toString(), ""));
            values.put("OAUTH_GOOGLE_CLIENT_SECRET", valueOrDefault(clientSecret == null ? null : clientSecret.toString(), ""));
            values.put("GATEWAY_SECURITY_USERNAME", valueOrDefault(stringOption(options, "username"), "admin"));
            values.put("GATEWAY_SECURITY_PASSWORD", valueOrDefault(stringOption(options, "password"), ""));
            values.put("GATEWAY_SECURITY_ROLE", valueOrDefault(stringOption(options, "role"), "USER"));
        }

        if (coreFramework.contains("spring")) {
            values.put("SPRING_PROFILES_ACTIVE", "local");
            values.put("LOGGING_LEVEL_ROOT", "INFO");
        }

        if (framework.getUseDB() && database != null && credentials != null) {
            String databaseHost = valueOrDefault(credentials.getHost(), "localhost");
            if (context.getDockerConfiguration() != null && context.getDockerConfiguration().isUseDocker()
                    && (databaseHost.equalsIgnoreCase("localhost") || databaseHost.equals("127.0.0.1"))) {
                databaseHost = "host.docker.internal";
            }
            String databaseUrl = database.getJdbcUrl(credentials)
                    .replace("localhost", databaseHost)
                    .replace("127.0.0.1", databaseHost);
            values.put("SPRING_DATASOURCE_URL", databaseUrl);
            values.put("SPRING_DATASOURCE_USERNAME", valueOrDefault(credentials.getUser(), "app"));
            values.put("SPRING_DATASOURCE_PASSWORD", valueOrDefault(credentials.getPwd(), "change-me"));
            values.put("DATABASE_ENGINE", valueOrDefault(database.getName(), ""));
            values.put("DATABASE_NAME", valueOrDefault(credentials.getDatabaseName(), "app"));
            values.put("DATABASE_HOST", databaseHost);
            values.put("DATABASE_PORT", valueOrDefault(credentials.getPort(), database.getPort()));
            if (coreFramework.contains("nest")) {
                values.put("DATABASE_USER", valueOrDefault(credentials.getUser(), ""));
                values.put("DATABASE_PASSWORD", valueOrDefault(credentials.getPwd(), ""));
            } else if (coreFramework.contains(".net")) {
                values.put("ConnectionStrings__DefaultConnection", nativeConnectionString(database, credentials, databaseHost, 2));
            }
        }

        if (coreFramework.contains("django")) {
            values.remove("SPRING_DATASOURCE_URL");
            values.remove("SPRING_DATASOURCE_USERNAME");
            values.remove("SPRING_DATASOURCE_PASSWORD");
            values.put("DATABASE_ENGINE", djangoEngine(database == null ? null : database.getName()));
            values.put("DATABASE_NAME", valueOrDefault(credentials == null ? null : credentials.getDatabaseName(), "db.sqlite3"));
            values.put("DATABASE_USER", valueOrDefault(credentials == null ? null : credentials.getUser(), ""));
            values.put("DATABASE_PASSWORD", valueOrDefault(credentials == null ? null : credentials.getPwd(), ""));
            String djangoHost = valueOrDefault(credentials == null ? null : credentials.getHost(), "localhost");
            if (context.getDockerConfiguration() != null && context.getDockerConfiguration().isUseDocker()
                    && (djangoHost.equalsIgnoreCase("localhost") || djangoHost.equals("127.0.0.1"))) {
                djangoHost = "host.docker.internal";
            }
            values.put("DATABASE_HOST", djangoHost);
            values.put("DATABASE_PORT", valueOrDefault(credentials == null ? null : credentials.getPort(), ""));
            values.put("DJANGO_SECRET_KEY", "change-me-in-local-env");
            values.put("DJANGO_DEBUG", "true");
            values.put("DJANGO_ALLOWED_HOSTS", "localhost,127.0.0.1");
        } else if (!coreFramework.contains("spring") && !coreFramework.contains("nest")) {
            values.remove("SPRING_DATASOURCE_URL");
            values.remove("SPRING_DATASOURCE_USERNAME");
            values.remove("SPRING_DATASOURCE_PASSWORD");
        }
        if (coreFramework.contains("spring") || coreFramework.contains(".net")) {
            values.remove("DATABASE_ENGINE");
            values.remove("DATABASE_NAME");
            values.remove("DATABASE_HOST");
            values.remove("DATABASE_PORT");
        }

        String securityType = context.getFrameworkConfiguration() == null
                ? null
                : String.valueOf(context.getFrameworkConfiguration().get("securityType"));
        if (securityType != null && securityType.toUpperCase(Locale.ROOT).contains("JWT")) {
            if (coreFramework.contains(".net")) {
                values.put("Jwt__SecretKey", "change-me-in-local-env");
            } else if (coreFramework.contains("nest")) {
                values.put("JWT_SECRET", "change-me-in-local-env");
                values.put("JWT_EXPIRES_IN", "48h");
                values.put("BCRYPT_SALT_ROUNDS", "12");
            } else {
                values.put("JWT_SECRET", "change-me-in-local-env");
                values.put("JWT_EXPIRATION", "36000");
            }
        }
        return values;
    }

    private static void writeEnvPair(Path directory, Map<String, String> values, String header) throws IOException {
        Files.createDirectories(directory);
        StringBuilder env = new StringBuilder(header);
        StringBuilder example = new StringBuilder(header);
        for (Map.Entry<String, String> entry : values.entrySet()) {
            env.append(entry.getKey()).append('=').append(quote(entry.getValue())).append('\n');
            example.append(entry.getKey()).append('=').append(exampleValue(entry.getKey())).append('\n');
        }
        Files.writeString(directory.resolve(".env"), env);
        Files.writeString(directory.resolve(".env.example"), example);
    }

    private static String exampleValue(String key) {
        return switch (key) {
            case "SPRING_DATASOURCE_PASSWORD", "DATABASE_PASSWORD", "JWT_SECRET", "Jwt__SecretKey", "DJANGO_SECRET_KEY", "GATEWAY_SECURITY_PASSWORD" -> "<set-a-local-secret>";
            case "SPRING_DATASOURCE_URL" -> "jdbc:<database>://<host>:<port>/<database>";
            case "ASPNETCORE_URLS" -> "http://localhost:<port>";
            case "SPRING_DATASOURCE_USERNAME" -> "<database-user>";
            case "DATABASE_USER" -> "<database-user>";
            case "DATABASE_NAME" -> "<database-name>";
            case "DATABASE_HOST" -> "<database-host>";
            case "DATABASE_PORT" -> "<database-port>";
            case "OAUTH_GOOGLE_CLIENT_ID" -> "<google-client-id>";
            case "OAUTH_GOOGLE_CLIENT_SECRET" -> "<set-a-local-secret>";
            default -> "";
        };
    }

    private static String quote(String value) {
        if (value == null) return "";
        return value.matches(".*[\\s#'\"].*") ? "\"" + value.replace("\"", "\\\"") + "\"" : value;
    }

    private static String valueOrDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private static String stringOption(Map<String, Object> options, String key) {
        Object value = options == null ? null : options.get(key);
        return value == null ? null : value.toString();
    }

    private static String djangoEngine(String databaseName) {
        if (databaseName == null) return "django.db.backends.sqlite3";
        return switch (databaseName.toLowerCase(Locale.ROOT)) {
            case "mysql" -> "django.db.backends.mysql";
            case "postgresql" -> "django.db.backends.postgresql";
            default -> "django.db.backends.sqlite3";
        };
    }

    private static String nativeConnectionString(Database database, Credentials credentials, String host, int languageId) {
        String databaseName = valueOrDefault(credentials.getDatabaseName(), valueOrDefault(database.getSid(), "app"));
        String port = valueOrDefault(credentials.getPort(), database.getPort());
        String user = valueOrDefault(credentials.getUser(), "");
        String password = valueOrDefault(credentials.getPwd(), "");
        String name = database.getName() == null ? "" : database.getName().toLowerCase(Locale.ROOT);
        if (languageId == 2) {
            return switch (name) {
                case "mysql" -> "Server=" + host + ";Port=" + port + ";Database=" + databaseName
                        + ";User Id=" + user + ";Password=" + password + ";";
                case "postgresql" -> "Host=" + host + ";Port=" + port + ";Database=" + databaseName
                        + ";Username=" + user + ";Password=" + password + ";";
                case "sql server" -> "Server=" + host + ";Database=" + databaseName + ";User Id=" + user
                        + ";Password=" + password + ";Encrypt=false;TrustServerCertificate=true";
                case "oracle" -> "User Id=" + user + ";Password=" + password + ";Data Source=" + host + ":" + port + "/" + databaseName;
                default -> "";
            };
        }
        String scheme = switch (name) {
            case "mysql" -> "mysql";
            case "postgresql" -> "postgres";
            case "sql server" -> "mssql";
            case "oracle" -> "oracle";
            default -> "";
        };
        return scheme + "://" + user + ":" + password + "@" + host + ":" + port + "/" + databaseName;
    }
}
