package hai704i.employe.depot;

import java.util.List;
import java.util.Optional;

import hai704i.employe.domaine.Employe;

/**
 * La frontière de persistance.
 *
 * <p>C'est l'interface que le métier voit. Deux réalisations existent dans ce
 * projet :
 * <ol>
 *   <li>{@code EmployeDepotMemoire} -- un échafaudage trivial, pour mettre au
 *       point le comportement HTTP sans base de données ;</li>
 *   <li>{@code EmployeDepotJpa} -- la réalisation de l'application finale.</li>
 * </ol>
 *
 * <p>Passer de l'une à l'autre ne demande qu'un profil Spring. Aucune classe
 * du métier ni de l'API ne change. C'est tout l'intérêt d'avoir cette frontière.
 */
public interface EmployeDepot {

    List<Employe> tous(String departement);

    Optional<Employe> parMatricule(String matricule);

    boolean existe(String matricule);

    Employe enregistrer(Employe employe);

    void supprimer(String matricule);

    long compter();
}
