package hai704i.employe.depot.jpa;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Interface Spring Data : aucune implémentation à écrire.
 * Le nom de la méthode suffit à engendrer la requête.
 */
public interface EmployeJpa extends JpaRepository<EmployeEntite, String> {

    List<EmployeEntite> findByDepartementIgnoreCaseOrderByMatricule(String departement);

    List<EmployeEntite> findAllByOrderByMatricule();
}
