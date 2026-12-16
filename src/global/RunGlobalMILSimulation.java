package global;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import equipements.meter.mil.ElectricMeterElectricityModel;
import equipements.simple.HotteMode;
import equipements.simple.hotte.mil.HotteElectricityModel;
import equipements.simple.hotte.mil.HotteUnitTesterModel;
import equipements.simple.hotte.mil.events.SetModeHotte;
import equipements.simple.hotte.mil.events.SwitchOffHotte;
import equipements.simple.hotte.mil.events.SwitchOnHotte;
import equipements.variable.RefrigerateurMode;
import equipements.variable.refrigerateur.mil.RefrigerateurElectricityModel;
import equipements.variable.refrigerateur.mil.RefrigerateurInternalTemperatureModel;
import equipements.variable.refrigerateur.mil.RefrigerateurUnitTesterModel;
import equipements.variable.refrigerateur.mil.UnitTestExternalTemperatureModel;
import equipements.variable.refrigerateur.mil.events.Cool;
import equipements.variable.refrigerateur.mil.events.DoNotCool;
import equipements.variable.refrigerateur.mil.events.ResumeRefrigerateur;
import equipements.variable.refrigerateur.mil.events.SetModeRefrigerateur;
import equipements.variable.refrigerateur.mil.events.SuspendRefrigerateur;
import equipements.variable.refrigerateur.mil.events.SwitchOffRefrigerateur;
import equipements.variable.refrigerateur.mil.events.SwitchOnRefrigerateur;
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

// Simulation globale : la hotte et le frigo en meme temps, avec le compteur
// qui additionne leurs courants. Le cafe sera ajoute par le binome.
public class RunGlobalMILSimulation
{
	public static boolean staticInvariants()
	{
		boolean ret = true;
		ret &= GlobalSimulationConfigurationI.staticInvariants();
		return ret;
	}

