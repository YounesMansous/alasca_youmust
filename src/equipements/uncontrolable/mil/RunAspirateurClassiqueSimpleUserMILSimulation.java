package equipements.uncontrolable.mil;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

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
import fr.sorbonne_u.devs_simulation.models.time.Duration;
import fr.sorbonne_u.devs_simulation.models.time.Time;
import fr.sorbonne_u.devs_simulation.simulators.SimulationEngine;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.SimulatorI;

public class RunAspirateurClassiqueSimpleUserMILSimulation {
	/** unité de temps de la simulation en heure. */
	protected static final TimeUnit TU = AspirateurClassiqueSimulationConfigurationI.TIME_UNIT;

	public static void main(String[] args) {
		assert AspirateurClassiqueSimulationConfigurationI.staticInvariants();
		Time.setPrintPrecision(4);
		Duration.setPrintPrecision(4);

		try {
			SimulatorI se = buildArchitecture().constructSimulator();

			AspirateurClassiqueElectricityModel.VERBOSE = true;
			AspirateurClassiqueWaterTankModel.VERBOSE = true;
			AspirateurClassiqueSimpleUserModel.VERBOSE = true;
			SimulationEngine.SIMULATION_STEP_SLEEP_TIME = 0L;

			// une journée, de 0 h à 24 h
			se.doStandAloneSimulation(0.0, 24.0);
			System.out.println(se.getSimulatedModel().getFinalReport());
			System.exit(0);
		} catch (Throwable e) {
			throw new RuntimeException(e);
		}
	}

	protected static ArchitectureI buildArchitecture() throws Exception {
		Map<String, AbstractAtomicModelDescriptor> atomicModelDescriptors = new HashMap<>();
		atomicModelDescriptors.put(AspirateurClassiqueElectricityModel.URI, AtomicHIOA_Descriptor
				.create(AspirateurClassiqueElectricityModel.class, AspirateurClassiqueElectricityModel.URI, TU, null));
		atomicModelDescriptors.put(AspirateurClassiqueWaterTankModel.URI, AtomicModelDescriptor
				.create(AspirateurClassiqueWaterTankModel.class, AspirateurClassiqueWaterTankModel.URI, TU, null));
		atomicModelDescriptors.put(AspirateurClassiqueSimpleUserModel.URI, AtomicModelDescriptor
				.create(AspirateurClassiqueSimpleUserModel.class, AspirateurClassiqueSimpleUserModel.URI, TU, null));

		Set<String> submodels = new HashSet<String>();
		submodels.add(AspirateurClassiqueElectricityModel.URI);
		submodels.add(AspirateurClassiqueWaterTankModel.URI);
		submodels.add(AspirateurClassiqueSimpleUserModel.URI);

		Map<EventSource, EventSink[]> connections = new HashMap<EventSource, EventSink[]>();
		String user = AspirateurClassiqueSimpleUserModel.URI;
		String elec = AspirateurClassiqueElectricityModel.URI;
		String tank = AspirateurClassiqueWaterTankModel.URI;
		connect(connections, user, SwitchOnAspirateurClassique.class, elec, tank);
		connect(connections, user, SwitchOffAspirateurClassique.class, elec, tank);
		connect(connections, user, ActivateMopAspirateurClassique.class, elec, tank);
		connect(connections, user, DeactivateMopAspirateurClassique.class, elec, tank);
		connect(connections, user, SetHighAspirateurClassique.class, elec);
		connect(connections, user, SetLowAspirateurClassique.class, elec);
		connect(connections, user, RefillWaterAspirateurClassique.class, tank);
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
}
// -----------------------------------------------------------------------------
