package br.com.plataforma.test;

import br.com.plataforma.database.Database;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.Statement;

/**
 * Configura bancos SQLite isolados para os testes de integração.
 * Nenhum teste deve gravar em data/plataforma.db ou data/empresa.db.
 */
public final class TestDatabaseSupport implements AutoCloseable {

    private final String previousApplicationPath;
    private final String previousAdministrativePath;

    private TestDatabaseSupport(
            String previousApplicationPath,
            String previousAdministrativePath
    ) {
        this.previousApplicationPath = previousApplicationPath;
        this.previousAdministrativePath = previousAdministrativePath;
    }

    public static TestDatabaseSupport create(Path directory)
            throws Exception {

        TestDatabaseSupport support = new TestDatabaseSupport(
                System.getProperty("plataforma.db.path"),
                System.getProperty("plataforma.empresa.db.path")
        );

        try {
            Files.createDirectories(directory);

            System.setProperty(
                    "plataforma.db.path",
                    directory.resolve("plataforma-test.db").toAbsolutePath().toString()
            );

            System.setProperty(
                    "plataforma.empresa.db.path",
                    directory.resolve("empresa-test.db").toAbsolutePath().toString()
            );

            Database.initialize();
            support.createAdministrativeDatabase();

            return support;

        } catch (Exception e) {
            support.close();
            throw e;
        }
    }

    private void createAdministrativeDatabase() throws Exception {

        String databasePath = System.getProperty(
                "plataforma.empresa.db.path"
        );

        try (Connection connection = DriverManager.getConnection(
                "jdbc:sqlite:" + databasePath
        ); Statement statement = connection.createStatement()) {

            statement.execute("""
                    CREATE TABLE IF NOT EXISTS employees (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        name TEXT NOT NULL,
                        email TEXT NOT NULL UNIQUE
                    )
                    """);
        }

        String insertSql = """
                INSERT INTO employees (name, email)
                VALUES (?, ?)
                """;

        try (Connection connection = DriverManager.getConnection(
                "jdbc:sqlite:" + databasePath
        ); PreparedStatement statement = connection.prepareStatement(insertSql)) {

            insertEmployee(statement, "Gestor de Teste", "gestor@teste.local");
            insertEmployee(statement, "Funcionário da Equipe", "membro@teste.local");
            insertEmployee(statement, "Funcionário Externo", "externo@teste.local");
        }
    }

    private void insertEmployee(
            PreparedStatement statement,
            String name,
            String email
    ) throws Exception {

        statement.setString(1, name);
        statement.setString(2, email);
        statement.executeUpdate();
    }

    @Override
    public void close() {
        restoreProperty("plataforma.db.path", previousApplicationPath);
        restoreProperty("plataforma.empresa.db.path", previousAdministrativePath);
    }

    private void restoreProperty(String property, String previousValue) {
        if (previousValue == null) {
            System.clearProperty(property);
        } else {
            System.setProperty(property, previousValue);
        }
    }
}
