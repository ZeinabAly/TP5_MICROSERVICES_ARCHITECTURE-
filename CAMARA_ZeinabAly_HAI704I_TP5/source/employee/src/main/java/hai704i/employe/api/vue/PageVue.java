package hai704i.employe.api.vue;

import java.util.List;
import java.util.Map;

/**
 * L'enveloppe d'une collection.
 *
 * <p>Rendre un tableau JSON nu ferme la porte : on ne peut plus ajouter la
 * pagination ni les liens sans casser les clients déjà écrits.
 * L'enveloppe coûte trois champs et garde cette porte ouverte.
 */
public record PageVue<T>(List<T> elements, int page, int taille, long total,
                         Map<String, String> liens) {
}
