package equipements.variable.refrigerateur.mil;

import java.util.Map;
import java.util.concurrent.TimeUnit;

import equipements.variable.refrigerateur.mil.events.Cool;
import equipements.variable.refrigerateur.mil.events.DoNotCool;
import equipements.variable.refrigerateur.mil.events.SetModeRefrigerateur;
import equipements.variable.refrigerateur.mil.events.SwitchOffRefrigerateur;
import equipements.variable.refrigerateur.mil.events.SwitchOnRefrigerateur;
import equipements.variable.refrigerateur.mil.events.SuspendRefrigerateur;
import equipements.variable.refrigerateur.mil.events.ResumeRefrigerateur;
import fr.sorbonne_u.devs_simulation.exceptions.MissingRunParameterException;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.models.annotations.ModelExternalEvents;
import fr.sorbonne_u.devs_simulation.models.interfaces.ModelI;
import fr.sorbonne_u.devs_simulation.scenarios.AbstractScenarioBasedAtomicModel;
import fr.sorbonne_u.devs_simulation.scenarios.SimulationScenario;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.AtomicSimulatorI;
import fr.sorbonne_u.devs_simulation.utils.StandardLogger;

// Le testeur envoie les 7 evenements du frigo, aux instants ecrits dans
// le scenario du lanceur. Par rapport a la hotte : Cool, DoNotCool,
// Suspend et Resume en plus.
@ModelExternalEvents(exported = {SwitchOnRefrigerateur.class,
		SwitchOffRefrigerateur.class,
		SetModeRefrigerateur.class,
		Cool.class,
		DoNotCool.class,
		SuspendRefrigerateur.class,
		ResumeRefrigerateur.class})
public class RefrigerateurUnitTesterModel extends		AbstractScenarioBasedAtomicModel{


	private static final long	serialVersionUID = 1L;

	public static boolean		VERBOSE = false;

	public static boolean		DEBUG = false;


	public static final String	URI = RefrigerateurUnitTesterModel.class.getSimpleName();

	public static final String	SIMULATION_SCENARIO_RP_NAME = "SIMULATION_SCENARIO";

	public	RefrigerateurUnitTesterModel(
			String uri,
			TimeUnit simulatedTimeUnit,
			AtomicSimulatorI simulationEngine
			)
		{
			super(uri, simulatedTimeUnit, simulationEngine);

			if (VERBOSE || DEBUG) {

				this.getSimulationEngine().setLogger(new StandardLogger());
			}


			assert	RefrigerateurUnitTesterModel.implementationInvariants(this) :
					new NeoSim4JavaException(
							"Implementation Invariants violation: "
							+ "RefrigerateurUnitTesterModel."
							+ "implementationInvariants(this)");
			assert	RefrigerateurUnitTesterModel.invariants(this) :
					new NeoSim4JavaException(
							"Invariants violation: RefrigerateurUnitTesterModel."
							+ "invariants(this)");
		}


	// Le scenario est donne par le lanceur dans les parametres de la
	// simulation ; on le recupere ici.
	@Override
	public void			setSimulationRunParameters(
		Map<String, Object> simParams
		) throws MissingRunParameterException
	{
		String testScenarioName = ModelI.createRunParameterName(this.getURI(),
														SIMULATION_SCENARIO_RP_NAME);

		assert	simParams != null :
				new MissingRunParameterException("simParams != null");
		assert	simParams.containsKey(testScenarioName) :
				new MissingRunParameterException(testScenarioName);

		this.setSimulationScenario((SimulationScenario)
										simParams.get(testScenarioName));
	}
}
