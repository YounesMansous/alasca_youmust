package equipements.variable.refrigerateur.mil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import equipements.variable.RefrigerateurMode;
import equipements.variable.refrigerateur.mil.events.Cool;
import equipements.variable.refrigerateur.mil.events.DoNotCool;
import equipements.variable.refrigerateur.mil.events.SetModeRefrigerateur;
import equipements.variable.refrigerateur.mil.events.SwitchOffRefrigerateur;
import equipements.variable.refrigerateur.mil.events.SwitchOnRefrigerateur;
import equipements.variable.refrigerateur.mil.events.SuspendRefrigerateur;
import equipements.variable.refrigerateur.mil.events.ResumeRefrigerateur;
import fr.sorbonne_u.devs_simulation.architectures.Architecture;
import fr.sorbonne_u.devs_simulation.architectures.ArchitectureI;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.hioa.architectures.AtomicHIOA_Descriptor;
import fr.sorbonne_u.devs_simulation.hioa.architectures.CoupledHIOA_Descriptor;
import fr.sorbonne_u.devs_simulation.hioa.models.vars.VariableSink;
import fr.sorbonne_u.devs_simulation.hioa.models.vars.VariableSource;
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

public class RunRefrigerateurUnitaryMILSimulation
{
	public static boolean staticInvariants()
	{
		boolean ret = true;
		ret &= RefrigerateurSimulationConfigurationI.staticInvariants();
		return ret;
	}

