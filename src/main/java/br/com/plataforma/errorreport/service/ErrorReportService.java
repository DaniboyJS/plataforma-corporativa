
package br.com.plataforma.errorreport.service;

import br.com.plataforma.errorreport.repository.ErrorReportRepository;
import br.com.plataforma.errorreport.model.ErrorReport;
import br.com.plataforma.login.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.Locale;

public class ErrorReportService {

    private final ErrorReportRepository errorReportRepository;
    private final UserRepository userRepository;

    public ErrorReportService(
            ErrorReportRepository errorReportRepository,
            UserRepository userRepository) {

        this.errorReportRepository = errorReportRepository;
        this.userRepository = userRepository;
    }

    public ErrorReport submitReport(
            String reporterName,
            String reporterEmail,
            String description) {

        if (reporterName == null || reporterName.isBlank()) {
            throw new IllegalArgumentException(
                    "Informe seu nome."
            );
        }

        if (reporterEmail == null || reporterEmail.isBlank()) {
            throw new IllegalArgumentException(
                    "Informe seu e-mail corporativo."
            );
        }

        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException(
                    "Descreva o problema encontrado."
            );
        }

        if (description.trim().length() > 4000) {
            throw new IllegalArgumentException(
                    "A mensagem deve ter no máximo 4.000 caracteres."
            );
        }

        String normalizedName = reporterName.trim();
        String normalizedEmail = reporterEmail.trim()
                .toLowerCase(Locale.ROOT);

        if (!normalizedEmail.matches(
                "^[\\p{L}0-9+_.-]+@[\\p{L}0-9.-]+\\.[\\p{L}]{2,}$")) {

            throw new IllegalArgumentException(
                    "Informe um e-mail válido."
            );
        }

        if (!userRepository.emailExists(normalizedEmail)) {
            throw new IllegalArgumentException(
                    "O e-mail informado não pertence a um funcionário cadastrado."
            );
        }

        ErrorReport report = new ErrorReport(
                0,
                normalizedName,
                normalizedEmail,
                description.trim(),
                LocalDateTime.now()
        );

        ErrorReport savedReport = errorReportRepository.save(report);

        simulateSendingToHR(savedReport);

        return savedReport;
    }

    private void simulateSendingToHR(ErrorReport report) {

        System.out.println("\n========================================");
        System.out.println("SIMULAÇÃO DE ENVIO DE RELATO AO RH");
        System.out.println("========================================");
        System.out.println("Destinatário: RH");
        System.out.println("Funcionário: " + report.getReporterName());
        System.out.println("E-mail: " + report.getReporterEmail());
        System.out.println("Data: " + report.getCreatedAt());
        System.out.println("Descrição: " + report.getDescription());
        System.out.println("========================================\n");
    }
}
