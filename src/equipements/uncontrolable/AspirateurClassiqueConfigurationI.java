package equipements.uncontrolable;

import fr.sorbonne_u.alasca.physical_data.Measure;
import fr.sorbonne_u.alasca.physical_data.MeasurementUnit;
import fr.sorbonne_u.exceptions.AssertionChecking;

public interface AspirateurClassiqueConfigurationI {
	/** measurement unit for power used in this appliance. */
	public static final MeasurementUnit POWER_UNIT = MeasurementUnit.WATTS;
	/** measurement unit for tension used in this appliance. */
	public static final MeasurementUnit TENSION_UNIT = MeasurementUnit.VOLTS;

	public static final MeasurementUnit LEQUID_UNIT = MeasurementUnit.LITRES;

	public static final Measure<Double> WATER_TANK_CAPACITY = new Measure<Double>(2.0, LEQUID_UNIT);

	// -------------------------------------------------------------------------
	// Invariants
	// -------------------------------------------------------------------------

	/**
	 * return true if the static invariants are observed, false otherwise.
	 * 
	 * <p>
	 * <strong>Contract</strong>
	 * </p>
	 * 
	 * <pre>
	 * post	{@code
	 * true
	 * }	// no postcondition.
	 * </pre>
	 *
	 * @return true if the static invariants are observed, false otherwise.
	 */
	public static boolean staticInvariants() {
		boolean ret = true;
		ret &= AssertionChecking.checkStaticInvariant(POWER_UNIT != null, AspirateurClassiqueConfigurationI.class,
				"POWER_UNIT != null");
		ret &= AssertionChecking.checkStaticInvariant(TENSION_UNIT != null, AspirateurClassiqueConfigurationI.class,
				"TENSION_UNIT != null");
		ret &= AssertionChecking.checkStaticInvariant(LEQUID_UNIT != null, AspirateurClassiqueConfigurationI.class,
				"LEQUID_UNIT != null");
		ret &= AssertionChecking.checkStaticInvariant(POWER_UNIT == MeasurementUnit.WATTS,
				AspirateurClassiqueConfigurationI.class, "POWER_UNIT == WATTS");
		ret &= AssertionChecking.checkStaticInvariant(TENSION_UNIT == MeasurementUnit.VOLTS,
				AspirateurClassiqueConfigurationI.class, "TENSION_UNIT == VOLTS");
		ret &= AssertionChecking.checkStaticInvariant(LEQUID_UNIT == MeasurementUnit.LITRES,
				AspirateurClassiqueConfigurationI.class, "LEQUID_UNIT == LITRES");
		ret &= AssertionChecking.checkStaticInvariant(
				WATER_TANK_CAPACITY.getMeasurementUnit().equals(LEQUID_UNIT) && WATER_TANK_CAPACITY.getData() == 2.0,
				AspirateurClassiqueConfigurationI.class,
				"WATER_TANK_CAPACITY.equals(LEQUID_UNIT) && WATER_TANK_CAPACITY == 2.0");
		return ret;
	}
}
