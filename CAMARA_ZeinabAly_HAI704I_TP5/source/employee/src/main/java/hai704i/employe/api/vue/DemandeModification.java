package hai704i.employe.api.vue;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

/**
 * Ce que le client envoie pour MODIFIER partiellement un employé (PATCH).
 *
 * <p>Chaque champ est facultatif ; seuls ceux qui sont présents sont
 * appliqués. Les contraintes ne portent donc que sur les valeurs fournies.
 */
public record DemandeModification(
        @Size(min = 2, max = 60, message = "le nom doit compter de 2 à 60 caractères")
        String nom,

        @Size(min = 2, max = 60, message = "le prénom doit compter de 2 à 60 caractères")
        String prenom,

        @Email(message = "courriel invalide")
        String courriel,

        String departement,

        @DecimalMin(value = "0.01", message = "le salaire mensuel doit être strictement positif")
        BigDecimal salaireMensuel) {
}
