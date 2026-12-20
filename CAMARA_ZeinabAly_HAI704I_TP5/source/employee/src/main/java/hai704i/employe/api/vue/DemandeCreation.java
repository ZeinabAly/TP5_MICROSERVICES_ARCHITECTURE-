package hai704i.employe.api.vue;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Ce que le client envoie pour créer un employé. */
public record DemandeCreation(
        @NotBlank(message = "le matricule est obligatoire")
        @Pattern(regexp = "E-\\d{4}", message = "matricule attendu sous la forme E-0000")
        String matricule,

        @NotBlank(message = "le nom est obligatoire")
        @Size(min = 2, max = 60, message = "le nom doit compter de 2 à 60 caractères")
        String nom,

        @NotBlank(message = "le prénom est obligatoire")
        @Size(min = 2, max = 60, message = "le prénom doit compter de 2 à 60 caractères")
        String prenom,

        @NotBlank(message = "le courriel est obligatoire")
        @Email(message = "courriel invalide")
        String courriel,

        @NotBlank(message = "le département est obligatoire")
        String departement,

        @NotNull(message = "le salaire mensuel est obligatoire")
        @DecimalMin(value = "0.01", message = "le salaire mensuel doit être strictement positif")
        BigDecimal salaireMensuel) {
}
