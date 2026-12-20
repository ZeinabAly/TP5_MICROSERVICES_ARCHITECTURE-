package hai704i.employe.depot.jpa;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import hai704i.employe.domaine.Employe;

/**
 * Ce que la base stocke.
 *
 * <p>Cette classe n'est ni la représentation HTTP, ni le type du métier.
 * Elle porte les contraintes du stockage :
 * (i) un constructeur sans argument exigé par JPA,
 * (ii) des champs mutables, et
 * (iii) des longueurs de colonnes.
 * Aucune de ces contraintes n'a de raison d'apparaître dans le JSON rendu au client.
 * Inversement, le JSON peut exposer des champs calculés qui n'existent dans aucune colonne.
 *
 * <p>C'est pourquoi on ne renvoie jamais une entité JPA directement depuis un contrôleur.
 */
@Entity
@Table(name = "EMPLOYE")
public class EmployeEntite {

    @Id
    @Column(name = "MATRICULE", length = 8)
    private String matricule;

    @Column(name = "NOM", nullable = false, length = 60)
    private String nom;

    @Column(name = "PRENOM", nullable = false, length = 60)
    private String prenom;

    @Column(name = "COURRIEL", nullable = false, length = 120)
    private String courriel;

    @Column(name = "DEPARTEMENT", nullable = false, length = 60)
    private String departement;

    @Column(name = "SALAIRE_MENSUEL", nullable = false, precision = 10, scale = 2)
    private BigDecimal salaireMensuel;

    @Column(name = "EMBAUCHE_LE", nullable = false)
    private LocalDate embaucheLe;

    /** Numéro de version : il sert d'ETag et change à chaque modification. */
    @Column(name = "VERSION_EMP", nullable = false)
    private int version;

    protected EmployeEntite() {
        // exigé par JPA
    }

    public static EmployeEntite depuis(Employe e) {
        EmployeEntite entite = new EmployeEntite();
        entite.matricule = e.matricule();
        entite.majDepuis(e);
        entite.embaucheLe = e.embaucheLe();
        return entite;
    }

    public void majDepuis(Employe e) {
        this.nom = e.nom();
        this.prenom = e.prenom();
        this.courriel = e.courriel();
        this.departement = e.departement();
        this.salaireMensuel = e.salaireMensuel();
        this.version = e.version();
    }

    public Employe vers() {
        return new Employe(matricule, nom, prenom, courriel, departement,
                salaireMensuel, embaucheLe, version);
    }
}
