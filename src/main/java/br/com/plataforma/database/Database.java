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

        File directory =
                databaseFile.getAbsoluteFile().getParentFile();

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

        File databaseFile =
                new File(getAdministrativeDatabasePath());

        if (!databaseFile.exists()) {
            throw new SQLException(
                    "O banco administrativo não foi encontrado: "
                            + databaseFile.getAbsolutePath()
            );
        }

        String databaseUri = databaseFile.toURI().toString();

        String databaseUrl =
                "jdbc:sqlite:" + databaseUri + "?mode=ro";

        Connection connection =
                DriverManager.getConnection(databaseUrl);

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

        String applicationPath =
                getApplicationDatabasePath();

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
                        CHECK (role IN (
                            'FUNCIONARIO',
                            'GESTOR',
                            'DIRETOR'
                        )),
                    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                );
                """;

        String teamsTable = """
                CREATE TABLE IF NOT EXISTS teams (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL UNIQUE,
                    description TEXT,
                    manager_employee_id INTEGER NOT NULL,
                    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                );
                """;

        String teamMembersTable = """
                CREATE TABLE IF NOT EXISTS team_members (
                    team_id INTEGER NOT NULL,
                    employee_id INTEGER NOT NULL,
                    joined_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,

                    PRIMARY KEY (team_id, employee_id),

                    FOREIGN KEY (team_id)
                        REFERENCES teams(id)
                        ON DELETE CASCADE
                );
                """;

        String worksTable = """
                CREATE TABLE IF NOT EXISTS works (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    title TEXT NOT NULL,
                    description TEXT,
                    team_id INTEGER NOT NULL,
                    created_by_employee_id INTEGER NOT NULL,

                    status TEXT NOT NULL DEFAULT 'PLANEJADO'
                        CHECK (status IN (
                            'PLANEJADO',
                            'EM_ANDAMENTO',
                            'CONCLUIDO',
                            'CANCELADO'
                        )),

                    start_date TEXT,
                    deadline TEXT,

                    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,

                    FOREIGN KEY (team_id)
                        REFERENCES teams(id)
                );
                """;

        String activitiesTable = """
                CREATE TABLE IF NOT EXISTS activities (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    work_id INTEGER NOT NULL,
                    title TEXT NOT NULL,
                    description TEXT,

                    status TEXT NOT NULL DEFAULT 'PENDENTE'
                        CHECK (status IN (
                            'PENDENTE',
                            'EM_ANDAMENTO',
                            'CONCLUIDA',
                            'CANCELADA'
                        )),

                    deadline TEXT,

                    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,

                    FOREIGN KEY (work_id)
                        REFERENCES works(id)
                        ON DELETE CASCADE
                );
                """;

        String activityAssignmentsTable = """
                CREATE TABLE IF NOT EXISTS activity_assignments (
                    activity_id INTEGER NOT NULL,
                    employee_id INTEGER NOT NULL,
                    assigned_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,

                    PRIMARY KEY (activity_id, employee_id),

                    FOREIGN KEY (activity_id)
                        REFERENCES activities(id)
                        ON DELETE CASCADE
                );
                """;

        String activityUpdatesTable = """
                CREATE TABLE IF NOT EXISTS activity_updates (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    activity_id INTEGER NOT NULL,
                    employee_id INTEGER NOT NULL,
                    type TEXT NOT NULL
                        CHECK (type IN ('ATUALIZACAO', 'STATUS')),
                    title TEXT NOT NULL,
                    description TEXT NOT NULL,
                    previous_status TEXT,
                    new_status TEXT,
                    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,

                    FOREIGN KEY (activity_id)
                        REFERENCES activities(id)
                        ON DELETE CASCADE
                );
                """;

        String errorReportsTable = """
                CREATE TABLE IF NOT EXISTS error_reports (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    employee_id INTEGER NOT NULL,
                    reporter_name TEXT NOT NULL,
                    description TEXT NOT NULL,
                    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                );
                """;

        String indexes = """
                CREATE INDEX IF NOT EXISTS idx_team_members_employee
                    ON team_members(employee_id);

                CREATE INDEX IF NOT EXISTS idx_works_team
                    ON works(team_id);

                CREATE INDEX IF NOT EXISTS idx_works_status
                    ON works(status);

                CREATE INDEX IF NOT EXISTS idx_activities_work
                    ON activities(work_id);

                CREATE INDEX IF NOT EXISTS idx_activities_status
                    ON activities(status);

                CREATE INDEX IF NOT EXISTS idx_assignments_employee
                    ON activity_assignments(employee_id);

                CREATE INDEX IF NOT EXISTS idx_activity_updates_activity
                    ON activity_updates(activity_id, created_at DESC);

                CREATE INDEX IF NOT EXISTS idx_error_reports_employee
                    ON error_reports(employee_id, created_at DESC);
                """;

        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {

            statement.execute(usersTable);

            statement.execute(teamsTable);

            statement.execute(teamMembersTable);

            statement.execute(worksTable);

            statement.execute(activitiesTable);

            statement.execute(activityAssignmentsTable);
            statement.execute(activityUpdatesTable);
            statement.execute(errorReportsTable);

            statement.execute(indexes);

        } catch (SQLException e) {

            throw new RuntimeException(
                    "Erro ao inicializar o banco da aplicação.",
                    e
            );
        }
    }
}
