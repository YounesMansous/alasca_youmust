package equipements.uncontrolable;

import fr.sorbonne_u.alasca.physical_data.Measure;
import fr.sorbonne_u.exceptions.AssertionChecking;
import fr.sorbonne_u.exceptions.PreconditionException;

/**
 * The interface <code>AspirateurClassiqueImplementationI</code> defines the
 * signatures and contracts of the operations implemented by the classic
 * vacuum cleaner component.
 *
 * <p><strong>Invariants</strong></p>
 *
 * <pre>
 * invariant	{@code getState() != null}
 * invariant	{@code getMode() != null}
 * invariant	{@code getState() == OFF implique getMopState() == MOP_OFF}
 * invariant	{@code getState() == OFF implique getMode() == LOW}
 * invariant	{@code getWaterLevel() != null && getWaterLevel() en LEQUID_UNIT}
 * invariant	{@code 0 <= getWaterLevel() <= WATER_TANK_CAPACITY}
 * invariant	{@code getMopState() == MOP_ON implique getWaterLevel() > 0}
 * </pre>
 *
 * <p>
 * Les règles sur l'arrêt disent qu'à l'arrêt, l'aspirateur est toujours dans
 * son état de repos : aspiration faible et serpillière arrêtée. C'est pourquoi
 * {@code turnOff()} remet l'aspiration en mode faible.
 * </p>
 *
 * <p>
 * <strong>Le réservoir d'eau de la serpillière.</strong> À l'étape 1, le
 * niveau d'eau est un « bouchon » : il ne baisse pas pendant que la
 * serpillière tourne, car cette consommation dépend du temps et sera calculée
 * par la simulation (étape 2). À l'étape 3, {@code getWaterLevel()} lira le
 * niveau calculé par le simulateur, et le simulateur appellera
 * {@code waterTankEmpty()} quand le réservoir sera vide.
 * </p>
 *
 * <p>Created on : 2026-10-09</p>
 *
 * @author	ALASCA youmust team
 */