	public static void main(String[] args)
	{
		staticInvariants();
		Time.setPrintPrecision(4);
		Duration.setPrintPrecision(4);

		try {
			// 1. Les modèles atomiques : hotte (2), frigo (4), compteur (1)
			Map<String,AbstractAtomicModelDescriptor> atomicModelDescriptors = new HashMap<>();

			// hotte
			atomicModelDescriptors.put(
					HotteElectricityModel.URI,
					AtomicHIOA_Descriptor.create(
							HotteElectricityModel.class,
							HotteElectricityModel.URI,
							GlobalSimulationConfigurationI.TIME_UNIT,
							null));
			atomicModelDescriptors.put(
					HotteUnitTesterModel.URI,
					AtomicModelDescriptor.create(
							HotteUnitTesterModel.class,
							HotteUnitTesterModel.URI,
							GlobalSimulationConfigurationI.TIME_UNIT,
							null));

			// frigo
			atomicModelDescriptors.put(
					RefrigerateurElectricityModel.URI,
					AtomicHIOA_Descriptor.create(
							RefrigerateurElectricityModel.class,
							RefrigerateurElectricityModel.URI,
							GlobalSimulationConfigurationI.TIME_UNIT,
							null));
			atomicModelDescriptors.put(
					RefrigerateurInternalTemperatureModel.URI,
					AtomicHIOA_Descriptor.create(
							RefrigerateurInternalTemperatureModel.class,
							RefrigerateurInternalTemperatureModel.URI,
							GlobalSimulationConfigurationI.TIME_UNIT,
							null));
			atomicModelDescriptors.put(
					UnitTestExternalTemperatureModel.URI,
					AtomicHIOA_Descriptor.create(
							UnitTestExternalTemperatureModel.class,
							UnitTestExternalTemperatureModel.URI,
							GlobalSimulationConfigurationI.TIME_UNIT,
							null));
			atomicModelDescriptors.put(
					RefrigerateurUnitTesterModel.URI,
					AtomicModelDescriptor.create(
							RefrigerateurUnitTesterModel.class,
							RefrigerateurUnitTesterModel.URI,
							GlobalSimulationConfigurationI.TIME_UNIT,
							null));

			// compteur
			atomicModelDescriptors.put(
					ElectricMeterElectricityModel.URI,
					AtomicHIOA_Descriptor.create(
							ElectricMeterElectricityModel.class,
							ElectricMeterElectricityModel.URI,
							GlobalSimulationConfigurationI.TIME_UNIT,
							null));

			// 2. Ce que contient la maison
			Set<String> submodels = new HashSet<String>();
			submodels.add(HotteElectricityModel.URI);
			submodels.add(HotteUnitTesterModel.URI);
			submodels.add(RefrigerateurElectricityModel.URI);
			submodels.add(RefrigerateurInternalTemperatureModel.URI);
			submodels.add(UnitTestExternalTemperatureModel.URI);
			submodels.add(RefrigerateurUnitTesterModel.URI);
			submodels.add(ElectricMeterElectricityModel.URI);

			// 3. Les connexions d'événements : les mêmes que dans les tests unitaires
			Map<EventSource,EventSink[]> connections = new HashMap<EventSource,EventSink[]>();

			// hotte : testeur -> modèle de puissance
			connections.put(
					new EventSource(HotteUnitTesterModel.URI, SwitchOnHotte.class),
					new EventSink[] { new EventSink(HotteElectricityModel.URI, SwitchOnHotte.class) });
			connections.put(
					new EventSource(HotteUnitTesterModel.URI, SwitchOffHotte.class),
					new EventSink[] { new EventSink(HotteElectricityModel.URI, SwitchOffHotte.class) });
			connections.put(
					new EventSource(HotteUnitTesterModel.URI, SetModeHotte.class),
					new EventSink[] { new EventSink(HotteElectricityModel.URI, SetModeHotte.class) });

			// frigo : testeur -> électricité et température (SetMode : électricité seulement)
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
					new EventSource(RefrigerateurUnitTesterModel.URI, SuspendRefrigerateur.class),
					new EventSink[] {
							new EventSink(RefrigerateurElectricityModel.URI, SuspendRefrigerateur.class),
							new EventSink(RefrigerateurInternalTemperatureModel.URI, SuspendRefrigerateur.class) });
			connections.put(
					new EventSource(RefrigerateurUnitTesterModel.URI, ResumeRefrigerateur.class),
					new EventSink[] {
							new EventSink(RefrigerateurElectricityModel.URI, ResumeRefrigerateur.class),
							new EventSink(RefrigerateurInternalTemperatureModel.URI, ResumeRefrigerateur.class) });
			connections.put(
					new EventSource(RefrigerateurUnitTesterModel.URI, SetModeRefrigerateur.class),
					new EventSink[] {
							new EventSink(RefrigerateurElectricityModel.URI, SetModeRefrigerateur.class) });

			// 4. Les variables partagées
			Map<VariableSource,VariableSink[]> bindings = new HashMap<VariableSource,VariableSink[]>();

			// frigo : comme dans son test unitaire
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

			// nouveau : le courant de chaque appareil va au compteur.
			// Les deux s'appellent "currentIntensity", on les renomme
			// dans le compteur pour les distinguer.
			bindings.put(
					new VariableSource("currentIntensity", Double.class,
									   HotteElectricityModel.URI),
					new VariableSink[] {
							new VariableSink("currentIntensity", Double.class,
											 "currentHotteIntensity", Double.class,
											 ElectricMeterElectricityModel.URI) });
			bindings.put(
					new VariableSource("currentIntensity", Double.class,
									   RefrigerateurElectricityModel.URI),
					new VariableSink[] {
							new VariableSink("currentIntensity", Double.class,
											 "currentRefrigerateurIntensity", Double.class,
											 ElectricMeterElectricityModel.URI) });

			// 5. La maison (modèle couplé global)
			Map<String,CoupledModelDescriptor> coupledModelDescriptors = new HashMap<>();
			coupledModelDescriptors.put(
					GlobalCoupledModel.URI,
					new CoupledHIOA_Descriptor(
							GlobalCoupledModel.class,
							GlobalCoupledModel.URI,
							submodels,
							null,
							null,
							connections,
							null,
							null,
							null,
							bindings));

			// 6. L'architecture, puis le simulateur
			ArchitectureI architecture =
					new Architecture(
							GlobalCoupledModel.URI,
							atomicModelDescriptors,
							coupledModelDescriptors,
							GlobalSimulationConfigurationI.TIME_UNIT);
			SimulatorI se = architecture.constructSimulator();

			HotteElectricityModel.VERBOSE = false;
			RefrigerateurElectricityModel.VERBOSE = false;
			RefrigerateurInternalTemperatureModel.VERBOSE = false;
			ElectricMeterElectricityModel.VERBOSE = true;
			SimulationEngine.SIMULATION_STEP_SLEEP_TIME = 0L;

			// 7. Le scénario, puis on lance de 0 h à 6 h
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
	// Le scénario : celui de la hotte + celui du frigo, en même temps
	// ---------------------------------------------------------------------

	protected static Time START_TIME = new Time(0.0, GlobalSimulationConfigurationI.TIME_UNIT);
	protected static Time END_TIME   = new Time(6.0, GlobalSimulationConfigurationI.TIME_UNIT);

	protected static Time at(double hours)
	{
		return START_TIME.add(new Duration(hours, TimeUnit.HOURS));
	}

	protected static SimulationScenario classical() throws NeoSim4JavaException
	{
		return new SimulationScenario(
			// message de début
			"-----------------------------------------------------\n" +
			"Global MIL : hotte + refrigerateur + compteur\n\n" +
			"  Hotte : on 1 h (VITESSE1), VITESSE3 2 h, BOOST 3 h, off 4 h\n" +
			"          -> 0.56 kWh\n" +
			"  Frigo : on 1 h, cool 2 h, RAPIDE 3 h, suspend 3 h 30,\n" +
			"          resume 4 h, cool 4 h 30, do not cool 5 h, off 5 h 30\n" +
			"          -> 0.2625 kWh\n\n" +
			"  Expected (compteur) : 0.56 + 0.2625 = 0.8225 kWh\n" +
			"-----------------------------------------------------\n",
			// message de fin
			"\n-----------------------------------------------------\n" +
			"End Global MIL\n" +
			"-----------------------------------------------------",
			START_TIME,
			END_TIME,
			// le même scénario est donné aux deux testeurs ;
			// chacun n'exécute que les étapes qui portent son URI
			(ts, simParams) -> {
				simParams.put(
					ModelI.createRunParameterName(
						HotteUnitTesterModel.URI,
						HotteUnitTesterModel.SIMULATION_SCENARIO_RP_NAME),
					ts);
				simParams.put(
					ModelI.createRunParameterName(
						RefrigerateurUnitTesterModel.URI,
						RefrigerateurUnitTesterModel.SIMULATION_SCENARIO_RP_NAME),
					ts);
			},
			// les étapes doivent être dans l'ordre du temps : hotte et frigo mélangés
			new SimulationStep[]{
				// 1.0 h : hotte
				new SimulationStep(HotteUnitTesterModel.URI, at(1.0),
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new SwitchOnHotte(t));
						return ret;
					},
					(m, t) -> {}),
				// 1.0 h : frigo
				new SimulationStep(RefrigerateurUnitTesterModel.URI, at(1.0),
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new SwitchOnRefrigerateur(t));
						return ret;
					},
					(m, t) -> {}),
				// 2.0 h : hotte
				new SimulationStep(HotteUnitTesterModel.URI, at(2.0),
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new SetModeHotte(t, new SetModeHotte.ModeValue(HotteMode.VITESSE3)));
						return ret;
					},
					(m, t) -> {}),
				// 2.0 h : frigo
				new SimulationStep(RefrigerateurUnitTesterModel.URI, at(2.0),
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new Cool(t));
						return ret;
					},
					(m, t) -> {}),
				// 3.0 h : hotte
				new SimulationStep(HotteUnitTesterModel.URI, at(3.0),
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new SetModeHotte(t, new SetModeHotte.ModeValue(HotteMode.BOOST)));
						return ret;
					},
					(m, t) -> {}),
				// 3.0 h : frigo
				new SimulationStep(RefrigerateurUnitTesterModel.URI, at(3.0),
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new SetModeRefrigerateur(t,
								new SetModeRefrigerateur.ModeValue(RefrigerateurMode.RAPIDE)));
						return ret;
					},
					(m, t) -> {}),
				// 3.5 h : frigo
				new SimulationStep(RefrigerateurUnitTesterModel.URI, at(3.5),
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new SuspendRefrigerateur(t));
						return ret;
					},
					(m, t) -> {}),
				// 4.0 h : hotte
				new SimulationStep(HotteUnitTesterModel.URI, at(4.0),
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new SwitchOffHotte(t));
						return ret;
					},
					(m, t) -> {}),
				// 4.0 h : frigo
				new SimulationStep(RefrigerateurUnitTesterModel.URI, at(4.0),
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new ResumeRefrigerateur(t));
						return ret;
					},
					(m, t) -> {}),
				// 4.5 h : frigo
				new SimulationStep(RefrigerateurUnitTesterModel.URI, at(4.5),
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new Cool(t));
						return ret;
					},
					(m, t) -> {}),
				// 5.0 h : frigo
				new SimulationStep(RefrigerateurUnitTesterModel.URI, at(5.0),
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new DoNotCool(t));
						return ret;
					},
					(m, t) -> {}),
				// 5.5 h : frigo
				new SimulationStep(RefrigerateurUnitTesterModel.URI, at(5.5),
					(m, t) -> {
						ArrayList<EventI> ret = new ArrayList<>();
						ret.add(new SwitchOffRefrigerateur(t));
						return ret;
					},
					(m, t) -> {})
			});
	}
}
