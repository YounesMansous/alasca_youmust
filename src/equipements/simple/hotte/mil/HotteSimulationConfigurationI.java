package equipements.simple.hotte.mil;

import java.util.concurrent.TimeUnit;

import equipements.simple.Hotte;
import equipements.simple.HotteConfigurationI;
import equipements.simple.HotteImplementationI;
import fr.sorbonne_u.alasca.physical_data.Measure;
import fr.sorbonne_u.alasca.physical_data.MeasurementUnit;
import fr.sorbonne_u.components.hem2026e1.equipments.meter.ElectricMeter;
import fr.sorbonne_u.components.hem2026e1.equipments.meter.ElectricMeterConfigurationI;
import fr.sorbonne_u.components.hem2026e1.equipments.meter.ElectricMeterImplementationI;
import fr.sorbonne_u.devs_simulation.utils.AssertionChecking;

public interface HotteSimulationConfigurationI {

	public static final TimeUnit	TIME_UNIT = TimeUnit.HOURS;

	
	public static boolean	staticInvariants()
	{
		boolean ret = true;
		ret &= ElectricMeterImplementationI.staticInvariants();
		ret &= HotteImplementationI.staticInvariants();
		ret &= Hotte.staticInvariants();
		ret &= AssertionChecking.checkStaticInvariant(
				MeasurementUnit.AMPERES.equals(
									ElectricMeterConfigurationI.POWER_UNIT),
				HotteSimulationConfigurationI.class,
				"MeasurementUnit.AMPERES.equals("
				+ "ElectricMeterConfigurationI.POWER_UNIT)");
		ret &= AssertionChecking.checkStaticInvariant(
				MeasurementUnit.VOLTS.equals(
									ElectricMeterConfigurationI.TENSION_UNIT),
				HotteSimulationConfigurationI.class,
				"MeasurementUnit.VOLTS.equals("
				+ "ElectricMeterConfigurationI.TENSION_UNIT)");
		ret &= AssertionChecking.checkStaticInvariant(
				(new Measure<Double>(220.0,
									 ElectricMeterConfigurationI.TENSION_UNIT)).
						equals(ElectricMeter.TENSION),
				HotteSimulationConfigurationI.class,
				"(new Measure<Double>(220.0, ElectricMeterConfigurationI."
				+ "TENSION_UNIT)).equals(ElectricMeter.TENSION)");
		ret &= AssertionChecking.checkStaticInvariant(
				MeasurementUnit.WATTS.equals(HotteConfigurationI.POWER_UNIT),
				HotteSimulationConfigurationI.class,
				"MeasurementUnit.WATTS.equals(HotteConfigurationI.POWER_UNIT)");
		ret &= AssertionChecking.checkStaticInvariant(
				ElectricMeterConfigurationI.TENSION_UNIT.equals(
						HotteConfigurationI.TENSION_UNIT),
				HotteSimulationConfigurationI.class,
				"ElectricMeterConfigurationI.TENSION_UNIT.equals("
				+ "HotteConfigurationI.TENSION_UNIT)");
		ret &= AssertionChecking.checkStaticInvariant(
				ElectricMeter.TENSION.equals(Hotte.TENSION),
				HotteSimulationConfigurationI.class,
				"ElectricMeter.TENSION.equals(Hotte.TENSION)");
		ret &= AssertionChecking.checkStaticInvariant(
				TIME_UNIT != null,
				HotteSimulationConfigurationI.class,
				"TIME_UNIT != null");
		return ret;
	}
}


