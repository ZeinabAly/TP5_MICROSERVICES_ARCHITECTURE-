package hai704i.employe;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Point d'entrée du service Employé.
 *
 * <p>{@code @SpringBootApplication} active la configuration automatique
 * et le balayage du paquetage courant et de ses sous-paquetages.
 * Il n'y a donc rien à énumérer à la main.
 */
@SpringBootApplication
public class Application {

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
