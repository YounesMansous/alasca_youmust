package equipements.modulable;

/**
 * Le résultat d'un appui sur le bouton Start : soit le cycle démarre, soit la
 * machine signale ce qui l'en empêche. Les problèmes sont vérifiés dans cet
 * ordre, et c'est le premier rencontré qui est renvoyé.
 */
public enum MachineCafeAutomatiqueStartResult {
	STARTED,			// toutes les conditions sont réunies : le cycle démarre
	BUSY,				// un cycle est déjà en cours
	NO_DRINK_SELECTED,	// aucune boisson n'a été choisie
	MISSING_WATER,		// pas assez d'eau pour la boisson (rinçage compris)
	MISSING_MILK,		// pas assez de lait pour la boisson
	MISSING_BEANS,		// pas assez de grains pour l'intensité choisie
	NO_POWER			// le HEM suspend la machine (puissance à 0)
}