public interface AspirateurClassiqueImplementationI
extends		AspirateurClassiqueConfigurationI
{
	public static boolean	staticInvariants()
	{
		boolean ret = true;
		ret &= AspirateurClassiqueConfigurationI.staticInvariants();
		return ret;
	}

	/**
	 * return true if the invariants observable through the methods of the
	 * interface are observed, false otherwise.
	 *
	 * <p><strong>Contract</strong></p>
	 *
	 * <pre>
	 * pre	{@code instance != null}
	 * post	{@code true}	// no postcondition.
	 * </pre>
	 *
	 * @param instance	the vacuum cleaner to be checked.
	 * @return			true if the invariants are observed, false otherwise.
	 */
	public static boolean	invariants(AspirateurClassiqueImplementationI instance)
	{
		assert	instance != null : new PreconditionException("instance != null");
		boolean ret = true;
		ret &= staticInvariants();
		ret &= AssertionChecking.checkInvariant(
				instance.getState() != null,
				AspirateurClassiqueImplementationI.class, instance,
				"getState() != null");
		ret &= AssertionChecking.checkInvariant(
				instance.getMode() != null,
				AspirateurClassiqueImplementationI.class, instance,
				"getMode() != null");
		// La serpillière ne fonctionne que si l'aspirateur est allumé
		ret &= AssertionChecking.checkInvariant(
				instance.getState() != AspirateurClassiqueState.OFF ||
						instance.getMopState() == AspirateurClassiqueState.MOP_OFF,
				AspirateurClassiqueImplementationI.class, instance,
				"getState() == OFF implique getMopState() == MOP_OFF");
		// À l'arrêt, l'aspiration est en mode faible : on redémarre toujours
		// doucement
		ret &= AssertionChecking.checkInvariant(
				instance.getState() != AspirateurClassiqueState.OFF ||
						instance.getMode() == AspirateurClassiqueMode.LOW,
				AspirateurClassiqueImplementationI.class, instance,
				"getState() == OFF implique getMode() == LOW");
		// Le niveau d'eau existe, est en litres et reste dans le réservoir
		ret &= AssertionChecking.checkInvariant(
				instance.getWaterLevel() != null &&
					instance.getWaterLevel().getMeasurementUnit().equals(
																LEQUID_UNIT),
				AspirateurClassiqueImplementationI.class, instance,
				"getWaterLevel() != null && getWaterLevel() en LEQUID_UNIT");
		ret &= AssertionChecking.checkInvariant(
				instance.getWaterLevel() != null &&
					instance.getWaterLevel().getData() >= 0.0 &&
					instance.getWaterLevel().getData() <=
											WATER_TANK_CAPACITY.getData(),
				AspirateurClassiqueImplementationI.class, instance,
				"0 <= getWaterLevel() <= WATER_TANK_CAPACITY");
		// La serpillière ne tourne pas à sec
		ret &= AssertionChecking.checkInvariant(
				instance.getMopState() != AspirateurClassiqueState.MOP_ON ||
					(instance.getWaterLevel() != null &&
								instance.getWaterLevel().getData() > 0.0),
				AspirateurClassiqueImplementationI.class, instance,
				"getMopState() == MOP_ON implique getWaterLevel() > 0");
		return ret;
	}

	/**
	 * return the current state of the vacuum cleaner.
	 *
	 * <p><strong>Contract</strong></p>
	 *
	 * <pre>
	 * pre	{@code true}	// no precondition.
	 * post	{@code true}	// no postcondition.
	 * </pre>
	 *
	 * @return	the current state of the vacuum cleaner.
	 */
	public AspirateurClassiqueState	getState();

	/**
	 * return the current suction mode of the vacuum cleaner.
	 *
	 * <p><strong>Contract</strong></p>
	 *
	 * <pre>
	 * pre	{@code true}	// no precondition.
	 * post	{@code true}	// no postcondition.
	 * </pre>
	 *
	 * @return	the current suction mode of the vacuum cleaner.
	 */
	public AspirateurClassiqueMode	getMode();

	/**
	 * return the state of the mopping function: {@code MOP_ON} if it is
	 * active, {@code MOP_OFF} otherwise.
	 *
	 * <p><strong>Contract</strong></p>
	 *
	 * <pre>
	 * pre	{@code true}	// no precondition.
	 * post	{@code return == MOP_ON || return == MOP_OFF}
	 * </pre>
	 *
	 * @return	the state of the mopping function.
	 */
	public AspirateurClassiqueState		getMopState();

	/**
	 * return the water level of the mop tank, in litres. This is the water
	 * level sensor of the vacuum cleaner: at step 1, it returns the stored
	 * level, which does not decrease while mopping (stub); at step 3, it will
	 * return the level computed by the simulator.
	 *
	 * <p><strong>Contract</strong></p>
	 *
	 * <pre>
	 * pre	{@code true}	// no precondition.
	 * post	{@code return != null && return.getMeasurementUnit().equals(LEQUID_UNIT)}
	 * post	{@code 0 <= return.getData() <= WATER_TANK_CAPACITY.getData()}
	 * </pre>
	 *
	 * @return	the water level of the mop tank.
	 */
	public Measure<Double>		getWaterLevel();

	/**
	 * turn on the vacuum cleaner, in low suction mode and without mopping.
	 *
	 * <p><strong>Contract</strong></p>
	 *
	 * <pre>
	 * pre	{@code getState() == AspirateurClassiqueState.OFF}
	 * post	{@code getState() == AspirateurClassiqueState.ON}
	 * post	{@code getMode() == AspirateurClassiqueMode.LOW}
	 * post	{@code getMopState() == MOP_OFF}
	 * </pre>
	 */
	public void			turnOn();

	/**
	 * turn off the vacuum cleaner, which also stops the mopping function and
	 * puts the suction back in low mode.
	 *
	 * <p><strong>Contract</strong></p>
	 *
	 * <pre>
	 * pre	{@code getState() == AspirateurClassiqueState.ON}
	 * post	{@code getState() == AspirateurClassiqueState.OFF}
	 * post	{@code getMode() == AspirateurClassiqueMode.LOW}
	 * post	{@code getMopState() == MOP_OFF}
	 * </pre>
	 */
	public void			turnOff();

	/**
	 * set the vacuum cleaner in high suction mode.
	 *
	 * <p><strong>Contract</strong></p>
	 *
	 * <pre>
	 * pre	{@code getState() == AspirateurClassiqueState.ON}
	 * pre	{@code getMode() == AspirateurClassiqueMode.LOW}
	 * post	{@code getMode() == AspirateurClassiqueMode.HIGH}
	 * </pre>
	 */
	public void			setHigh();

	/**
	 * set the vacuum cleaner in low suction mode.
	 *
	 * <p><strong>Contract</strong></p>
	 *
	 * <pre>
	 * pre	{@code getState() == AspirateurClassiqueState.ON}
	 * pre	{@code getMode() == AspirateurClassiqueMode.HIGH}
	 * post	{@code getMode() == AspirateurClassiqueMode.LOW}
	 * </pre>
	 */
	public void			setLow();

	/**
	 * activate the mopping function; the mop tank must not be empty.
	 *
	 * <p><strong>Contract</strong></p>
	 *
	 * <pre>
	 * pre	{@code getState() == AspirateurClassiqueState.ON}
	 * pre	{@code getMopState() == MOP_OFF}
	 * pre	{@code getWaterLevel().getData() > 0.0}
	 * post	{@code getMopState() == MOP_ON}
	 * </pre>
	 */
	public void			activateMop();

	/**
	 * deactivate the mopping function.
	 *
	 * <p><strong>Contract</strong></p>
	 *
	 * <pre>
	 * pre	{@code getState() == AspirateurClassiqueState.ON}
	 * pre	{@code getMopState() == MOP_ON}
	 * post	{@code getMopState() == MOP_OFF}
	 * </pre>
	 */
	public void			deactivateMop();

	/**
	 * fill the mop tank up to its capacity (user action); the user does not
	 * fill the tank while mopping.
	 *
	 * <p><strong>Contract</strong></p>
	 *
	 * <pre>
	 * pre	{@code getMopState() == MOP_OFF}
	 * post	{@code getWaterLevel().getData() == WATER_TANK_CAPACITY.getData()}
	 * </pre>
	 */
	public void			refillWater();

	/**
	 * empty the mop tank (user action, e.g. after use); the user does not
	 * empty the tank while mopping.
	 *
	 * <p><strong>Contract</strong></p>
	 *
	 * <pre>
	 * pre	{@code getMopState() == MOP_OFF}
	 * post	{@code getWaterLevel().getData() == 0.0}
	 * </pre>
	 */
	public void			emptyWaterTank();

	/**
	 * signal that the mop tank has run dry while mopping: the mop stops and the
	 * water level becomes 0. This is not a user action: it will be called by
	 * the simulator at step 3, when its water tank model reaches 0; it is not
	 * offered in {@code AspirateurClassiqueUserCI}.
	 *
	 * <p><strong>Contract</strong></p>
	 *
	 * <pre>
	 * pre	{@code true}	// no precondition: the notification may arrive at any time.
	 * post	{@code getWaterLevel().getData() == 0.0}
	 * post	{@code getMopState() == MOP_OFF}
	 * </pre>
	 */
	public void			waterTankEmpty();
}