	public static void main(String[] args)
	{
		staticInvariants();
		Time.setPrintPrecision(4);
		Duration.setPrintPrecision(4);

		try {
			// 1. Les quatre modèles atomiques : électricité, température,
			//    température extérieure (avec variables -> AtomicHIOA_Descriptor)
			//    et le testeur (sans variables -> AtomicModelDescriptor)
			Map<String,AbstractAtomicModelDescriptor> atomicModelDescriptors = new HashMap<>();
			atomicModelDescriptors.put(
					RefrigerateurElectricityModel.URI,
					AtomicHIOA_Descriptor.create(
							RefrigerateurElectricityModel.class,
							RefrigerateurElectricityModel.URI,
							RefrigerateurSimulationConfigurationI.TIME_UNIT,
							null));
			atomicModelDescriptors.put(
					RefrigerateurInternalTemperatureModel.URI,
					AtomicHIOA_Descriptor.create(
							RefrigerateurInternalTemperatureModel.class,
							RefrigerateurInternalTemperatureModel.URI,
							RefrigerateurSimulationConfigurationI.TIME_UNIT,
							null));
			atomicModelDescriptors.put(
					UnitTestExternalTemperatureModel.URI,
					AtomicHIOA_Descriptor.create(
							UnitTestExternalTemperatureModel.class,
							UnitTestExternalTemperatureModel.URI,
							RefrigerateurSimulationConfigurationI.TIME_UNIT,
							null));
			atomicModelDescriptors.put(
					RefrigerateurUnitTesterModel.URI,
					AtomicModelDescriptor.create(
							RefrigerateurUnitTesterModel.class,
							RefrigerateurUnitTesterModel.URI,
							RefrigerateurSimulationConfigurationI.TIME_UNIT,
							null));

			// 2. Ce que contient la boîte : les quatre modèles
			Set<String> submodels = new HashSet<String>();
			submodels.add(RefrigerateurElectricityModel.URI);
			submodels.add(RefrigerateurInternalTemperatureModel.URI);
			submodels.add(UnitTestExternalTemperatureModel.URI);
			submodels.add(RefrigerateurUnitTesterModel.URI);

			// 3. Les connexions d'événements.
			//    SwitchOn, SwitchOff, Cool, DoNotCool -> les DEUX modèles (électricité
			//    et température), car les deux doivent connaître l'état.
			//    SetMode -> seulement l'électricité ; la température apprend le mode
			//    par la variable currentCoolingPower.
			Map<EventSource,EventSink[]> connections = new HashMap<EventSource,EventSink[]>();
			connections.put(
					new EventSource(RefrigerateurUnitTesterModel.URI, SwitchOnRefrigerateur.class),
					new EventSink[] {
							new EventSink(RefrigerateurElectricityModel.URI, SwitchOnRefrigerateur.class),
							new EventSink(RefrigerateurInternalTemperatureModel.URI, SwitchOnRefrigerateur.class) });
			connections.put(
					new EventSource(RefrigerateurUnitTesterModel.URI, SwitchOffRefrigerateur.class),
					new EventSink[] {
							new EventSink(RefrigerateurElectricityModel.URI, SwitchOffRefrigerateur.class),
							new EventSink(RefrigerateurInternalTemperatureModel.URI, SwitchOffRefrigerateur.class) });
			connections.put(
					new EventSource(RefrigerateurUnitTesterModel.URI, Cool.class),
					new EventSink[] {
							new EventSink(RefrigerateurElectricityModel.URI, Cool.class),
							new EventSink(RefrigerateurInternalTemperatureModel.URI, Cool.class) });
			connections.put(
					new EventSource(RefrigerateurUnitTesterModel.URI, DoNotCool.class),
					new EventSink[] {
							new EventSink(RefrigerateurElectricityModel.URI, DoNotCool.class),
							new EventSink(RefrigerateurInternalTemperatureModel.URI, DoNotCool.class) });
			connections.put(
					new EventSource(RefrigerateurUnitTesterModel.URI, SetModeRefrigerateur.class),
					new EventSink[] {
							new EventSink(RefrigerateurElectricityModel.URI, SetModeRefrigerateur.class) });
			// Suspend et Resume -> les deux modèles (l'état change pour les deux)
			connections.put(
					new EventSource(RefrigerateurUnitTesterModel.URI, SuspendRefrigerateur.class),
					new EventSink[] {
							new EventSink(RefrigerateurElectricityModel.URI, SuspendRefrigerateur.class),
							new EventSink(RefrigerateurInternalTemperatureModel.URI, SuspendRefrigerateur.class) });
			connections.put(
					new EventSource(RefrigerateurUnitTesterModel.URI, ResumeRefrigerateur.class),
					new EventSink[] {
							new EventSink(RefrigerateurElectricityModel.URI, ResumeRefrigerateur.class),
							new EventSink(RefrigerateurInternalTemperatureModel.URI, ResumeRefrigerateur.class) });

			// 4. Nouveau par rapport à la hotte : les variables partagées.
			//    variable exportée (source) -> variable importée (sink)
			Map<VariableSource,VariableSink[]> bindings = new HashMap<VariableSource,VariableSink[]>();
			bindings.put(
					new VariableSource("externalTemperature", Double.class,
									   UnitTestExternalTemperatureModel.URI),
					new VariableSink[] {
							new VariableSink("externalTemperature", Double.class,
											 RefrigerateurInternalTemperatureModel.URI) });
			bindings.put(
					new VariableSource("currentCoolingPower", Double.class,
									   RefrigerateurElectricityModel.URI),
					new VariableSink[] {
							new VariableSink("currentCoolingPower", Double.class,
											 RefrigerateurInternalTemperatureModel.URI) });

			// 5. La boîte (modèle couplé) : CoupledHIOA_Descriptor (et non
			//    CoupledModelDescriptor) car elle relie aussi des variables
			Map<String,CoupledModelDescriptor> coupledModelDescriptors = new HashMap<>();
			coupledModelDescriptors.put(
					RefrigerateurCoupledModel.URI,
					new CoupledHIOA_Descriptor(
							RefrigerateurCoupledModel.class,
							RefrigerateurCoupledModel.URI,
							submodels,
							null,
							null,
							connections,
							null,
							null,
							null,
							bindings));

			// 6. L'architecture (la boîte est la racine), puis le simulateur
			ArchitectureI architecture =
					new Architecture(
							RefrigerateurCoupledModel.URI,
							atomicModelDescriptors,
							coupledModelDescriptors,
							RefrigerateurSimulationConfigurationI.TIME_UNIT);
			SimulatorI se = architecture.constructSimulator();

			RefrigerateurElectricityModel.VERBOSE = true;
			RefrigerateurElectricityModel.DEBUG = false;
			RefrigerateurInternalTemperatureModel.VERBOSE = false;
			RefrigerateurInternalTemperatureModel.DEBUG = false;
			SimulationEngine.SIMULATION_STEP_SLEEP_TIME = 0L;

			// 7. On donne le scénario au testeur, puis on lance de 0 h à 6 h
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

	protected static Time START_TIME = new Time(0.0, RefrigerateurSimulationConfigurationI.TIME_UNIT);
	protected static Time END_TIME   = new Time(6.0, RefrigerateurSimulationConfigurationI.TIME_UNIT);

	protected static SimulationScenario classical() throws NeoSim4JavaException
	{
		// les heures des 8 événements : 1 h, 2 h, 3 h, 3 h 30, 4 h, 4 h 30, 5 h, 5 h 30
		Time switchOnTime    = START_TIME.add(new Duration(1.0, TimeUnit.HOURS));
		Time coolTime        = switchOnTime.add(new Duration(1.0, TimeUnit.HOURS));
		Time rapideTime      = coolTime.add(new Duration(1.0, TimeUnit.HOURS));
		Time suspendTime     = rapideTime.add(new Duration(0.5, TimeUnit.HOURS));
		Time resumeTime      = suspendTime.add(new Duration(0.5, TimeUnit.HOURS));
		Time secondCoolTime  = resumeTime.add(new Duration(0.5, TimeUnit.HOURS));
		Time doNotCoolTime   = secondCoolTime.add(new Duration(0.5, TimeUnit.HOURS));
		Time switchOffTime   = doNotCoolTime.add(new Duration(0.5, TimeUnit.HOURS));

		return new SimulationScenario(
			// message de début : le Gherkin
			"-----------------------------------------------------\n" +
			"Classical\n\n" +
			"  Gherkin specification\n\n" +
			"    Feature: refrigerateur operation\n\n" +
			"      Scenario: refrigerateur switched on\n" +
			"        Given a refrigerateur that is off\n" +
			"        When it is switched on\n" +
			"        Then it is on, not cooling, in NORMAL mode (5 W)\n" +
			"      Scenario: refrigerateur cools\n" +
			"        Given a refrigerateur that is on and not cooling\n" +
			"        When it is asked to cool\n" +
			"        Then it cools at the NORMAL power (100 W)\n" +
			"      Scenario: refrigerateur set to RAPIDE\n" +
			"        Given a refrigerateur that is cooling\n" +
			"        When it is set to RAPIDE\n" +
			"        Then it cools at the RAPIDE power (150 W)\n" +
			"      Scenario: refrigerateur suspended\n" +
			"        Given a refrigerateur that is cooling\n" +
			"        When it is suspended\n" +
			"        Then it stops cooling (5 W) and cannot cool\n" +
			"      Scenario: refrigerateur resumed\n" +
			"        Given a refrigerateur that is suspended\n" +
			"        When it is resumed\n" +
			"        Then it is on, not cooling, and can cool again\n" +
			"      Scenario: refrigerateur cools again\n" +
			"        Given a refrigerateur that is on and not suspended\n" +
			"        When it is asked to cool\n" +
			"        Then it cools at the RAPIDE power (150 W)\n" +
			"      Scenario: refrigerateur stops cooling\n" +
			"        Given a refrigerateur that is cooling\n" +
			"        When it is asked not to cool\n" +
			"        Then it is on but not cooling (5 W)\n" +
			"      Scenario: refrigerateur switched off\n" +
			"        Given a refrigerateur that is on\n" +
			"        When it is switched off\n" +
			"        Then it is off\n\n" +
			"  Expected: 0.005 + 0.100 + 0.075 + 0.005 + 0.075 + 0.0025 = 0.2625 kWh\n" +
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
						RefrigerateurUnitTesterModel.URI,
						RefrigerateurUnitTesterModel.SIMULATION_SCENARIO_RP_NAME),
					ts);
			},
			// les étapes : à quelle heure, quel événement le testeur envoie
			new SimulationStep[]{
				new SimulationStep(RefrigerateurUnitTesterModel.URI, switchOnTime,
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new SwitchOnRefrigerateur(t));
						return ret;
					},
					(m, t) -> {}),
				new SimulationStep(RefrigerateurUnitTesterModel.URI, coolTime,
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new Cool(t));
						return ret;
					},
					(m, t) -> {}),
				new SimulationStep(RefrigerateurUnitTesterModel.URI, rapideTime,
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new SetModeRefrigerateur(t,
								new SetModeRefrigerateur.ModeValue(RefrigerateurMode.RAPIDE)));
						return ret;
					},
					(m, t) -> {}),
				new SimulationStep(RefrigerateurUnitTesterModel.URI, suspendTime,
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new SuspendRefrigerateur(t));
						return ret;
					},
					(m, t) -> {}),
				new SimulationStep(RefrigerateurUnitTesterModel.URI, resumeTime,
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new ResumeRefrigerateur(t));
						return ret;
					},
					(m, t) -> {}),
				new SimulationStep(RefrigerateurUnitTesterModel.URI, secondCoolTime,
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new Cool(t));
						return ret;
					},
					(m, t) -> {}),
				new SimulationStep(RefrigerateurUnitTesterModel.URI, doNotCoolTime,
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new DoNotCool(t));
						return ret;
					},
					(m, t) -> {}),
				new SimulationStep(RefrigerateurUnitTesterModel.URI, switchOffTime,
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new SwitchOffRefrigerateur(t));
						return ret;
					},
					(m, t) -> {})
			});
	}
}
