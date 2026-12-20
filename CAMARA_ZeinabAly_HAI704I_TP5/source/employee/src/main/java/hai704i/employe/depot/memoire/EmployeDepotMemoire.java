package hai704i.employe.depot.memoire;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

import hai704i.employe.depot.EmployeDepot;
import hai704i.employe.domaine.Employe;

/**
 * Réalisation en mémoire -- ÉCHAFAUDAGE DE MISE AU POINT.
 *
 * <p>Implémentation triviale : une {@code Map}.
 * Elle existe pour que l'on puisse régler les codes de statut,
 * les en-têtes et les représentations,
 * sans qu'une erreur de mapping JPA vienne brouiller le diagnostic.
 * Quand le comportement HTTP est juste, on bascule sur la réalisation JPA.
 * Si quelque chose casse, on sait alors que ça vient de la persistance.
 *
 * <p>Activation : {@code --spring.profiles.active=memoire}.
 */
@Repository
@Profile("memoire")
public class EmployeDepotMemoire implements EmployeDepot {

    private final Map<String, Employe> employes = new ConcurrentHashMap<>();

    @Override
    public List<Employe> tous(String departement) {
        List<Employe> resultat = new ArrayList<>();
        for (Employe e : employes.values()) {
            if (departement == null || e.departement().equalsIgnoreCase(departement)) {
                resultat.add(e);
            }
        }
        resultat.sort(Comparator.comparing(Employe::matricule));
        return resultat;
    }

    @Override
    public Optional<Employe> parMatricule(String matricule) {
        return Optional.ofNullable(employes.get(matricule));
    }

    @Override
    public boolean existe(String matricule) {
        return employes.containsKey(matricule);
    }

    @Override
    public Employe enregistrer(Employe employe) {
        employes.put(employe.matricule(), employe);
        return employe;
    }

    @Override
    public void supprimer(String matricule) {
        employes.remove(matricule);
    }

    @Override
    public long compter() {
        return employes.size();
    }
}
