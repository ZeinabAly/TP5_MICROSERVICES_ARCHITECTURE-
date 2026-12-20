package hai704i.employe.depot.jpa;

import java.util.List;
import java.util.Optional;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import hai704i.employe.depot.EmployeDepot;
import hai704i.employe.domaine.Employe;

/**
 * L'adaptateur de persistance -- réalisation de l'application FINALE.
 *
 * <p>Il traduit dans les deux sens entre le vocabulaire du métier
 * ({@link Employe}) et celui du stockage ({@link EmployeEntite}).
 * C'est le seul endroit du programme où les deux se rencontrent.
 * Le service, les contrôleurs et les représentations ignorent
 * jusqu'à l'existence de JPA.
 *
 * <p>Actif par défaut ;
 * le profil {@code memoire} active l'échafaudage à sa place.
 */
@Repository
@Profile("!memoire")
public class EmployeDepotJpa implements EmployeDepot {

    private final EmployeJpa jpa;

    EmployeDepotJpa(EmployeJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Employe> tous(String departement) {
        List<EmployeEntite> entites = (departement == null)
                ? jpa.findAllByOrderByMatricule()
                : jpa.findByDepartementIgnoreCaseOrderByMatricule(departement);
        return entites.stream().map(EmployeEntite::vers).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Employe> parMatricule(String matricule) {
        return jpa.findById(matricule).map(EmployeEntite::vers);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existe(String matricule) {
        return jpa.existsById(matricule);
    }

    @Override
    @Transactional
    public Employe enregistrer(Employe employe) {
        Optional<EmployeEntite> existante = jpa.findById(employe.matricule());
        if (existante.isPresent()) {
            existante.get().majDepuis(employe);
        } else {
            jpa.save(EmployeEntite.depuis(employe));
        }
        return employe;
    }

    @Override
    @Transactional
    public void supprimer(String matricule) {
        jpa.deleteById(matricule);
    }

    @Override
    @Transactional(readOnly = true)
    public long compter() {
        return jpa.count();
    }
}
