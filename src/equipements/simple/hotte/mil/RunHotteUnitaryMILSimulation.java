package equipements.simple.hotte.mil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import equipements.simple.HotteMode;
import equipements.simple.hotte.mil.events.SetModeHotte;
import equipements.simple.hotte.mil.events.SwitchOffHotte;
import equipements.simple.hotte.mil.events.SwitchOnHotte;
import fr.sorbonne_u.devs_simulation.architectures.Architecture;
import fr.sorbonne_u.devs_simulation.architectures.ArchitectureI;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.hioa.architectures.AtomicHIOA_Descriptor;
import fr.sorbonne_u.devs_simulation.models.architectures.AbstractAtomicModelDescriptor;
import fr.sorbonne_u.devs_simulation.models.architectures.AtomicModelDescriptor;
import fr.sorbonne_u.devs_simulation.models.architectures.CoupledModelDescriptor;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.events.EventSink;
import fr.sorbonne_u.devs_simulation.models.events.EventSource;
import fr.sorbonne_u.devs_simulation.models.interfaces.ModelI;
import fr.sorbonne_u.devs_simulation.models.time.Duration;
import fr.sorbonne_u.devs_simulation.models.time.Time;
import fr.sorbonne_u.devs_simulation.scenarios.SimulationScenario;
import fr.sorbonne_u.devs_simulation.scenarios.SimulationStep;
import fr.sorbonne_u.devs_simulation.simulators.SimulationEngine;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.SimulationReportI;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.SimulatorI;

public class RunHotteUnitaryMILSimulation
{
	public static boolean staticInvariants()
	{
		boolean ret = true;
		ret &= HotteSimulationConfigurationI.staticInvariants();
		return ret;
	}

	public static void main(String[] args)
	{
		staticInvariants();
		Time.setPrintPrecision(4);
		Duration.setPrintPrecision(4);

		try {
			// 1. Les deux modèles atomiques : le modèle de puissance ET le testeur
			Map<String,AbstractAtomicModelDescriptor> atomicModelDescriptors = new HashMap<>();
			atomicModelDescriptors.put(
					HotteElectricityModel.URI,
					AtomicHIOA_Descriptor.create(
							HotteElectricityModel.class,
							HotteElectricityModel.URI,
							HotteSimulationConfigurationI.TIME_UNIT,
							null));
			atomicModelDescriptors.put(
					HotteUnitTesterModel.URI,
					AtomicModelDescriptor.create(
							HotteUnitTesterModel.class,
							HotteUnitTesterModel.URI,
							HotteSimulationConfigurationI.TIME_UNIT,
							null));

			// 2. Ce que contient la boîte : les deux modèles
			Set<String> submodels = new HashSet<String>();
			submodels.add(HotteElectricityModel.URI);
			submodels.add(HotteUnitTesterModel.URI);

			// 3. Les connexions : testeur -> modèle de puissance (tu les avais déjà)
			Map<EventSource,EventSink[]> connections = new HashMap<EventSource,EventSink[]>();
			connections.put(
					new EventSource(HotteUnitTesterModel.URI, SwitchOnHotte.class),
					new EventSink[] { new EventSink(HotteElectricityModel.URI, SwitchOnHotte.class) });
			connections.put(
					new EventSource(HotteUnitTesterModel.URI, SwitchOffHotte.class),
					new EventSink[] { new EventSink(HotteElectricityModel.URI, SwitchOffHotte.class) });
			connections.put(
					new EventSource(HotteUnitTesterModel.URI, SetModeHotte.class),
					new EventSink[] { new EventSink(HotteElectricityModel.URI, SetModeHotte.class) });

			// 4. La boîte (modèle couplé) : on lui donne ses modèles et ses connexions
			//    -> c'est ce bloc qui manquait et qui causait l'erreur
			Map<String,CoupledModelDescriptor> coupledModelDescriptors = new HashMap<>();
			coupledModelDescriptors.put(
					HotteCoupledModel.URI,
					new CoupledModelDescriptor(
							HotteCoupledModel.class,
							HotteCoupledModel.URI,
							submodels,
							null,
							null,
							connections,
							null));

			// 5. L'architecture (la boîte est la racine), puis le simulateur
			ArchitectureI architecture =
					new Architecture(
							HotteCoupledModel.URI,
							atomicModelDescriptors,
							coupledModelDescriptors,
							HotteSimulationConfigurationI.TIME_UNIT);
			SimulatorI se = architecture.constructSimulator();

			HotteElectricityModel.VERBOSE = true;
			HotteElectricityModel.DEBUG = false;
			SimulationEngine.SIMULATION_STEP_SLEEP_TIME = 0L;

			// 6. On donne le scénario au testeur, puis on lance de 0 h à 6 h
			SimulationScenario classical = classical();
			Map<String, Object> classicalRunParameters = new HashMap<String, Object>();
			classical.addToRunParameters(classicalRunParameters);
			se.setSimulationRunParameters(classicalRunParameters);

			Time startTime = classical.getStartTime();
			Duration d = classical.getEndTime().subtract(startTime);
			System.out.println(classical.beginMessage());
			se.doStandAloneSimulation(startTime.getSimulatedTime(), d.getSimulatedDuration());
			SimulationReportI sr = se.getSimulatedModel().getFinalReport();
			System.out.println(sr);
			System.out.println(classical.endMessage());
			System.exit(0);
		} catch (Throwable e) {
			throw new RuntimeException(e);
		}
	}

