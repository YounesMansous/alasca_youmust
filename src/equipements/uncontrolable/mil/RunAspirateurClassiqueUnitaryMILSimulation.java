package equipements.uncontrolable.mil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import equipements.uncontrolable.mil.AspirateurClassiqueElectricityModel.AspirateurClassiqueElectricityReport;
import equipements.uncontrolable.mil.AspirateurClassiqueWaterTankModel.AspirateurClassiqueWaterTankReport;
import equipements.uncontrolable.mil.events.ActivateMopAspirateurClassique;
import equipements.uncontrolable.mil.events.DeactivateMopAspirateurClassique;
import equipements.uncontrolable.mil.events.RefillWaterAspirateurClassique;
import equipements.uncontrolable.mil.events.SetHighAspirateurClassique;
import equipements.uncontrolable.mil.events.SetLowAspirateurClassique;
import equipements.uncontrolable.mil.events.SwitchOffAspirateurClassique;
import equipements.uncontrolable.mil.events.SwitchOnAspirateurClassique;
import equipements.uncontrolable.mil.events.WaterTankEmptyAspirateurClassique;
import fr.sorbonne_u.devs_simulation.architectures.Architecture;
import fr.sorbonne_u.devs_simulation.architectures.ArchitectureI;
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
import fr.sorbonne_u.devs_simulation.simulators.interfaces.SimulatorI;
import fr.sorbonne_u.devs_simulation.utils.StandardCoupledModelReport;

public class RunAspirateurClassiqueUnitaryMILSimulation {
	protected static final TimeUnit TU = AspirateurClassiqueSimulationConfigurationI.TIME_UNIT;
	/** tolérance pour comparer les résultats aux valeurs attendues. */
	protected static final double TOLERANCE = 1e-6;

	public static void main(String[] args) {
		assert AspirateurClassiqueSimulationConfigurationI.staticInvariants();
		Time.setPrintPrecision(4);
		Duration.setPrintPrecision(4);

		try {
			SimulatorI se = buildArchitecture().constructSimulator();

			AspirateurClassiqueElectricityModel.VERBOSE = true;
			AspirateurClassiqueWaterTankModel.VERBOSE = true;
			SimulationEngine.SIMULATION_STEP_SLEEP_TIME = 0L;

			// chaque scénario : {scénario, énergie attendue (kWh), eau consommée attendue
			// (L)}
			Object[][] tests = { { classical(), 2.2, 0.0 }, { mopping(), 2.23, 1.2 }, { tankRunsDry(), 1.565, 2.6 },
					{ wrongMoments(), 0.5, 0.0 }, };

			int passed = 0;
			for (Object[] test : tests) {
				SimulationScenario sc = (SimulationScenario) test[0];
				if (run(se, sc, (double) test[1], (double) test[2])) {
					passed++;
				}
			}
			System.out.println("\n=====================================================");
			System.out.println("Scénarios réussis : " + passed + " / " + tests.length);
			System.out.println("=====================================================");
			System.exit(passed == tests.length ? 0 : 1);
		} catch (Throwable e) {
			throw new RuntimeException(e);
		}
	}

	protected static boolean run(SimulatorI se, SimulationScenario sc, double expectedKWh, double expectedWater)
			throws Exception {
		Map<String, Object> params = new HashMap<String, Object>();
		sc.addToRunParameters(params);
		se.setSimulationRunParameters(params);

		System.out.println(sc.beginMessage());
		Time start = sc.getStartTime();
		se.doStandAloneSimulation(start.getSimulatedTime(), sc.getEndTime().subtract(start).getSimulatedDuration());

		StandardCoupledModelReport report = (StandardCoupledModelReport) se.getSimulatedModel().getFinalReport();
		System.out.println(report);
		double kWh = ((AspirateurClassiqueElectricityReport) report.getReport(AspirateurClassiqueElectricityModel.URI))
				.getTotalConsumption();
		double water = ((AspirateurClassiqueWaterTankReport) report.getReport(AspirateurClassiqueWaterTankModel.URI))
				.getTotalWaterUsed();

		boolean ok = Math.abs(kWh - expectedKWh) < TOLERANCE && Math.abs(water - expectedWater) < TOLERANCE;
		System.out.println((ok ? "RÉUSSI" : "ÉCHOUÉ") + " : énergie " + kWh + " kWh (attendu " + expectedKWh + "), eau "
				+ water + " L (attendu " + expectedWater + ")");
		System.out.println(sc.endMessage());
		return ok;
	}

	// -------------------------------------------------------------------------
	// Architecture de simulation
	// -------------------------------------------------------------------------

