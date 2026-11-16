package br.com.plataforma.database;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.ResultSet;

public class Database {

    private static final String DB_PATH_PROPERTY = "plataforma.db.path";
    private static final String DEFAULT_DB_PATH = "data/plataforma.db";

    private static String getDatabaseUrl() {
        String path = System.getProperty(
                DB_PATH_PROPERTY,
                DEFAULT_DB_PATH
        );

        return "jdbc:sqlite:" + path;
    }

    public static Connection getConnection() throws SQLException {

        Connection connection = DriverManager.getConnection(
                getDatabaseUrl()
        );

        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");

        } catch (SQLException e) {
            connection.close();
            throw e;
        }

        return connection;
    }

    public static void initialize() {

        String path = System.getProperty(
                DB_PATH_PROPERTY,
                DEFAULT_DB_PATH
        );

        File databaseFile = new File(path);
        File directory = databaseFile.getAbsoluteFile().getParentFile();

        if (directory != null && !directory.exists()) {
            if (!directory.mkdirs()) {
                throw new RuntimeException(
                        "Não foi possível criar o diretório do banco."
                );
            }
        }

        String employeesTable = """
                CREATE TABLE IF NOT EXISTS employees (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL,
                    email TEXT NOT NULL UNIQUE,
                    role TEXT NOT NULL
                        CHECK (role IN ('FUNCIONARIO', 'GESTOR', 'DIRETOR')),
                    employment_status TEXT NOT NULL
                        CHECK (employment_status IN ('ATIVO', 'DESLIGADO'))
                );
                """;

        String usersTable = """
                CREATE TABLE IF NOT EXISTS users (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    employee_id INTEGER NOT NULL UNIQUE,
                    password_hash TEXT NOT NULL,
                    FOREIGN KEY (employee_id)
                        REFERENCES employees(id)
                );
                """;

        String errorReportsTable = """
                CREATE TABLE IF NOT EXISTS error_reports (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    employee_id INTEGER NOT NULL,
                    reporter_name TEXT NOT NULL,
                    description TEXT NOT NULL,
                    created_at TEXT NOT NULL,
                    FOREIGN KEY (employee_id)
                        REFERENCES employees(id)
                );
                """;

        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {

            statement.execute(employeesTable);
            statement.execute(usersTable);
            statement.execute(errorReportsTable);

            addReporterNameColumn(connection);

            System.out.println("Banco de dados inicializado com sucesso!");

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Erro ao inicializar o banco de dados.", e
            );
        }
    }

    private static void addReporterNameColumn(Connection connection)
            throws SQLException {

        boolean columnExists = false;

        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(
                     "PRAGMA table_info(error_reports)"
             )) {

            while (resultSet.next()) {
                if ("reporter_name".equals(
                        resultSet.getString("name"))) {
                    columnExists = true;
                    break;
                }
            }
        }

        if (!columnExists) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("""
                        ALTER TABLE error_reports
                        ADD COLUMN reporter_name TEXT NOT NULL DEFAULT ''
                        """);
            }
        }
    }
}
