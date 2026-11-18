
package br.com.plataforma.database;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class Database {

    private static final String DB_PATH_PROPERTY =
            "plataforma.db.path";

    private static final String ADMIN_DB_PATH_PROPERTY =
            "plataforma.empresa.db.path";

    private static final String DEFAULT_DB_PATH =
            "data/plataforma.db";

    private static final String DEFAULT_ADMIN_DB_PATH =
            "data/empresa.db";

    private static String getApplicationDatabasePath() {
        return System.getProperty(DB_PATH_PROPERTY, DEFAULT_DB_PATH);
    }

    private static String getAdministrativeDatabasePath() {
        return System.getProperty(
                ADMIN_DB_PATH_PROPERTY,
                DEFAULT_ADMIN_DB_PATH
        );
    }

    private static void createParentDirectory(String path) {
        File databaseFile = new File(path);
        File directory = databaseFile.getAbsoluteFile().getParentFile();

        if (directory != null && !directory.exists()) {
            if (!directory.mkdirs()) {
                throw new RuntimeException(
                        "Não foi possível criar o diretório do banco."
                );
            }
        }
    }

    // Banco principal da aplicação: leitura e escrita.
    public static Connection getConnection() throws SQLException {

        Connection connection = DriverManager.getConnection(
                "jdbc:sqlite:" + getApplicationDatabasePath()
        );

        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
        } catch (SQLException e) {
            connection.close();
            throw e;
        }

        return connection;
    }

    // Banco administrativo: somente leitura.
    public static Connection getAdministrativeConnection()
            throws SQLException {

        File databaseFile = new File(getAdministrativeDatabasePath());

        if (!databaseFile.exists()) {
            throw new SQLException(
                    "O banco administrativo não foi encontrado: "
                            + databaseFile.getAbsolutePath()
            );
        }

        String databaseUri = databaseFile.toURI().toString();
        String databaseUrl = "jdbc:sqlite:" + databaseUri + "?mode=ro";

        Connection connection = DriverManager.getConnection(databaseUrl);

        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA query_only = ON");
        } catch (SQLException e) {
            connection.close();
            throw e;
        }

        return connection;
    }

    // Inicializa exclusivamente o banco da aplicação.
    public static void initialize() {

        String applicationPath = getApplicationDatabasePath();

        createParentDirectory(applicationPath);

        initializeApplicationDatabase();

        System.out.println(
                "Banco de dados da aplicação inicializado com sucesso!"
        );
    }

    private static void initializeApplicationDatabase() {

        String usersTable = """
                CREATE TABLE IF NOT EXISTS users (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    employee_id INTEGER NOT NULL UNIQUE,
                    password_hash TEXT NOT NULL,
                    role TEXT NOT NULL
                        CHECK (role IN ('FUNCIONARIO', 'GESTOR', 'DIRETOR')),
                    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                );
                """;

        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {

            statement.execute(usersTable);

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Erro ao inicializar o banco da aplicação.", e
            );
        }
    }
}
