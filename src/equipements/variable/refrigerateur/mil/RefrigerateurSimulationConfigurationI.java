package equipements.variable.refrigerateur.mil;
import java.util.concurrent.TimeUnit;

import equipements.variable.Refrigerateur;
import equipements.variable.RefrigerateurConfigurationI;
import fr.sorbonne_u.alasca.physical_data.Measure;
import fr.sorbonne_u.alasca.physical_data.MeasurementUnit;
import fr.sorbonne_u.components.hem2026e1.equipments.meter.ElectricMeter;
import fr.sorbonne_u.components.hem2026e1.equipments.meter.ElectricMeterConfigurationI;
import fr.sorbonne_u.components.hem2026e1.equipments.meter.ElectricMeterImplementationI;
import fr.sorbonne_u.devs_simulation.utils.AssertionChecking;

public interface RefrigerateurSimulationConfigurationI {

	public static final TimeUnit TIME_UNIT = TimeUnit.HOURS;
	public static boolean	staticInvariants()
	{
		boolean ret = true;
		ret &= ElectricMeterImplementationI.staticInvariants();
		ret &= RefrigerateurConfigurationI.staticInvariants();
		ret &= Refrigerateur.staticInvariants();
		ret &= AssertionChecking.checkStaticInvariant(
				MeasurementUnit.AMPERES.equals(
									ElectricMeterConfigurationI.POWER_UNIT),
				RefrigerateurSimulationConfigurationI.class,
				"MeasurementUnit.AMPERES.equals("
				+ "ElectricMeterConfigurationI.POWER_UNIT)");
		ret &= AssertionChecking.checkStaticInvariant(
				MeasurementUnit.VOLTS.equals(
									ElectricMeterConfigurationI.TENSION_UNIT),
				RefrigerateurSimulationConfigurationI.class,
				"MeasurementUnit.VOLTS.equals("
				+ "ElectricMeterConfigurationI.TENSION_UNIT)");
		ret &= AssertionChecking.checkStaticInvariant(
				(new Measure<Double>(220.0,
									 ElectricMeterConfigurationI.TENSION_UNIT)).
						equals(ElectricMeter.TENSION),
						RefrigerateurSimulationConfigurationI.class,
				"(new Measure<Double>(220.0, ElectricMeterConfigurationI."
				+ "TENSION_UNIT)).equals(ElectricMeter.TENSION)");
		ret &= AssertionChecking.checkStaticInvariant(
				MeasurementUnit.WATTS.equals(RefrigerateurConfigurationI.POWER_UNIT),
				RefrigerateurSimulationConfigurationI.class,
				"MeasurementUnit.WATTS.equals(RefrigerateurConfigurationI.POWER_UNIT)");
		ret &= AssertionChecking.checkStaticInvariant(
				ElectricMeterConfigurationI.TENSION_UNIT.equals(
						RefrigerateurConfigurationI.TENSION_UNIT),
				RefrigerateurSimulationConfigurationI.class,
				"ElectricMeterConfigurationI.TENSION_UNIT.equals("
				+ "RefrigerateurConfigurationI.TENSION_UNIT)");
		ret &= AssertionChecking.checkStaticInvariant(
				ElectricMeter.TENSION.equals(Refrigerateur.TENSION),
				RefrigerateurSimulationConfigurationI.class,
				"ElectricMeter.TENSION.equals(Refrigerateur.TENSION)");
		ret &= AssertionChecking.checkStaticInvariant(
				TIME_UNIT != null,
				RefrigerateurSimulationConfigurationI.class,
				"TIME_UNIT != null");
		ret &= AssertionChecking.checkStaticInvariant(
				MeasurementUnit.CELSIUS.equals(RefrigerateurConfigurationI.TEMPERATURE_UNIT),
				RefrigerateurSimulationConfigurationI.class,
				"MeasurementUnit.CELSIUS.equals(RefrigerateurConfigurationI.TEMPERATURE_UNIT)");
		return ret;
	}

}
