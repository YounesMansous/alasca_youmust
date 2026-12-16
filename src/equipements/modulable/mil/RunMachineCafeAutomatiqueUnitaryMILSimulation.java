package equipements.modulable.mil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import equipements.modulable.MachineCafeAutomatiqueDrink;
import equipements.modulable.mil.MachineCafeAutomatiqueElectricityModel.MachineCafeAutomatiqueElectricityReport;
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

public class RunMachineCafeAutomatiqueUnitaryMILSimulation {
	protected static final TimeUnit TU = MachineCafeAutomatiqueSimulationConfigurationI.TIME_UNIT;
	protected static final double TOLERANCE = 1e-6;

	@SuppressWarnings("unchecked")
	protected static final Class<? extends EventI>[] EVENTS = new Class[] { PressStartMachineCafeAutomatique.class,
			SwitchOffMachineCafeAutomatique.class, StartRinsingMachineCafeAutomatique.class,
			StartGrindingMachineCafeAutomatique.class, StartInfusingMachineCafeAutomatique.class,
			StartBrewingMachineCafeAutomatique.class, StartSteamingMachineCafeAutomatique.class,
			StartReadyMachineCafeAutomatique.class, StartEcoStandByMachineCafeAutomatique.class,
			StartHeatingMachineCafeAutomatique.class, EndHeatingMachineCafeAutomatique.class,
			SetPowerLevelMachineCafeAutomatique.class };