	/**
	 * décrit l'architecture : les fiches des trois modèles atomiques, celle du
	 * modèle couplé et ses câbles.
	 *
	 * @return l'architecture, prête à être construite.
	 */
	protected static ArchitectureI buildArchitecture() throws Exception {
		Map<String, AbstractAtomicModelDescriptor> atomicModelDescriptors = new HashMap<>();
		// le modèle électrique publie une variable : AtomicHIOA_Descriptor
		atomicModelDescriptors.put(AspirateurClassiqueElectricityModel.URI, AtomicHIOA_Descriptor
				.create(AspirateurClassiqueElectricityModel.class, AspirateurClassiqueElectricityModel.URI, TU, null));
		// les deux autres n'échangent que des événements : AtomicModelDescriptor
		atomicModelDescriptors.put(AspirateurClassiqueWaterTankModel.URI, AtomicModelDescriptor
				.create(AspirateurClassiqueWaterTankModel.class, AspirateurClassiqueWaterTankModel.URI, TU, null));
		atomicModelDescriptors.put(AspirateurClassiqueUnitTesterModel.URI, AtomicModelDescriptor
				.create(AspirateurClassiqueUnitTesterModel.class, AspirateurClassiqueUnitTesterModel.URI, TU, null));

		Set<String> submodels = new HashSet<String>();
		submodels.add(AspirateurClassiqueElectricityModel.URI);
		submodels.add(AspirateurClassiqueWaterTankModel.URI);
		submodels.add(AspirateurClassiqueUnitTesterModel.URI);

		Map<EventSource, EventSink[]> connections = new HashMap<EventSource, EventSink[]>();
		String tester = AspirateurClassiqueUnitTesterModel.URI;
		String elec = AspirateurClassiqueElectricityModel.URI;
		String tank = AspirateurClassiqueWaterTankModel.URI;
		// les événements qui vont aux deux modèles
		connect(connections, tester, SwitchOnAspirateurClassique.class, elec, tank);
		connect(connections, tester, SwitchOffAspirateurClassique.class, elec, tank);
		connect(connections, tester, ActivateMopAspirateurClassique.class, elec, tank);
		connect(connections, tester, DeactivateMopAspirateurClassique.class, elec, tank);
		// les événements qui ne concernent que l'électricité
		connect(connections, tester, SetHighAspirateurClassique.class, elec);
		connect(connections, tester, SetLowAspirateurClassique.class, elec);
		// l'événement qui ne concerne que le réservoir
		connect(connections, tester, RefillWaterAspirateurClassique.class, tank);
		// le réservoir prévient le modèle électrique
		connect(connections, tank, WaterTankEmptyAspirateurClassique.class, elec);

		Map<String, CoupledModelDescriptor> coupledModelDescriptors = new HashMap<>();
		coupledModelDescriptors.put(AspirateurClassiqueCoupledModel.URI,
				new CoupledModelDescriptor(AspirateurClassiqueCoupledModel.class, AspirateurClassiqueCoupledModel.URI,
						submodels, null, null, connections, null));

		return new Architecture(AspirateurClassiqueCoupledModel.URI, atomicModelDescriptors, coupledModelDescriptors,
				TU);
	}

	protected static void connect(Map<EventSource, EventSink[]> connections, String source,
			Class<? extends EventI> type, String... sinks) {
		EventSink[] es = new EventSink[sinks.length];
		for (int i = 0; i < sinks.length; i++) {
			es[i] = new EventSink(sinks[i], type);
		}
		connections.put(new EventSource(source, type), es);
	}

	// -------------------------------------------------------------------------
	// Scénarios
	// -------------------------------------------------------------------------

	protected static final Time START_TIME = new Time(0.0, TU);
	protected static final Time END_TIME = new Time(6.0, TU);

	protected static Time at(double hours) {
		return START_TIME.add(new Duration(hours, TU));
	}

	protected static SimulationStep step(Time t, Function<Time, EventI> e) {
		return new SimulationStep(AspirateurClassiqueUnitTesterModel.URI, t, (m, time) -> {
			ArrayList<EventI> ret = new ArrayList<>();
			ret.add(e.apply(time));
			return ret;
		}, (m, time) -> {
		});
	}

	/** crée un scénario de 0 h à 6 h joué par le testeur. */
	protected static SimulationScenario scenario(String gherkin, SimulationStep... steps) throws Exception {
		return new SimulationScenario(
				"-----------------------------------------------------\n" + gherkin
						+ "-----------------------------------------------------",
				"-----------------------------------------------------", START_TIME, END_TIME,
				(ts, simParams) -> simParams.put(ModelI.createRunParameterName(AspirateurClassiqueUnitTesterModel.URI,
						AspirateurClassiqueUnitTesterModel.SIMULATION_SCENARIO_RP_NAME), ts),
				steps);
	}

