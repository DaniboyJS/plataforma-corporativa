package br.com.plataforma.database;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;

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

        // Migra bancos antigos que ainda vinculavam IDs de funcionários
        // à tabela employees local. Os IDs atuais vêm de empresa.db,
        // que é um banco separado e somente leitura.
        migrateLegacyEmployeeForeignKeys();

        System.out.println(
                "Banco de dados da aplicação inicializado com sucesso!"
        );
    }

    /**
     * Versões antigas do banco da aplicação criavam chaves estrangeiras
     * de users.employee_id e error_reports.employee_id para a tabela
     * employees local. Atualmente, os funcionários pertencem ao banco
     * administrativo (empresa.db), portanto esses IDs não podem ser
     * validados por uma FK dentro de plataforma.db.
     *
     * A migração remove essas FKs. Contas antigas são remapeadas pelo
     * e-mail; contas sem correspondência são descartadas para evitar
     * associar uma credencial ao funcionário errado. Relatos antigos são
     * preservados, pois também armazenam o nome do autor.
     */
    private static void migrateLegacyEmployeeForeignKeys() {

        try (Connection connection = getConnection()) {

            boolean migrateUsers = hasEmployeeForeignKey(connection, "users");
            boolean migrateErrorReports =
                    hasEmployeeForeignKey(connection, "error_reports");

            if (!migrateUsers && !migrateErrorReports) {
                return;
            }

            Map<Integer, Integer> employeeIdMap =
                    buildLegacyEmployeeIdMap(connection);

            // SQLite só permite alterar foreign_keys fora de uma transação.
            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = OFF");
            }

            connection.setAutoCommit(false);

            try {
                if (migrateUsers) {
                    rebuildUsersWithoutEmployeeForeignKey(
                            connection,
                            employeeIdMap
                    );
                }

                if (migrateErrorReports) {
                    rebuildErrorReportsWithoutEmployeeForeignKey(
                            connection
                    );
                }

                connection.commit();

            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;

            } finally {
                connection.setAutoCommit(true);

                try (Statement statement = connection.createStatement()) {
                    statement.execute("PRAGMA foreign_keys = ON");
                }
            }

            System.out.println(
                    "Migração dos vínculos antigos de funcionários concluída."
            );

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Erro ao migrar os vínculos dos funcionários. "
                    + "Confira os bancos data/plataforma.db e data/empresa.db.",
                    e
            );
        }
    }

    private static boolean hasColumn(
            Connection connection,
            String tableName,
            String columnName
    ) throws SQLException {

        String sql = "PRAGMA table_info(" + tableName + ")";

        try (Statement statement = connection.createStatement();
             java.sql.ResultSet resultSet = statement.executeQuery(sql)) {

            while (resultSet.next()) {
                if (columnName.equalsIgnoreCase(
                        resultSet.getString("name")
                )) {
                    return true;
                }
            }
        }

        return false;
    }

    private static boolean hasEmployeeForeignKey(
            Connection connection,
            String tableName
    ) throws SQLException {

        // tableName é informado exclusivamente por chamadas internas.
        String sql = "PRAGMA foreign_key_list(" + tableName + ")";

        try (Statement statement = connection.createStatement();
             java.sql.ResultSet resultSet = statement.executeQuery(sql)) {

            while (resultSet.next()) {
                if ("employees".equalsIgnoreCase(
                        resultSet.getString("table")
                )) {
                    return true;
                }
            }
        }

        return false;
    }

    /**
     * Converte IDs da antiga tabela employees local para os IDs atuais
     * do banco administrativo, utilizando o e-mail como identificador.
     */
    private static Map<Integer, Integer> buildLegacyEmployeeIdMap(
            Connection applicationConnection
    ) throws SQLException {

        Map<Integer, String> legacyEmployees = new HashMap<>();

        try (Statement statement = applicationConnection.createStatement();
             java.sql.ResultSet resultSet = statement.executeQuery(
                     "SELECT id, email FROM employees"
             )) {

            while (resultSet.next()) {
                legacyEmployees.put(
                        resultSet.getInt("id"),
                        resultSet.getString("email")
                );
            }

        } catch (SQLException e) {
            // Se não existe a antiga tabela local, não há contas antigas
            // que possam ser associadas com segurança.
            if (e.getMessage() != null
                    && e.getMessage().toLowerCase().contains("no such table")) {
                return Map.of();
            }
            throw e;
        }

        Map<Integer, Integer> idMap = new HashMap<>();
        String lookupSql = """
                SELECT id
                FROM employees
                WHERE lower(email) = lower(?)
                """;

        try (Connection administrativeConnection =
                     getAdministrativeConnection();
             java.sql.PreparedStatement lookup =
                     administrativeConnection.prepareStatement(lookupSql)) {

            for (Map.Entry<Integer, String> employee :
                    legacyEmployees.entrySet()) {

                lookup.setString(1, employee.getValue());

                try (java.sql.ResultSet resultSet = lookup.executeQuery()) {
                    if (resultSet.next()) {
                        idMap.put(
                                employee.getKey(),
                                resultSet.getInt("id")
                        );
                    }
                }
            }
        }

        return idMap;
    }

    private static void rebuildUsersWithoutEmployeeForeignKey(
            Connection connection,
            Map<Integer, Integer> employeeIdMap
    ) throws SQLException {

        try (Statement statement = connection.createStatement()) {
            statement.execute("DROP TABLE IF EXISTS users_migrated");
            statement.execute("""
                    CREATE TABLE users_migrated (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        employee_id INTEGER NOT NULL UNIQUE,
                        password_hash TEXT NOT NULL,
                        role TEXT NOT NULL CHECK (role IN (
                            'FUNCIONARIO', 'GESTOR', 'DIRETOR'
                        )),
                        created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
        }

        String createdAtColumn = hasColumn(
                connection,
                "users",
                "created_at"
        ) ? "created_at" : "CURRENT_TIMESTAMP AS created_at";

        String selectSql = "SELECT id, employee_id, password_hash, role, "
                + createdAtColumn + " FROM users ORDER BY id";
        String insertSql = """
                INSERT OR IGNORE INTO users_migrated (
                    id, employee_id, password_hash, role, created_at
                ) VALUES (?, ?, ?, ?, ?)
                """;

        try (Statement select = connection.createStatement();
             java.sql.ResultSet rows = select.executeQuery(selectSql);
             java.sql.PreparedStatement insert =
                     connection.prepareStatement(insertSql)) {

            while (rows.next()) {
                Integer administrativeEmployeeId = employeeIdMap.get(
                        rows.getInt("employee_id")
                );

                // Não reaproveita contas antigas sem correspondência por e-mail.
                if (administrativeEmployeeId == null) {
                    continue;
                }

                insert.setInt(1, rows.getInt("id"));
                insert.setInt(2, administrativeEmployeeId);
                insert.setString(3, rows.getString("password_hash"));
                insert.setString(4, rows.getString("role"));
                insert.setString(5, rows.getString("created_at"));
                insert.executeUpdate();
            }
        }

        try (Statement statement = connection.createStatement()) {
            statement.execute("DROP TABLE users");
            statement.execute("ALTER TABLE users_migrated RENAME TO users");
        }
    }

    private static void rebuildErrorReportsWithoutEmployeeForeignKey(
            Connection connection
    ) throws SQLException {

        try (Statement statement = connection.createStatement()) {
            statement.execute("DROP TABLE IF EXISTS error_reports_migrated");
            statement.execute("""
                    CREATE TABLE error_reports_migrated (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        employee_id INTEGER NOT NULL,
                        reporter_name TEXT NOT NULL,
                        description TEXT NOT NULL,
                        created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )
                    """);
        }

        String selectSql = """
                SELECT id, employee_id, reporter_name, description, created_at
                FROM error_reports
                ORDER BY id
                """;
        String insertSql = """
                INSERT INTO error_reports_migrated (
                    id, employee_id, reporter_name, description, created_at
                ) VALUES (?, ?, ?, ?, ?)
                """;

        try (Statement select = connection.createStatement();
             java.sql.ResultSet rows = select.executeQuery(selectSql);
             java.sql.PreparedStatement insert =
                     connection.prepareStatement(insertSql)) {

            while (rows.next()) {
                // Preserva o ID antigo como dado histórico. O relato também
                // armazena reporter_name, e não depende de uma FK local.
                insert.setInt(1, rows.getInt("id"));
                insert.setInt(2, rows.getInt("employee_id"));
                insert.setString(3, rows.getString("reporter_name"));
                insert.setString(4, rows.getString("description"));
                insert.setString(5, rows.getString("created_at"));
                insert.executeUpdate();
            }
        }

        try (Statement statement = connection.createStatement()) {
            statement.execute("DROP TABLE error_reports");
            statement.execute(
                    "ALTER TABLE error_reports_migrated RENAME TO error_reports"
            );
            statement.execute("""
                    CREATE INDEX IF NOT EXISTS idx_error_reports_employee
                    ON error_reports(employee_id, created_at DESC)
                    """);
        }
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
