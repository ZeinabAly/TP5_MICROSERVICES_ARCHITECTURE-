package hai704i.employe.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import hai704i.employe.depot.EmployeDepot;
import hai704i.employe.domaine.Employe;

/**
 * Tests du métier, sans Spring, sans base et sans réseau.
 *
 * <p>C'est possible parce que {@link ServiceEmploye} ne dépend que de
 * l'interface {@link EmployeDepot} et on lui en fournit une réalisation de
 * test en quelques lignes.
 * Un service qui dépendrait directement de JPA exigerait ici une base de données.
 */
class ServiceEmployeTest {

    /** Dépôt de test. */
    static class DepotDeTest implements EmployeDepot {
        private final Map<String, Employe> contenu = new ConcurrentHashMap<>();

        @Override
        public List<Employe> tous(String departement) {
            List<Employe> r = new ArrayList<>(contenu.values());
            if (departement != null) {
                r.removeIf(e -> !e.departement().equalsIgnoreCase(departement));
            }
            r.sort(Comparator.comparing(Employe::matricule));
            return r;
        }

        @Override
        public Optional<Employe> parMatricule(String m) {
            return Optional.ofNullable(contenu.get(m));
        }

        @Override
        public boolean existe(String m) {
            return contenu.containsKey(m);
        }

        @Override
        public Employe enregistrer(Employe e) {
            contenu.put(e.matricule(), e);
            return e;
        }

        @Override
        public void supprimer(String m) {
            contenu.remove(m);
        }

        @Override
        public long compter() {
            return contenu.size();
        }
    }

    private ServiceEmploye service;

    @BeforeEach
    void preparer() {
        DepotDeTest depot = new DepotDeTest();
        depot.enregistrer(new Employe("E-1001", "Lovelace", "Ada", "ada@example.org",
                "Études", new BigDecimal("3100.00"), LocalDate.of(2024, 9, 1), 1));
        service = new ServiceEmploye(depot);
    }

    @Test
    @DisplayName("lister rend les employés triés par matricule")
    void lister() {
        assertEquals(1, service.lister(null).size());
        assertEquals("E-1001", service.lister(null).get(0).matricule());
    }

    @Test
    @DisplayName("lister filtre par département")
    void listerParDepartement() {
        assertEquals(1, service.lister("Études").size());
        assertEquals(0, service.lister("Exploitation").size());
    }

    @Test
    @DisplayName("un matricule inconnu lève Introuvable")
    void inconnu() {
        assertThrows(Introuvable.class, () -> service.parMatricule("E-9999"));
    }

    @Test
    @DisplayName("la création rend un employé en version 1")
    void creer() {
        var c = service.creer("E-2001", "Hopper", "Grace", "grace@example.org",
                "Exploitation", new BigDecimal("3450.00"), null);
        assertFalse(c.rejeu());
        assertEquals(1, c.employe().version());
        assertEquals(2, service.compter());
    }

    @Test
    @DisplayName("un matricule déjà pris lève Conflit")
    void doublon() {
        assertThrows(Conflit.class, () -> service.creer("E-1001", "X", "Y",
                "x@example.org", "Études", new BigDecimal("1000.00"), null));
    }

    @Test
    @DisplayName("rejouer la même clé d'idempotence ne crée pas un second employé")
    void idempotence() {
        var premier = service.creer("E-2002", "Turing", "Alan", "alan@example.org",
                "Études", new BigDecimal("3600.00"), "cle-42");
        var second = service.creer("E-2002", "Turing", "Alan", "alan@example.org",
                "Études", new BigDecimal("3600.00"), "cle-42");
        assertFalse(premier.rejeu());
        assertTrue(second.rejeu());
        assertEquals(premier.employe().matricule(), second.employe().matricule());
        assertEquals(2, service.compter());
    }

    @Test
    @DisplayName("la modification partielle ne touche que les champs fournis")
    void modificationPartielle() {
        Employe modifie = service.modifier("E-1001", null, null, null,
                "Exploitation", null, "\"1\"");
        assertEquals("Exploitation", modifie.departement());
        assertEquals("Lovelace", modifie.nom());
        assertEquals(new BigDecimal("3100.00"), modifie.salaireMensuel());
    }

    @Test
    @DisplayName("la modification incrémente la version")
    void versionIncrementee() {
        Employe modifie = service.modifier("E-1001", null, null, null,
                "Exploitation", null, "\"1\"");
        assertEquals(2, modifie.version());
    }

    @Test
    @DisplayName("une version périmée lève PreconditionEchouee")
    void versionPerimee() {
        service.modifier("E-1001", null, null, null, "Exploitation", null, "\"1\"");
        assertThrows(PreconditionEchouee.class, () -> service.modifier("E-1001",
                null, null, null, "Études", null, "\"1\""));
    }

    @Test
    @DisplayName("sans If-Match, la modification est refusée")
    void sansCondition() {
        assertThrows(PreconditionEchouee.class, () -> service.modifier("E-1001",
                null, null, null, "Études", null, null));
    }

    @Test
    @DisplayName("le remplacement écrase tous les champs modifiables")
    void remplacement() {
        Employe remplace = service.remplacer("E-1001", "Byron", "Augusta",
                "augusta@example.org", "Direction", new BigDecimal("4000.00"), "\"1\"");
        assertEquals("Byron", remplace.nom());
        assertEquals("Direction", remplace.departement());
        assertEquals(new BigDecimal("4000.00"), remplace.salaireMensuel());
    }

    @Test
    @DisplayName("supprimer deux fois laisse le même état : l'effet est idempotent")
    void suppressionIdempotente() {
        service.supprimer("E-1001");
        long apresUne = service.compter();
        service.supprimer("E-1001");
        assertEquals(apresUne, service.compter());
        assertEquals(0, service.compter());
    }

    @Test
    @DisplayName("la date d'embauche survit à une modification")
    void embaucheConservee() {
        Employe avant = service.parMatricule("E-1001");
        Employe apres = service.modifier("E-1001", null, null, null, "Exploitation",
                null, "\"1\"");
        assertNotNull(apres.embaucheLe());
        assertEquals(avant.embaucheLe(), apres.embaucheLe());
    }
}
