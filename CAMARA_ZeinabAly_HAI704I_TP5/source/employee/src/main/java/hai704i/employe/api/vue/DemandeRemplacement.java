package hai704i.employe.api.vue;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Ce que le client envoie pour REMPLACER un employé (PUT).
 *
 * <p>Tous les champs modifiables sont obligatoires
 * (c'est la différence avec PATCH).
 * PUT dit « que la ressource soit ceci », pas « change ce champ ».
 */
public record DemandeRemplacement(
        @NotBlank @Size(min = 2, max = 60) String nom,
        @NotBlank @Size(min = 2, max = 60) String prenom,
        @NotBlank @Email String courriel,
        @NotBlank String departement,
        @NotNull @DecimalMin("0.01") BigDecimal salaireMensuel) {
}
