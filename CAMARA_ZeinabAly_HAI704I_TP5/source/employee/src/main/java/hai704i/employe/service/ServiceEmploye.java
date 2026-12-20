package hai704i.employe.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import hai704i.employe.depot.EmployeDepot;
import hai704i.employe.domaine.Employe;

/**
 * Les règles métier.
 *
 * <p>Aucune annotation web n'existe ici.
 * Ce service ignore qu'il existe un protocole HTTP.
 * Il rend des objets du métier ou lève une faute du métier ;
 * c'est la couche API qui décidera du code de statut correspondant.
 */
@Service
public class ServiceEmploye {

    private final EmployeDepot depot;

    /**
     * Mémoire des clés d'idempotence : clé -> matricule créé.
     *
     * <p>L'idempotence n'est pas une propriété que POST possède ; c'est
     * quelque chose que l'on construit.
     * Ici, une clé fournie par le client est retenue avec l'employé créé ;
     * une seconde demande portant la MÊME clé rend le MÊME employé
     * au lieu d'en créer un second.
     */
    private final Map<String, String> clesIdempotence = new ConcurrentHashMap<>();

    ServiceEmploye(EmployeDepot depot) {
        this.depot = depot;
    }

    public List<Employe> lister(String departement) {
        return depot.tous(departement);
    }

    public Employe parMatricule(String matricule) {
        return depot.parMatricule(matricule)
                .orElseThrow(() -> new Introuvable(
                        "aucun employé de matricule " + matricule));
    }

    public long compter() {
        return depot.compter();
    }

    /** @return l'employé créé, et s'il s'agit d'un rejeu */
    public Creation creer(String matricule, String nom, String prenom, String courriel,
                          String departement, BigDecimal salaire, String cleIdempotence) {

        if (cleIdempotence != null && !cleIdempotence.isBlank()) {
            String deja = clesIdempotence.get(cleIdempotence);
            if (deja != null) {
                return new Creation(parMatricule(deja), true);
            }
        }
        if (depot.existe(matricule)) {
            throw new Conflit("le matricule " + matricule + " est déjà attribué");
        }
        Employe cree = depot.enregistrer(new Employe(matricule, nom, prenom, courriel,
                departement, salaire, LocalDate.now(), 1));
        if (cleIdempotence != null && !cleIdempotence.isBlank()) {
            clesIdempotence.put(cleIdempotence, matricule);
        }
        return new Creation(cree, false);
    }

    /**
     * Remplacement intégral (PUT) : tous les champs modifiables sont fournis,
     * et ceux qui ne le sont pas reprennent leur valeur par défaut.
     * PUT n'est pas « mettre à jour » ; c'est « que la ressource soit CECI ».
     */
    public Employe remplacer(String matricule, String nom, String prenom, String courriel,
                             String departement, BigDecimal salaire, String versionAttendue) {
        Employe actuel = parMatricule(matricule);
        verifierVersion(actuel, versionAttendue);
        Employe remplace = new Employe(matricule, nom, prenom, courriel, departement,
                salaire, actuel.embaucheLe(), actuel.version() + 1);
        return depot.enregistrer(remplace);
    }

    /**
     * Modification partielle (PATCH) : seuls les champs présents sont
     * appliqués.
     * C'est ce qui le distingue de PUT.
     */
    public Employe modifier(String matricule, String nom, String prenom, String courriel,
                            String departement, BigDecimal salaire, String versionAttendue) {
        Employe actuel = parMatricule(matricule);
        verifierVersion(actuel, versionAttendue);
        return depot.enregistrer(actuel.avec(nom, prenom, courriel, departement, salaire));
    }

    /**
     * Suppression.
     * L'effet visé (« cet employé n'est plus là ») est le même qu'on l'appelle une ou dix fois.
     * DELETE est idempotent.
     * Cela ne veut pas dire que toutes les réponses portent le même code.
     */
    public void supprimer(String matricule) {
        depot.supprimer(matricule);
    }

    private void verifierVersion(Employe actuel, String versionAttendue) {
        if (versionAttendue == null || versionAttendue.isBlank()) {
            throw new PreconditionEchouee("en-tête If-Match attendu");
        }
        String attendu = versionAttendue.replace("\"", "").replace("W/", "").trim();
        if (!attendu.equals(String.valueOf(actuel.version()))) {
            throw new PreconditionEchouee(
                    "l'employé a changé depuis la version " + attendu);
        }
    }

    public record Creation(Employe employe, boolean rejeu) { }
}
