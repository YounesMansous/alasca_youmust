package equipements.uncontrolable.mil;

import java.util.concurrent.TimeUnit;

import equipements.uncontrolable.AspirateurClassique;
import equipements.uncontrolable.AspirateurClassiqueConfigurationI;
import equipements.uncontrolable.AspirateurClassiqueImplementationI;
import fr.sorbonne_u.alasca.physical_data.Measure;
import fr.sorbonne_u.alasca.physical_data.MeasurementUnit;
import fr.sorbonne_u.components.hem2026e1.equipments.meter.ElectricMeter;
import fr.sorbonne_u.components.hem2026e1.equipments.meter.ElectricMeterConfigurationI;
import fr.sorbonne_u.components.hem2026e1.equipments.meter.ElectricMeterImplementationI;
import fr.sorbonne_u.devs_simulation.utils.AssertionChecking;

public interface		AspirateurClassiqueSimulationConfigurationI
{
	// -------------------------------------------------------------------------
	// Constants
	// -------------------------------------------------------------------------

	/** unité de temps du simulateur de l'aspirateur.							*/
	public static final TimeUnit	TIME_UNIT = TimeUnit.HOURS;

	public static boolean	staticInvariants()
	{
		boolean ret = true;
		ret &= ElectricMeterImplementationI.staticInvariants();
		ret &= AspirateurClassiqueImplementationI.staticInvariants();
		ret &= AspirateurClassique.staticInvariants();
		ret &= AssertionChecking.checkStaticInvariant(
				MeasurementUnit.AMPERES.equals(
									ElectricMeterConfigurationI.POWER_UNIT),
				AspirateurClassiqueSimulationConfigurationI.class,
				"MeasurementUnit.AMPERES.equals("
				+ "ElectricMeterConfigurationI.POWER_UNIT)");
		ret &= AssertionChecking.checkStaticInvariant(
				MeasurementUnit.VOLTS.equals(
									ElectricMeterConfigurationI.TENSION_UNIT),
				AspirateurClassiqueSimulationConfigurationI.class,
				"MeasurementUnit.VOLTS.equals("
				+ "ElectricMeterConfigurationI.TENSION_UNIT)");
		ret &= AssertionChecking.checkStaticInvariant(
				(new Measure<Double>(220.0,
									 ElectricMeterConfigurationI.TENSION_UNIT)).
						equals(ElectricMeter.TENSION),
				AspirateurClassiqueSimulationConfigurationI.class,
				"ElectricMeter.TENSION == 220 V");
		ret &= AssertionChecking.checkStaticInvariant(
				MeasurementUnit.WATTS.equals(
								AspirateurClassiqueConfigurationI.POWER_UNIT),
				AspirateurClassiqueSimulationConfigurationI.class,
				"MeasurementUnit.WATTS.equals("
				+ "AspirateurClassiqueConfigurationI.POWER_UNIT)");
		ret &= AssertionChecking.checkStaticInvariant(
				ElectricMeterConfigurationI.TENSION_UNIT.equals(
							AspirateurClassiqueConfigurationI.TENSION_UNIT),
				AspirateurClassiqueSimulationConfigurationI.class,
				"ElectricMeterConfigurationI.TENSION_UNIT.equals("
				+ "AspirateurClassiqueConfigurationI.TENSION_UNIT)");
		ret &= AssertionChecking.checkStaticInvariant(
				ElectricMeter.TENSION.equals(AspirateurClassique.TENSION),
				AspirateurClassiqueSimulationConfigurationI.class,
				"ElectricMeter.TENSION.equals(AspirateurClassique.TENSION)");
		ret &= AssertionChecking.checkStaticInvariant(
				TIME_UNIT == TimeUnit.HOURS,
				AspirateurClassiqueSimulationConfigurationI.class,
				"TIME_UNIT == TimeUnit.HOURS");
		return ret;
	}
}