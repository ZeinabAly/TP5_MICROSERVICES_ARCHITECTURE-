package hai704i.employe.service;

/**
 * La demande est bien formée mais contredit l'état courant :
 * e.g., un matricule déjà attribué.
 * Se traduit par un 409.
 */
public class Conflit extends RuntimeException {
    public Conflit(String message) {
        super(message);
    }
}
