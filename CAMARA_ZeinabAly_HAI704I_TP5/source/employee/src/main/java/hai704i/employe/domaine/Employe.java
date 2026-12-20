package hai704i.employe.domaine;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * L'employé, tel que le métier le connaît.
 *
 * <p>Aucune annotation associée à ce type : ni JPA, ni Jackson, ni Spring.
 * Ce type ignore qu'il existe une base de données et qu'il existe un réseau.
 * C'est précisément ce qui permet de changer l'une ou l'autre sans y toucher.
 */
public record Employe(String matricule,
                      String nom,
                      String prenom,
                      String courriel,
                      String departement,
                      BigDecimal salaireMensuel,
                      LocalDate embaucheLe,
                      int version) {

    /** Applique une modification partielle : seuls les champs fournis changent. */
    public Employe avec(String nom, String prenom, String courriel,
                        String departement, BigDecimal salaire) {
        return new Employe(matricule,
                nom == null ? this.nom : nom,
                prenom == null ? this.prenom : prenom,
                courriel == null ? this.courriel : courriel,
                departement == null ? this.departement : departement,
                salaire == null ? this.salaireMensuel : salaire,
                embaucheLe,
                version + 1);
    }
}