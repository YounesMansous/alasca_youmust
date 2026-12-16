package equipements.uncontrolable.mil;

import java.util.Map;
import java.util.concurrent.TimeUnit;

import equipements.uncontrolable.mil.events.ActivateMopAspirateurClassique;
import equipements.uncontrolable.mil.events.DeactivateMopAspirateurClassique;
import equipements.uncontrolable.mil.events.RefillWaterAspirateurClassique;
import equipements.uncontrolable.mil.events.SetHighAspirateurClassique;
import equipements.uncontrolable.mil.events.SetLowAspirateurClassique;
import equipements.uncontrolable.mil.events.SwitchOffAspirateurClassique;
import equipements.uncontrolable.mil.events.SwitchOnAspirateurClassique;
import fr.sorbonne_u.devs_simulation.exceptions.MissingRunParameterException;
import fr.sorbonne_u.devs_simulation.models.annotations.ModelExternalEvents;
import fr.sorbonne_u.devs_simulation.models.interfaces.ModelI;
import fr.sorbonne_u.devs_simulation.scenarios.AbstractScenarioBasedAtomicModel;
import fr.sorbonne_u.devs_simulation.scenarios.SimulationScenario;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.AtomicSimulatorI;
import fr.sorbonne_u.devs_simulation.utils.StandardLogger;

@ModelExternalEvents(exported = {SwitchOnAspirateurClassique.class,
								 SwitchOffAspirateurClassique.class,
								 SetHighAspirateurClassique.class,
								 SetLowAspirateurClassique.class,
								 ActivateMopAspirateurClassique.class,
								 DeactivateMopAspirateurClassique.class,
								 RefillWaterAspirateurClassique.class})
public class			AspirateurClassiqueUnitTesterModel
extends		AbstractScenarioBasedAtomicModel
{
	private static final long	serialVersionUID = 1L;
	/** si vrai, le modèle affiche des traces.								*/
	public static boolean		VERBOSE = false;
	/** si vrai, le modèle affiche des traces de débogage.					*/
	public static boolean		DEBUG = false;
	/** URI du modèle ; suffit tant qu'il n'y a qu'une instance.				*/
	public static final String	URI =
						AspirateurClassiqueUnitTesterModel.class.getSimpleName();
	/** nom du paramètre de lancement qui contient le scénario à jouer.		*/
	public static final String	SIMULATION_SCENARIO_RP_NAME =
														"SIMULATION_SCENARIO";

	/**
	 * crée le testeur ; il est créé par {@code constructSimulator()}, grâce à
	 * son descripteur.
	 *
	 * @param uri					URI du modèle.
	 * @param simulatedTimeUnit		unité du temps simulé.
	 * @param simulationEngine		moteur de simulation du modèle.
	 */
	public				AspirateurClassiqueUnitTesterModel(
		String uri,
		TimeUnit simulatedTimeUnit,
		AtomicSimulatorI simulationEngine
		)
	{
		super(uri, simulatedTimeUnit, simulationEngine);

		if (VERBOSE || DEBUG) {
			this.getSimulationEngine().setLogger(new StandardLogger());
		}
	}

	@Override
	public void			setSimulationRunParameters(
		Map<String, Object> simParams
		) throws MissingRunParameterException
	{
		String scenarioName = ModelI.createRunParameterName(
									this.getURI(), SIMULATION_SCENARIO_RP_NAME);

		assert	simParams != null :
				new MissingRunParameterException("simParams != null");
		assert	simParams.containsKey(scenarioName) :
				new MissingRunParameterException(scenarioName);

		this.setSimulationScenario(
							(SimulationScenario) simParams.get(scenarioName));
	}
}
// -----------------------------------------------------------------------------
