package equipements.modulable.mil;

import java.util.Map;
import java.util.concurrent.TimeUnit;

import equipements.modulable.mil.events.EndHeatingMachineCafeAutomatique;
import equipements.modulable.mil.events.PressStartMachineCafeAutomatique;
import equipements.modulable.mil.events.SetPowerLevelMachineCafeAutomatique;
import equipements.modulable.mil.events.StartBrewingMachineCafeAutomatique;
import equipements.modulable.mil.events.StartEcoStandByMachineCafeAutomatique;
import equipements.modulable.mil.events.StartGrindingMachineCafeAutomatique;
import equipements.modulable.mil.events.StartHeatingMachineCafeAutomatique;
import equipements.modulable.mil.events.StartInfusingMachineCafeAutomatique;
import equipements.modulable.mil.events.StartReadyMachineCafeAutomatique;
import equipements.modulable.mil.events.StartRinsingMachineCafeAutomatique;
import equipements.modulable.mil.events.StartSteamingMachineCafeAutomatique;
import equipements.modulable.mil.events.SwitchOffMachineCafeAutomatique;
import fr.sorbonne_u.devs_simulation.exceptions.MissingRunParameterException;
import fr.sorbonne_u.devs_simulation.models.annotations.ModelExternalEvents;
import fr.sorbonne_u.devs_simulation.models.interfaces.ModelI;
import fr.sorbonne_u.devs_simulation.scenarios.AbstractScenarioBasedAtomicModel;
import fr.sorbonne_u.devs_simulation.scenarios.SimulationScenario;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.AtomicSimulatorI;

@ModelExternalEvents(exported = { PressStartMachineCafeAutomatique.class, SwitchOffMachineCafeAutomatique.class,
		StartRinsingMachineCafeAutomatique.class, StartGrindingMachineCafeAutomatique.class,
		StartInfusingMachineCafeAutomatique.class, StartBrewingMachineCafeAutomatique.class,
		StartSteamingMachineCafeAutomatique.class, StartReadyMachineCafeAutomatique.class,
		StartEcoStandByMachineCafeAutomatique.class, StartHeatingMachineCafeAutomatique.class,
		EndHeatingMachineCafeAutomatique.class, SetPowerLevelMachineCafeAutomatique.class })
public class MachineCafeAutomatiqueUnitTesterModel extends AbstractScenarioBasedAtomicModel {
	
	private static final long serialVersionUID = 1L;
	public static final String URI = MachineCafeAutomatiqueUnitTesterModel.class.getSimpleName();
	public static final String SIMULATION_SCENARIO_RP_NAME = "SIMULATION_SCENARIO";

	public MachineCafeAutomatiqueUnitTesterModel(String uri, TimeUnit simulatedTimeUnit,
			AtomicSimulatorI simulationEngine) {
		super(uri, simulatedTimeUnit, simulationEngine);
	}

	@Override
	public void setSimulationRunParameters(Map<String, Object> simParams) throws MissingRunParameterException {
		String scenarioName = ModelI.createRunParameterName(this.getURI(), SIMULATION_SCENARIO_RP_NAME);

		assert simParams != null : new MissingRunParameterException("simParams != null");
		assert simParams.containsKey(scenarioName) : new MissingRunParameterException(scenarioName);

		this.setSimulationScenario((SimulationScenario) simParams.get(scenarioName));
	}
}
