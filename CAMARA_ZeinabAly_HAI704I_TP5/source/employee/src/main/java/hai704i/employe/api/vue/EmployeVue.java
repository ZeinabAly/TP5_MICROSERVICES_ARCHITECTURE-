package hai704i.employe.api.vue;

import java.math.BigDecimal;
import java.time.LocalDate;

import hai704i.employe.domaine.Employe;

/**
 * La représentation d'un employé : ce qui circule sur le réseau.
 *
 * <p>Elle diffère de l'entité JPA en ajoutant
 * un champ calculé ({@code nomComplet}) qui n'existe dans aucune colonne,
 * et elle n'expose pas le numéro de version,
 * qui voyage dans l'en-tête {@code ETag} où il a sa place.
 */
public record EmployeVue(String matricule,
                         String nom,
                         String prenom,
                         String nomComplet,
                         String courriel,
                         String departement,
                         BigDecimal salaireMensuel,
                         LocalDate embaucheLe,
                         String self) {

    public static EmployeVue depuis(Employe e, String base) {
        return new EmployeVue(e.matricule(), e.nom(), e.prenom(),
                e.prenom() + " " + e.nom(), e.courriel(), e.departement(),
                e.salaireMensuel(), e.embaucheLe(),
                base + "/api/v1/employes/" + e.matricule());
    }
}