	/**
	 * usage classique, sans serpillière : 500 Wh + 1200 Wh + 500 Wh = 2,2 kWh.
	 */
	protected static SimulationScenario classical() throws Exception {
		return scenario(
				"Classical\n\n" + "  Feature: vacuum cleaner operation\n" + "    Scenario: vacuum cleaner switched on\n"
						+ "      Given a vacuum cleaner that is off\n" + "      When it is switched on at 1:00\n"
						+ "      Then it is on and low (2.27 A)\n" + "    Scenario: vacuum cleaner set high\n"
						+ "      When it is set high at 2:00\n" + "      Then it is on and high (5.45 A)\n"
						+ "    Scenario: vacuum cleaner set low\n" + "      When it is set low at 3:00\n"
						+ "      Then it is on and low (2.27 A)\n" + "    Scenario: vacuum cleaner switched off\n"
						+ "      When it is switched off at 4:00\n" + "      Then it is off (0 A)\n"
						+ "      And it has consumed 2.2 kWh and no water\n",
				step(at(1.0), SwitchOnAspirateurClassique::new), step(at(2.0), SetHighAspirateurClassique::new),
				step(at(3.0), SetLowAspirateurClassique::new), step(at(4.0), SwitchOffAspirateurClassique::new));
	}

	/**
	 * avec la serpillière : la pompe ajoute 30 W tant qu'elle tourne. 250 + 265 +
	 * 615 + 600 + 500 Wh = 2,23 kWh ; 1 h de serpillière à 1,2 L/h = 1,2 L d'eau.
	 */
	protected static SimulationScenario mopping() throws Exception {
		return scenario(
				"Mopping\n\n" + "  Feature: mopping with the vacuum cleaner\n" + "    Scenario: mop activated\n"
						+ "      Given a vacuum cleaner that is on and low since 1:00\n"
						+ "      When the mop is activated at 1:30\n" + "      Then the pump adds 30 W (2.41 A)\n"
						+ "    Scenario: high while mopping\n" + "      When it is set high at 2:00\n"
						+ "      Then it consumes 1230 W (5.59 A)\n" + "    Scenario: mop deactivated\n"
						+ "      When the mop is deactivated at 2:30\n" + "      Then it consumes 1200 W (5.45 A)\n"
						+ "    Scenario: back to low, then off\n"
						+ "      When it is set low at 3:00 and switched off at 4:00\n"
						+ "      Then it has consumed 2.23 kWh and 1.2 L of water\n",
				step(at(1.0), SwitchOnAspirateurClassique::new), step(at(1.5), ActivateMopAspirateurClassique::new),
				step(at(2.0), SetHighAspirateurClassique::new), step(at(2.5), DeactivateMopAspirateurClassique::new),
				step(at(3.0), SetLowAspirateurClassique::new), step(at(4.0), SwitchOffAspirateurClassique::new));
	}

	/**
	 * le réservoir se vide tout seul : 2 L à 1,2 L/h durent 1 h 40, donc la pompe
	 * s'arrête à 2:55 sans action de l'utilisateur. 125 + 883,33 + 291,67 + 265 Wh
	 * = 1,565 kWh ; 2 L + 0,6 L = 2,6 L.
	 */
	protected static SimulationScenario tankRunsDry() throws Exception {
		return scenario(
				"Tank runs dry\n\n" + "  Feature: the water tank of the mop\n"
						+ "    Scenario: the tank runs dry while mopping\n"
						+ "      Given a vacuum cleaner that is on since 1:00 with a full tank (2 L)\n"
						+ "      When the mop is activated at 1:15\n"
						+ "      Then at 2:55 the tank is empty and the pump stops by itself\n"
						+ "    Scenario: refilling the tank and mopping again\n"
						+ "      When the tank is refilled at 3:00 and the mop activated at 3:30\n"
						+ "      Then the pump runs again until the switch off at 4:00\n"
						+ "      And it has consumed 1.565 kWh and 2.6 L of water\n",
				step(at(1.0), SwitchOnAspirateurClassique::new), step(at(1.25), ActivateMopAspirateurClassique::new),
				step(at(3.0), RefillWaterAspirateurClassique::new), step(at(3.5), ActivateMopAspirateurClassique::new),
				step(at(4.0), SwitchOffAspirateurClassique::new));
	}

	protected static SimulationScenario wrongMoments() throws Exception {
		return scenario(
				"Wrong moments\n\n" + "  Feature: impossible actions are ignored\n"
						+ "    Scenario: actions on a vacuum cleaner that is off\n"
						+ "      Given a vacuum cleaner that is off\n"
						+ "      When it is set high at 0:30 and the mop activated at 0:45\n"
						+ "      Then nothing happens (0 A, no water)\n"
						+ "    Scenario: deactivating a mop that is not active\n"
						+ "      Given a vacuum cleaner switched on at 1:00\n"
						+ "      When the mop is deactivated at 1:30\n" + "      Then nothing changes\n"
						+ "      And after the switch off at 2:00 it has consumed 0.5 kWh and no water\n",
				step(at(0.5), SetHighAspirateurClassique::new), step(at(0.75), ActivateMopAspirateurClassique::new),
				step(at(1.0), SwitchOnAspirateurClassique::new), step(at(1.5), DeactivateMopAspirateurClassique::new),
				step(at(2.0), SwitchOffAspirateurClassique::new));
	}
}
// -----------------------------------------------------------------------------
