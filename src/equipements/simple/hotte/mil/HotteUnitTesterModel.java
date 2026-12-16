package equipements.simple.hotte.mil;

import java.util.Map;
import java.util.concurrent.TimeUnit;

import equipements.simple.hotte.mil.events.SetModeHotte;
import equipements.simple.hotte.mil.events.SwitchOffHotte;
import equipements.simple.hotte.mil.events.SwitchOnHotte;
import fr.sorbonne_u.devs_simulation.exceptions.MissingRunParameterException;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.models.annotations.ModelExternalEvents;
import fr.sorbonne_u.devs_simulation.models.interfaces.ModelI;
import fr.sorbonne_u.devs_simulation.scenarios.AbstractScenarioBasedAtomicModel;
import fr.sorbonne_u.devs_simulation.scenarios.SimulationScenario;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.AtomicSimulatorI;
import fr.sorbonne_u.devs_simulation.utils.StandardLogger;

@ModelExternalEvents(exported = {SwitchOnHotte.class,
		SwitchOffHotte.class,
		SetModeHotte.class})
public class HotteUnitTesterModel extends		AbstractScenarioBasedAtomicModel{

	
	private static final long	serialVersionUID = 1L;

	public static boolean		VERBOSE = false;

	public static boolean		DEBUG = false;


	public static final String	URI = HotteUnitTesterModel.class.getSimpleName();

	public static final String	SIMULATION_SCENARIO_RP_NAME = "SIMULATION_SCENARIO";
	
	public	HotteUnitTesterModel(
			String uri,
			TimeUnit simulatedTimeUnit,
			AtomicSimulatorI simulationEngine
			)
		{
			super(uri, simulatedTimeUnit, simulationEngine);

			if (VERBOSE || DEBUG) {
				
				this.getSimulationEngine().setLogger(new StandardLogger());
			}


			assert	HotteUnitTesterModel.implementationInvariants(this) :
					new NeoSim4JavaException(
							"Implementation Invariants violation: "
							+ "HotteUnitTesterModel."
							+ "implementationInvariants(this)");
			assert	HotteUnitTesterModel.invariants(this) :
					new NeoSim4JavaException(
							"Invariants violation: HotteUnitTesterModel."
							+ "invariants(this)");
		}
	
	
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
