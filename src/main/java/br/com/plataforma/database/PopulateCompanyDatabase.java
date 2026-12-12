package br.com.plataforma.database;

import br.com.plataforma.login.service.PasswordHasher;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class PopulateCompanyDatabase {

    private static final String DATABASE_PATH = "data/empresa.db";

    private record TestEmployee(
            String name,
            String email,
            String password,
            String role
    ) {}

    private static final TestEmployee[] EMPLOYEES = {

        new TestEmployee("Ana Souza", "ana.souza@empresa.com",
                "AnaTeste123", "FUNCIONARIO"),

        new TestEmployee("Carlos Oliveira", "carlos.oliveira@empresa.com",
                "CarlosTeste123", "GESTOR"),

        new TestEmployee("Mariana Santos", "mariana.santos@empresa.com",
                "MarianaTeste123", "DIRETOR"),

        new TestEmployee("João Silva", "joao.silva@empresa.com", null, null),
        new TestEmployee("Maria Oliveira", "maria.oliveira@empresa.com", null, null),
        new TestEmployee("Pedro Santos", "pedro.santos@empresa.com", null, null),
        new TestEmployee("Lucas Pereira", "lucas.pereira@empresa.com", null, null),
        new TestEmployee("Julia Costa", "julia.costa@empresa.com", null, null),
        new TestEmployee("Gabriel Almeida", "gabriel.almeida@empresa.com", null, null),
        new TestEmployee("Beatriz Rodrigues", "beatriz.rodrigues@empresa.com", null, null),
        new TestEmployee("Rafael Ferreira", "rafael.ferreira@empresa.com", null, null),
        new TestEmployee("Laura Gomes", "laura.gomes@empresa.com", null, null),
        new TestEmployee("Matheus Ribeiro", "matheus.ribeiro@empresa.com", null, null),
        new TestEmployee("Isabela Martins", "isabela.martins@empresa.com", null, null),
        new TestEmployee("Felipe Carvalho", "felipe.carvalho@empresa.com", null, null),
        new TestEmployee("Camila Lopes", "camila.lopes@empresa.com", null, null),
        new TestEmployee("Bruno Barbosa", "bruno.barbosa@empresa.com", null, null),
        new TestEmployee("Amanda Lima", "amanda.lima@empresa.com", null, null),
        new TestEmployee("Gustavo Gomes", "gustavo.gomes@empresa.com", null, null),
        new TestEmployee("Leticia Araujo", "leticia.araujo@empresa.com", null, null),
        new TestEmployee("Thiago Fernandes", "thiago.fernandes@empresa.com", null, null),
        new TestEmployee("Mariana Rocha", "mariana.rocha@empresa.com", null, null),
        new TestEmployee("Vinicius Dias", "vinicius.dias@empresa.com", null, null),
        new TestEmployee("Isadora Castro", "isadora.castro@empresa.com", null, null),
        new TestEmployee("Eduardo Nunes", "eduardo.nunes@empresa.com", null, null),
        new TestEmployee("Larissa Moreira", "larissa.moreira@empresa.com", null, null),
        new TestEmployee("Daniel Cardoso", "daniel.cardoso@empresa.com", null, null),
        new TestEmployee("Nicole Teixeira", "nicole.teixeira@empresa.com", null, null),
        new TestEmployee("André Correia", "andre.correia@empresa.com", null, null),
        new TestEmployee("Sofia Mendes", "sofia.mendes@empresa.com", null, null)
    };

    public static void main(String[] args) {

        try {
            Database.initialize();

            populateEmployees();
            populateAccounts(true);

            System.out.println("\nPreparação dos dados concluída!");

        } catch (Exception e) {
            System.err.println(
                    "Erro ao preparar dados de teste: " + e.getMessage()
            );
            e.printStackTrace();
        }
    }

    /**
     * Garante que as três contas de demonstração existam no banco da
     * aplicação. Deve ser chamada depois de Database.initialize().
     *
     * Os funcionários continuam armazenados em empresa.db; este método
     * cria somente as credenciais e não cria equipes, trabalhos ou atividades.
     */
    public static void initializeDemoAccounts() {
        try {
            populateAccounts(false);
        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Não foi possível preparar as contas de demonstração.",
                    e
            );
        }
    }

    /*
     * Simula a carga inicial de funcionários feita pela empresa.
     * Utilizado exclusivamente para preparar os dados de teste.
     */
    private static void populateEmployees() throws SQLException {

        String sql = """
                INSERT OR IGNORE INTO employees (name, email)
                VALUES (?, ?)
                """;

        try (Connection connection =
                     DriverManager.getConnection(
                             "jdbc:sqlite:" + DATABASE_PATH
                     );

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            for (TestEmployee employee : EMPLOYEES) {

                statement.setString(1, employee.name());
                statement.setString(2, employee.email());

                statement.addBatch();
            }

            statement.executeBatch();

            System.out.println(
                    "Funcionários de teste cadastrados com sucesso!"
            );
        }
    }

    /*
     * Garante que a tabela users possua a coluna role.
     * Caso ela não exista, realiza a migração sem apagar os dados.
     */
    private static void ensureRoleColumn(Connection connection)
            throws SQLException {

        boolean roleExists = false;

        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(
                     "PRAGMA table_info(users)"
             )) {

            while (resultSet.next()) {

                if ("role".equals(resultSet.getString("name"))) {
                    roleExists = true;
                    break;
                }
            }
        }

        if (!roleExists) {

            String sql = """
                    ALTER TABLE users
                    ADD COLUMN role TEXT NOT NULL
                    DEFAULT 'FUNCIONARIO'
                    CHECK (role IN ('FUNCIONARIO', 'GESTOR', 'DIRETOR'))
                    """;

            try (Statement statement = connection.createStatement()) {
                statement.execute(sql);
            }

            System.out.println(
                    "Coluna role adicionada à tabela users!"
            );
        }
    }

    /*
     * Consulta os funcionários no banco administrativo
     * e cria suas respectivas contas no banco da aplicação.
     */
    private static void populateAccounts(boolean printCredentials)
            throws SQLException {

        String findEmployeeSql = """
                SELECT id
                FROM employees
                WHERE email = ?
                """;

        String insertAccountSql = """
                INSERT INTO users (employee_id, password_hash, role)
                VALUES (?, ?, ?)
                ON CONFLICT(employee_id) DO NOTHING
                """;

        try (Connection administrativeConnection =
                     Database.getAdministrativeConnection();

             Connection applicationConnection =
                     Database.getConnection()) {

            applicationConnection.setAutoCommit(false);

            try {

                // Corrige a estrutura antes de preparar o INSERT.
                ensureRoleColumn(applicationConnection);

                try (PreparedStatement findEmployee =
                             administrativeConnection.prepareStatement(
                                     findEmployeeSql
                             );

                     PreparedStatement insertAccount =
                             applicationConnection.prepareStatement(
                                     insertAccountSql
                             )) {

                    for (TestEmployee employee : EMPLOYEES) {

                        // Apenas os três primeiros terão contas.
                        if (employee.password() == null) {
                            continue;
                        }

                        findEmployee.setString(1, employee.email());

                        int employeeId;

                        try (ResultSet resultSet =
                                     findEmployee.executeQuery()) {

                            if (!resultSet.next()) {
                                throw new SQLException(
                                        "Funcionário não encontrado: "
                                        + employee.email()
                                );
                            }

                            employeeId = resultSet.getInt("id");
                        }

                        String passwordHash =
                                PasswordHasher.hashPassword(
                                        employee.password()
                                );

                        insertAccount.setInt(1, employeeId);
                        insertAccount.setString(2, passwordHash);
                        insertAccount.setString(3, employee.role());

                        insertAccount.addBatch();
                    }

                    insertAccount.executeBatch();
                }

                applicationConnection.commit();

                System.out.println(
                        "Contas de teste criadas com sucesso!"
                );

            } catch (SQLException | RuntimeException e) {

                applicationConnection.rollback();
                throw e;

            } finally {

                applicationConnection.setAutoCommit(true);
            }
        }

        if (printCredentials) {
            printTestAccounts();
        }
    }

    /*
     * Exibe as credenciais dos usuários de teste no console.
     */
    private static void printTestAccounts() {

        System.out.println("\n========== CONTAS DE TESTE ==========");

        for (TestEmployee employee : EMPLOYEES) {

            if (employee.password() == null) {
                continue;
            }

            System.out.println("\nNome: " + employee.name());
            System.out.println("E-mail: " + employee.email());
            System.out.println("Senha: " + employee.password());
            System.out.println("Perfil: " + employee.role());
        }

        System.out.println("\n=====================================");
    }
}
