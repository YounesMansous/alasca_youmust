package equipements.modulable;

/**
 * Les phases de la machine à café, dans l'ordre du cycle.
 */
public enum MachineCafeAutomatiqueState {
	OFF,			// veille : la machine attend qu'on appuie sur Start
	WARMING_UP,		// chaudière à fond, jusqu'à la température de travail
	RINSING,		// chaudière et pompe (rinçage automatique après la chauffe)
	GRINDING,		// broyeur en marche
	PRE_INFUSION,	// pompe à faible débit
	BREWING,		// pompe et chaudière : infusion de la boisson
	STEAMING,		// chaudière vapeur, pour les boissons au lait
	READY_HOT,		// boisson servie, maintien au chaud (thermostat)
	ECO_STANDBY		// maintien à température réduite
}
