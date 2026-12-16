package equipements.modulable.mil;

import java.util.concurrent.TimeUnit;

import equipements.modulable.MachineCafeAutomatique;
import equipements.modulable.MachineCafeAutomatiqueConfigurationI;
import fr.sorbonne_u.alasca.physical_data.Measure;
import fr.sorbonne_u.alasca.physical_data.MeasurementUnit;
import fr.sorbonne_u.components.hem2026e1.equipments.meter.ElectricMeter;
import fr.sorbonne_u.components.hem2026e1.equipments.meter.ElectricMeterConfigurationI;
import fr.sorbonne_u.components.hem2026e1.equipments.meter.ElectricMeterImplementationI;
import fr.sorbonne_u.devs_simulation.utils.AssertionChecking;

public interface MachineCafeAutomatiqueSimulationConfigurationI
{
	public static final TimeUnit TIME_UNIT = TimeUnit.HOURS;

	public static boolean staticInvariants()
	{
		boolean ret = true;
		ret &= ElectricMeterImplementationI.staticInvariants();
		ret &= MachineCafeAutomatiqueConfigurationI.staticInvariants();
		ret &= MachineCafeAutomatique.staticImplementationInvariants();
		ret &= AssertionChecking.checkStaticInvariant(
				MeasurementUnit.AMPERES.equals(ElectricMeterConfigurationI.POWER_UNIT),
				MachineCafeAutomatiqueSimulationConfigurationI.class,
				"MeasurementUnit.AMPERES.equals(ElectricMeterConfigurationI.POWER_UNIT)");
		ret &= AssertionChecking.checkStaticInvariant(
				MeasurementUnit.VOLTS.equals(ElectricMeterConfigurationI.TENSION_UNIT),
				MachineCafeAutomatiqueSimulationConfigurationI.class,
				"MeasurementUnit.VOLTS.equals(ElectricMeterConfigurationI.TENSION_UNIT)");
		ret &= AssertionChecking.checkStaticInvariant(
				new Measure<Double>(220.0, ElectricMeterConfigurationI.TENSION_UNIT)
												.equals(ElectricMeter.TENSION),
				MachineCafeAutomatiqueSimulationConfigurationI.class,
				"ElectricMeter.TENSION == 220 V");
		ret &= AssertionChecking.checkStaticInvariant(
				MeasurementUnit.WATTS.equals(MachineCafeAutomatiqueConfigurationI.POWER_UNIT),
				MachineCafeAutomatiqueSimulationConfigurationI.class,
				"MeasurementUnit.WATTS.equals(MachineCafeAutomatiqueConfigurationI.POWER_UNIT)");
		ret &= AssertionChecking.checkStaticInvariant(
				ElectricMeterConfigurationI.TENSION_UNIT.equals(
								MachineCafeAutomatiqueConfigurationI.TENSION_UNIT),
				MachineCafeAutomatiqueSimulationConfigurationI.class,
				"ElectricMeterConfigurationI.TENSION_UNIT.equals("
				+ "MachineCafeAutomatiqueConfigurationI.TENSION_UNIT)");
		ret &= AssertionChecking.checkStaticInvariant(
				ElectricMeter.TENSION.equals(MachineCafeAutomatiqueConfigurationI.TENSION),
				MachineCafeAutomatiqueSimulationConfigurationI.class,
				"ElectricMeter.TENSION.equals(MachineCafeAutomatiqueConfigurationI.TENSION)");
		ret &= AssertionChecking.checkStaticInvariant(
				TIME_UNIT == TimeUnit.HOURS,
				MachineCafeAutomatiqueSimulationConfigurationI.class,
				"TIME_UNIT == TimeUnit.HOURS");
		return ret;
	}
}