	// ---------------------------------------------------------------------
	// Le scénario du test
	// ---------------------------------------------------------------------

	protected static Time START_TIME = new Time(0.0, HotteSimulationConfigurationI.TIME_UNIT);
	protected static Time END_TIME   = new Time(6.0, HotteSimulationConfigurationI.TIME_UNIT);

	protected static SimulationScenario classical() throws NeoSim4JavaException
	{
		// les heures des 4 événements : 1 h, 2 h, 3 h, 4 h
		Time switchOnTime  = START_TIME.add(new Duration(1.0, TimeUnit.HOURS));
		Time vitesse3Time  = switchOnTime.add(new Duration(1.0, TimeUnit.HOURS));
		Time boostTime     = vitesse3Time.add(new Duration(1.0, TimeUnit.HOURS));
		Time switchOffTime = boostTime.add(new Duration(1.0, TimeUnit.HOURS));

		return new SimulationScenario(
			// message de début : le Gherkin
			"-----------------------------------------------------\n" +
			"Classical\n\n" +
			"  Gherkin specification\n\n" +
			"    Feature: hotte operation\n\n" +
			"      Scenario: hotte switched on\n" +
			"        Given a hotte that is off\n" +
			"        When it is switched on\n" +
			"        Then it is on in VITESSE1\n" +
			"      Scenario: hotte set to VITESSE3\n" +
			"        Given a hotte that is on\n" +
			"        When it is set to VITESSE3\n" +
			"        Then it is on in VITESSE3\n" +
			"      Scenario: hotte set to BOOST\n" +
			"        Given a hotte that is on\n" +
			"        When it is set to BOOST\n" +
			"        Then it is on in BOOST\n" +
			"      Scenario: hotte switched off\n" +
			"        Given a hotte that is on\n" +
			"        When it is switched off\n" +
			"        Then it is off\n\n" +
			"  Expected: 0.06 + 0.20 + 0.30 = 0.56 kWh\n" +
			"-----------------------------------------------------\n",
			// message de fin
			"\n-----------------------------------------------------\n" +
			"End Classical\n" +
			"-----------------------------------------------------",
			START_TIME,
			END_TIME,
			// donne le scénario au testeur (paramètre SIMULATION_SCENARIO)
			(ts, simParams) -> {
				simParams.put(
					ModelI.createRunParameterName(
						HotteUnitTesterModel.URI,
						HotteUnitTesterModel.SIMULATION_SCENARIO_RP_NAME),
					ts);
			},
			// les étapes : à quelle heure, quel événement le testeur envoie
			new SimulationStep[]{
				new SimulationStep(HotteUnitTesterModel.URI, switchOnTime,
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new SwitchOnHotte(t));
						return ret;
					},
					(m, t) -> {}),
				new SimulationStep(HotteUnitTesterModel.URI, vitesse3Time,
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new SetModeHotte(t, new SetModeHotte.ModeValue(HotteMode.VITESSE3)));
						return ret;
					},
					(m, t) -> {}),
				new SimulationStep(HotteUnitTesterModel.URI, boostTime,
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new SetModeHotte(t, new SetModeHotte.ModeValue(HotteMode.BOOST)));
						return ret;
					},
					(m, t) -> {}),
				new SimulationStep(HotteUnitTesterModel.URI, switchOffTime,
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new SwitchOffHotte(t));
						return ret;
					},
					(m, t) -> {})
			});
	}
}