	public static void main(String[] args) {
		assert MachineCafeAutomatiqueSimulationConfigurationI.staticInvariants();
		Time.setPrintPrecision(4);
		Duration.setPrintPrecision(4);

		try {
			SimulatorI se = buildArchitecture().constructSimulator();
			MachineCafeAutomatiqueElectricityModel.VERBOSE = true;
			SimulationEngine.SIMULATION_STEP_SLEEP_TIME = 0L;

			Object[][] tests = {
					{ coldEspresso(), (250 + 100.0 / 3 + 2.5 + 5.0 / 6 + 65.0 / 3 + 0.5 + 125 + 5.0 / 6 + 2) / 1000.0 },
					{ cappuccino(), (250 + 100.0 / 3 + 2.5 + 5.0 / 6 + 65.0 / 3 + 50 + 43.0 / 30) / 1000.0 },
					{ hemModulation(), (125 + 125.0 / 3 + 125 + 100.0 / 3 + 2.5 + 5.0 / 6 + 65.0 / 3 + 1) / 1000.0 },
					{ hotStart(),
							(250 + 100.0 / 3 + 2.5 + 5.0 / 6 + 65.0 / 3 + 0.5 + 2.5 + 5.0 / 6 + 65.0 / 3 + 0.9)
									/ 1000.0 },
					{ wrongMoments(), (250 + 100.0 / 3 + 2.5 + 5.0 / 6 + 130.0 / 3 + 50 + 1.4) / 1000.0 }, };

			int passed = 0;
			for (Object[] test : tests) {
				if (run(se, (SimulationScenario) test[0], (double) test[1])) {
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

	protected static boolean run(SimulatorI se, SimulationScenario sc, double expectedKWh) throws Exception {
		Map<String, Object> params = new HashMap<String, Object>();
		sc.addToRunParameters(params);
		se.setSimulationRunParameters(params);

		System.out.println(sc.beginMessage());
		Time start = sc.getStartTime();
		se.doStandAloneSimulation(start.getSimulatedTime(), sc.getEndTime().subtract(start).getSimulatedDuration());

		StandardCoupledModelReport report = (StandardCoupledModelReport) se.getSimulatedModel().getFinalReport();
		System.out.println(report);
		double kWh = ((MachineCafeAutomatiqueElectricityReport) report
				.getReport(MachineCafeAutomatiqueElectricityModel.URI)).getTotalConsumption();

		boolean ok = Math.abs(kWh - expectedKWh) < TOLERANCE;
		System.out.println((ok ? "RÉUSSI" : "ÉCHOUÉ") + " : énergie " + kWh + " kWh (attendu " + expectedKWh + ")");
		System.out.println(sc.endMessage());
		return ok;
	}

	protected static ArchitectureI buildArchitecture() throws Exception {
		Map<String, AbstractAtomicModelDescriptor> atomicModelDescriptors = new HashMap<>();
		atomicModelDescriptors.put(MachineCafeAutomatiqueElectricityModel.URI, AtomicHIOA_Descriptor.create(
				MachineCafeAutomatiqueElectricityModel.class, MachineCafeAutomatiqueElectricityModel.URI, TU, null));
		atomicModelDescriptors.put(MachineCafeAutomatiqueUnitTesterModel.URI, AtomicModelDescriptor.create(
				MachineCafeAutomatiqueUnitTesterModel.class, MachineCafeAutomatiqueUnitTesterModel.URI, TU, null));

		Set<String> submodels = new HashSet<String>();
		submodels.add(MachineCafeAutomatiqueElectricityModel.URI);
		submodels.add(MachineCafeAutomatiqueUnitTesterModel.URI);

		Map<EventSource, EventSink[]> connections = new HashMap<EventSource, EventSink[]>();
		for (Class<? extends EventI> type : EVENTS) {
			connections.put(new EventSource(MachineCafeAutomatiqueUnitTesterModel.URI, type),
					new EventSink[] { new EventSink(MachineCafeAutomatiqueElectricityModel.URI, type) });
		}

		Map<String, CoupledModelDescriptor> coupledModelDescriptors = new HashMap<>();
		coupledModelDescriptors.put(MachineCafeAutomatiqueCoupledModel.URI,
				new CoupledModelDescriptor(MachineCafeAutomatiqueCoupledModel.class,
						MachineCafeAutomatiqueCoupledModel.URI, submodels, null, null, connections, null));

		return new Architecture(MachineCafeAutomatiqueCoupledModel.URI, atomicModelDescriptors, coupledModelDescriptors,
				TU);
	}

	protected static final Time START_TIME = new Time(0.0, TU);
	protected static final Time END_TIME = new Time(4.0, TU);

	protected static Time at(int hours, int minutes) {
		return START_TIME.add(new Duration(hours + minutes / 60.0, TU));
	}

	protected static SimulationStep step(Time t, Function<Time, EventI> e) {
		return new SimulationStep(MachineCafeAutomatiqueUnitTesterModel.URI, t, (m, time) -> {
			ArrayList<EventI> ret = new ArrayList<>();
			ret.add(e.apply(time));
			return ret;
		}, (m, time) -> {
		});
	}

	protected static SimulationStep start(Time t, MachineCafeAutomatiqueDrink d) {
		return step(t, time -> new PressStartMachineCafeAutomatique(time, d));
	}

	protected static SimulationStep power(Time t, double watts) {
		return step(t, time -> new SetPowerLevelMachineCafeAutomatique(time, watts));
	}

	protected static SimulationScenario scenario(String gherkin, SimulationStep... steps) throws Exception {
		return new SimulationScenario(
				"-----------------------------------------------------\n" + gherkin
						+ "-----------------------------------------------------",
				"-----------------------------------------------------", START_TIME, END_TIME,
				(ts, simParams) -> simParams
						.put(ModelI.createRunParameterName(MachineCafeAutomatiqueUnitTesterModel.URI,
								MachineCafeAutomatiqueUnitTesterModel.SIMULATION_SCENARIO_RP_NAME), ts),
				steps);
	}

	protected static SimulationScenario coldEspresso() throws Exception {
		return scenario("Cold espresso\n\n" + "  Feature: making an espresso from a cold machine\n"
				+ "    Scenario: the full cycle\n" + "      Given a coffee machine that is off\n"
				+ "      When Start is pressed at 1:00 for an espresso\n"
				+ "      Then it warms up at 1500 W until 1:10, rinses at 1000 W until 1:12,\n"
				+ "        grinds at 150 W, pre-infuses at 50 W, brews at 1300 W until 1:15\n"
				+ "    Scenario: keeping the water hot\n" + "      When the thermostat heats from 1:30 to 1:35\n"
				+ "      Then it consumes 1500 W, and 2 W the rest of the time\n" + "    Scenario: eco then off\n"
				+ "      When it goes eco at 2:00 and is switched off at 3:00\n"
				+ "      Then it has consumed 0.43667 kWh\n", start(at(1, 0), MachineCafeAutomatiqueDrink.ESPRESSO),
				step(at(1, 10), StartRinsingMachineCafeAutomatique::new),
				step(at(1, 12), StartGrindingMachineCafeAutomatique::new),
				step(at(1, 13), StartInfusingMachineCafeAutomatique::new),
				step(at(1, 14), StartBrewingMachineCafeAutomatique::new),
				step(at(1, 15), StartReadyMachineCafeAutomatique::new),
				step(at(1, 30), StartHeatingMachineCafeAutomatique::new),
				step(at(1, 35), EndHeatingMachineCafeAutomatique::new),
				step(at(2, 0), StartEcoStandByMachineCafeAutomatique::new),
				step(at(3, 0), SwitchOffMachineCafeAutomatique::new));
	}

	protected static SimulationScenario cappuccino() throws Exception {
		return scenario("Cappuccino\n\n" + "  Feature: making a milk drink\n"
				+ "    Scenario: the cycle goes through steaming\n" + "      Given a coffee machine that is off\n"
				+ "      When Start is pressed at 1:00 for a cappuccino\n"
				+ "      Then after brewing it steams the milk at 1500 W from 1:15 to 1:17\n"
				+ "      And after the switch off at 2:00 it has consumed 0.35977 kWh\n",
				start(at(1, 0), MachineCafeAutomatiqueDrink.CAPPUCCINO),
				step(at(1, 10), StartRinsingMachineCafeAutomatique::new),
				step(at(1, 12), StartGrindingMachineCafeAutomatique::new),
				step(at(1, 13), StartInfusingMachineCafeAutomatique::new),
				step(at(1, 14), StartBrewingMachineCafeAutomatique::new),
				step(at(1, 15), StartSteamingMachineCafeAutomatique::new),
				step(at(1, 17), StartReadyMachineCafeAutomatique::new),
				step(at(2, 0), SwitchOffMachineCafeAutomatique::new));
	}

	protected static SimulationScenario hemModulation() throws Exception {
		return scenario("HEM modulation\n\n" + "  Feature: the HEM limits and suspends the boiler\n"
				+ "    Scenario: limiting the warm up\n" + "      Given a coffee machine warming up since 1:00\n"
				+ "      When the HEM sets the power level to 500 W at 1:05\n" + "      Then it warms up at 500 W\n"
				+ "    Scenario: suspending the warm up\n" + "      When the HEM sets the power level to 0 W at 1:10\n"
				+ "      Then it consumes nothing\n" + "      And the end of the warm up at 1:15 is ignored\n"
				+ "    Scenario: resuming\n" + "      When the HEM sets the power level to 1500 W at 1:20\n"
				+ "      Then the warm up ends at 1:25 and the cycle goes on\n"
				+ "      And the machine can be suspended again when ready, at 1:45\n"
				+ "      And after the switch off at 2:00 it has consumed 0.351 kWh\n",
				start(at(1, 0), MachineCafeAutomatiqueDrink.ESPRESSO), power(at(1, 5), 500.0), power(at(1, 10), 0.0),
				step(at(1, 15), StartRinsingMachineCafeAutomatique::new), power(at(1, 20), 1500.0),
				step(at(1, 25), StartRinsingMachineCafeAutomatique::new),
				step(at(1, 27), StartGrindingMachineCafeAutomatique::new),
				step(at(1, 28), StartInfusingMachineCafeAutomatique::new),
				step(at(1, 29), StartBrewingMachineCafeAutomatique::new),
				step(at(1, 30), StartReadyMachineCafeAutomatique::new), power(at(1, 45), 0.0),
				step(at(2, 0), SwitchOffMachineCafeAutomatique::new));
	}

	protected static SimulationScenario hotStart() throws Exception {
		return scenario("Hot start\n\n" + "  Feature: a second drink from a hot machine\n"
				+ "    Scenario: no warm up and no rinsing\n"
				+ "      Given a coffee machine keeping the water hot since 1:15\n"
				+ "      When Start is pressed at 1:30 for a lungo\n" + "      Then it goes directly to grinding\n"
				+ "      And after the switch off at 2:00 it has consumed 0.33473 kWh\n",
				start(at(1, 0), MachineCafeAutomatiqueDrink.ESPRESSO),
				step(at(1, 10), StartRinsingMachineCafeAutomatique::new),
				step(at(1, 12), StartGrindingMachineCafeAutomatique::new),
				step(at(1, 13), StartInfusingMachineCafeAutomatique::new),
				step(at(1, 14), StartBrewingMachineCafeAutomatique::new),
				step(at(1, 15), StartReadyMachineCafeAutomatique::new),
				start(at(1, 30), MachineCafeAutomatiqueDrink.LUNGO),
				step(at(1, 31), StartInfusingMachineCafeAutomatique::new),
				step(at(1, 32), StartBrewingMachineCafeAutomatique::new),
				step(at(1, 33), StartReadyMachineCafeAutomatique::new),
				step(at(2, 0), SwitchOffMachineCafeAutomatique::new));
	}

	protected static SimulationScenario wrongMoments() throws Exception {
		return scenario("Wrong moments\n\n" + "  Feature: impossible actions are ignored\n"
				+ "    Scenario: actions out of the cycle order\n" + "      Given a coffee machine that is off\n"
				+ "      When the end of the warm up arrives at 0:30\n" + "      Then nothing happens\n"
				+ "    Scenario: actions during a cappuccino cycle\n" + "      Given a cappuccino started at 1:00\n"
				+ "      When brewing is asked at 1:05 and the switch off at 1:06\n"
				+ "      And the HEM tries to cut the boiler while rinsing at 1:11\n"
				+ "      And the ready phase is asked before steaming at 1:15\n"
				+ "      Then all of them are ignored\n"
				+ "      And after the switch off at 2:00 it has consumed 0.3814 kWh\n",
				step(at(0, 30), StartRinsingMachineCafeAutomatique::new),
				start(at(1, 0), MachineCafeAutomatiqueDrink.CAPPUCCINO),
				step(at(1, 5), StartBrewingMachineCafeAutomatique::new),
				step(at(1, 6), SwitchOffMachineCafeAutomatique::new),
				step(at(1, 10), StartRinsingMachineCafeAutomatique::new), power(at(1, 11), 0.0),
				step(at(1, 12), StartGrindingMachineCafeAutomatique::new),
				step(at(1, 13), StartInfusingMachineCafeAutomatique::new),
				step(at(1, 14), StartBrewingMachineCafeAutomatique::new),
				step(at(1, 15), StartReadyMachineCafeAutomatique::new),
				step(at(1, 16), StartSteamingMachineCafeAutomatique::new),
				step(at(1, 18), StartReadyMachineCafeAutomatique::new),
				step(at(2, 0), SwitchOffMachineCafeAutomatique::new));
	}
}
