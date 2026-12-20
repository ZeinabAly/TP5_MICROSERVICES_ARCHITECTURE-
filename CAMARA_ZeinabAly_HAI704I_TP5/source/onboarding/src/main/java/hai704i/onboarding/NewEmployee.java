package hai704i.onboarding;

import java.math.BigDecimal;

/** Same JSON shape as the creation request of the Employee service. */
public record NewEmployee(String matricule, String nom, String prenom, String courriel,
                          String departement, BigDecimal salaireMensuel) { }
