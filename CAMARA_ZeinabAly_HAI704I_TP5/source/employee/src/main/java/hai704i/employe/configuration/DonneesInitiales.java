package hai704i.employe.configuration;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import hai704i.employe.depot.EmployeDepot;
import hai704i.employe.domaine.Employe;

/**
 * Amorçage : trois employés, pour que le service soit utilisable dès le
 * premier démarrage.
 * Si la base en contient déjà, on n'y touche pas.
 * Les données survivent à un redémarrage.
 */
@Configuration
public class DonneesInitiales {

    @Bean
    ApplicationRunner amorcer(EmployeDepot depot) {
        return args -> {
            if (depot.compter() > 0) {
                System.out.println("Base déjà peuplée : " + depot.compter() + " employé(s).");
                return;
            }
            depot.enregistrer(new Employe("E-1001", "Lovelace", "Ada",
                    "ada.lovelace@example.org", "Études",
                    new BigDecimal("3100.00"), LocalDate.of(2024, 9, 1), 1));
            depot.enregistrer(new Employe("E-1002", "Hopper", "Grace",
                    "grace.hopper@example.org", "Exploitation",
                    new BigDecimal("3450.00"), LocalDate.of(2023, 3, 15), 1));
            depot.enregistrer(new Employe("E-1003", "Turing", "Alan",
                    "alan.turing@example.org", "Études",
                    new BigDecimal("3600.00"), LocalDate.of(2022, 11, 2), 1));
            System.out.println("Base initialisée : " + depot.compter() + " employé(s).");
        };
    }
}
