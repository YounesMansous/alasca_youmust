package equipements.uncontrolable;

import equipements.uncontrolable.connections.AspirateurClassiqueConnector;
import equipements.uncontrolable.connections.AspirateurClassiqueOutboundPort;
import fr.sorbonne_u.components.AbstractComponent;
import fr.sorbonne_u.components.annotations.RequiredInterfaces;
import fr.sorbonne_u.components.exceptions.BCMException;
import fr.sorbonne_u.components.exceptions.ComponentShutdownException;
import fr.sorbonne_u.components.exceptions.ComponentStartException;
import fr.sorbonne_u.components.utils.tests.TestsStatistics;
import fr.sorbonne_u.exceptions.AssertionChecking;
import fr.sorbonne_u.exceptions.ImplementationInvariantException;
import fr.sorbonne_u.exceptions.InvariantException;
import fr.sorbonne_u.exceptions.PreconditionException;

/**
 * The class <code>AspirateurClassiqueTester</code> implements a component
 * performing the unit tests of the classic vacuum cleaner, each test being
 * specified as a Gherkin feature and its scenarios.
 *
 * <p><strong>Description</strong></p>
 *
 * <p>
 * The tester calls the vacuum cleaner through an outbound port, as a user
 * would do, and checks the results of the operations as well as the
 * exceptions raised when preconditions are violated.
 * </p>
 *
 * <p>Created on : 2026-10-09</p>
 *
 * @author	ALASCA youmust team
 */
@RequiredInterfaces(required = {AspirateurClassiqueUserCI.class})
public class AspirateurClassiqueTester
extends		AbstractComponent
{
	// -------------------------------------------------------------------------
	// Inner types
	// -------------------------------------------------------------------------

	/** an action that may throw, used to test violated preconditions.		*/
	protected interface Action
	{
		void run() throws Exception;
	}

	// -------------------------------------------------------------------------
	// Constants and variables
	// -------------------------------------------------------------------------

	/** when true, methods trace their execution.							*/
	public static boolean					VERBOSE = false;
	/** x coordinate of the trace window relative position.					*/
	public static int						X_RELATIVE_POSITION = 0;
	/** y coordinate of the trace window relative position.					*/
	public static int						Y_RELATIVE_POSITION = 0;

	/** outbound port used to call the vacuum cleaner.						*/
	protected AspirateurClassiqueOutboundPort	acop;
	/** URI of the inbound port of the vacuum cleaner to be tested.			*/
	protected String						aspirateurInboundPortURI;
	/** statistics on the tests results.									*/
	protected TestsStatistics				statistics;

	// -------------------------------------------------------------------------
	// Invariants
	// -------------------------------------------------------------------------

	protected static boolean	implementationInvariants(
		AspirateurClassiqueTester act
		)
	{
		assert	act != null : new PreconditionException("act != null");

		boolean ret = true;
		ret &= AssertionChecking.checkImplementationInvariant(
				act.aspirateurInboundPortURI != null &&
								!act.aspirateurInboundPortURI.isEmpty(),
				AspirateurClassiqueTester.class, act,
				"aspirateurInboundPortURI != null && "
								+ "!aspirateurInboundPortURI.isEmpty()");
		return ret;
	}

	public static boolean	staticInvariants()
	{
		boolean ret = true;
		ret &= AssertionChecking.checkStaticInvariant(
				X_RELATIVE_POSITION >= 0,
				AspirateurClassiqueTester.class,
				"X_RELATIVE_POSITION >= 0");
		ret &= AssertionChecking.checkStaticInvariant(
				Y_RELATIVE_POSITION >= 0,
				AspirateurClassiqueTester.class,
				"Y_RELATIVE_POSITION >= 0");
		return ret;
	}

	protected static boolean	invariants(AspirateurClassiqueTester act)
	{
		assert	act != null : new PreconditionException("act != null");

		boolean ret = true;
		ret &= staticInvariants();
		return ret;
	}

	// -------------------------------------------------------------------------
	// Constructors
	// -------------------------------------------------------------------------

	/**
	 * create a tester for the vacuum cleaner with the default inbound port URI.
	 *
	 * @throws Exception	<i>to do</i>.
	 */
	protected AspirateurClassiqueTester() throws Exception
	{
		this(AspirateurClassique.INBOUND_PORT_URI);
	}

	/**
	 * create a tester for the vacuum cleaner.
	 *
	 * <p><strong>Contract</strong></p>
	 *
	 * <pre>
	 * pre	{@code aspirateurInboundPortURI != null}
	 * pre	{@code !aspirateurInboundPortURI.isEmpty()}
	 * </pre>
	 *
	 * @param aspirateurInboundPortURI	URI of the inbound port of the vacuum cleaner.
	 * @throws Exception				<i>to do</i>.
	 */
	protected AspirateurClassiqueTester(String aspirateurInboundPortURI)
	throws Exception
	{
		super(1, 0);

		assert	aspirateurInboundPortURI != null &&
								!aspirateurInboundPortURI.isEmpty() :
				new PreconditionException(
						"aspirateurInboundPortURI != null && "
						+ "!aspirateurInboundPortURI.isEmpty()");

		this.aspirateurInboundPortURI = aspirateurInboundPortURI;
		this.acop = new AspirateurClassiqueOutboundPort(this);
		this.acop.publishPort();

		if (VERBOSE) {
			this.tracer.get().setTitle("Classic vacuum cleaner tester component");
			this.tracer.get().setRelativePosition(X_RELATIVE_POSITION,
												  Y_RELATIVE_POSITION);
			this.toggleTracing();
		}
		this.statistics = new TestsStatistics();

		assert	AspirateurClassiqueTester.implementationInvariants(this) :
				new ImplementationInvariantException(
					"AspirateurClassiqueTester.implementationInvariants(this)");
		assert	AspirateurClassiqueTester.invariants(this) :
				new InvariantException(
					"AspirateurClassiqueTester.invariants(this)");
	}

	// -------------------------------------------------------------------------
	// Helpers
	// -------------------------------------------------------------------------

	/**
	 * check that the vacuum cleaner is in the expected state, counting a
	 * failed condition (a "Given" that does not hold) otherwise.
	 */
	protected void		given(AspirateurClassiqueState expected)
	{
		try {
			AspirateurClassiqueState s = this.acop.getState();
			if (!expected.equals(s)) {
				this.logMessage("     but was: " + s);
				this.statistics.failedCondition();
			}
		} catch (Throwable e) {
			this.statistics.failedCondition();
			this.logMessage("     but the exception " + e + " has been raised");
		}
	}

	/**
	 * check a "Given" condition, counting a failed condition otherwise: the
	 * scenario could not be tested from the right starting point.
	 */
	protected void		given(boolean condition, String message)
	{
		if (!condition) {
			this.logMessage("     but " + message);
			this.statistics.failedCondition();
		}
	}

	/**
	 * "photo" of everything that can be observed on the vacuum cleaner: two
	 * equal snapshots mean that nothing has changed.
	 */
	protected String	snapshot() throws Exception
	{
		return "state=" + this.acop.getState() + " mode=" + this.acop.getMode()
								+ " mop=" + this.acop.getMopState()
								+ " water=" + this.acop.getWaterLevel().getData();
	}

	/** the water level of the mop tank, in litres.							*/
	protected double	water() throws Exception
	{
		return this.acop.getWaterLevel().getData();
	}

	/** the capacity of the mop tank, in litres.								*/
	protected static double	capacity()
	{
		return AspirateurClassiqueConfigurationI.WATER_TANK_CAPACITY.getData();
	}

	/**
	 * check that the action raises an exception, which is the way a violated
	 * precondition shows up through the ports, and that the refused call has
	 * not changed anything in the vacuum cleaner.
	 */
	protected void		expectPreconditionViolation(Action action)
	{
		String before = null;
		try {
			before = this.snapshot();
		} catch (Throwable e) {
			this.logMessage("     but the exception " + e + " has been raised");
			this.statistics.incorrectResult();
			return;
		}
		boolean old = BCMException.VERBOSE;
		try {
			BCMException.VERBOSE = false;
			action.run();
			this.logMessage("     but it was not thrown");
			this.statistics.incorrectResult();
		} catch (Throwable e) {
			// expected
		} finally {
			BCMException.VERBOSE = old;
		}
		this.logMessage("    And nothing has changed in the vacuum cleaner");
		try {
			String after = this.snapshot();
			if (!before.equals(after)) {
				this.logMessage("     but it changed from " + before + " to "
								+ after);
				this.statistics.incorrectResult();
			}
		} catch (Throwable e) {
			this.logMessage("     but the exception " + e + " has been raised");
			this.statistics.incorrectResult();
		}
	}

	// -------------------------------------------------------------------------
	// Tests
	// -------------------------------------------------------------------------

	public void			testGetState()
	{
		this.logMessage("Feature: Getting the state of the vacuum cleaner");
		this.logMessage("  Scenario: getting the state when off");
		this.logMessage("    Given the vacuum cleaner has not been used yet");
		try {
			this.logMessage("    When I test the state of the vacuum cleaner");
			AspirateurClassiqueState result = this.acop.getState();
			this.logMessage("    Then the vacuum cleaner is in its initial state");
			if (!AspirateurClassique.INITIAL_STATE.equals(result)) {
				this.statistics.incorrectResult();
				this.logMessage("     but was: " + result);
			}
		} catch (Throwable e) {
			this.statistics.incorrectResult();
			this.logMessage("     but the exception " + e + " has been raised");
		}
		this.statistics.updateStatistics();
	}

	public void			testGetMode()
	{
		this.logMessage("Feature: Getting the mode of the vacuum cleaner");
		this.logMessage("  Scenario: getting the mode when off");
		this.logMessage("    Given the vacuum cleaner is off");
		this.given(AspirateurClassiqueState.OFF);
		try {
			this.logMessage("    When I test the mode of the vacuum cleaner");
			AspirateurClassiqueMode result = this.acop.getMode();
			this.logMessage("    Then the vacuum cleaner is in its initial mode");
			if (!AspirateurClassique.INITIAL_MODE.equals(result)) {
				this.logMessage("     but was: " + result);
				this.statistics.incorrectResult();
			}
		} catch (Throwable e) {
			this.statistics.incorrectResult();
			this.logMessage("     but the exception " + e + " has been raised");
		}
		this.statistics.updateStatistics();
	}

	public void			testTurnOnOff()
	{
		this.logMessage("Feature: turning the vacuum cleaner on and off");

		this.logMessage("  Scenario: turning on when off");
		this.logMessage("    Given the vacuum cleaner is off");
		this.given(AspirateurClassiqueState.OFF);
		try {
			this.logMessage("    When the vacuum cleaner is turned on");
			this.acop.turnOn();
			this.logMessage("    Then the vacuum cleaner is on");
			if (!AspirateurClassiqueState.ON.equals(this.acop.getState())) {
				this.logMessage("     but was: " + this.acop.getState());
				this.statistics.incorrectResult();
			}
			this.logMessage("    And the vacuum cleaner is in mode low");
			if (!AspirateurClassiqueMode.LOW.equals(this.acop.getMode())) {
				this.logMessage("     but was: " + this.acop.getMode());
				this.statistics.incorrectResult();
			}
			this.logMessage("    And the mopping function is not active");
			if (AspirateurClassiqueState.MOP_ON.equals(this.acop.getMopState())) {
				this.logMessage("     but it was active");
				this.statistics.incorrectResult();
			}
		} catch (Throwable e) {
			this.statistics.incorrectResult();
			this.logMessage("     but the exception " + e + " has been raised");
		}
		this.statistics.updateStatistics();

		this.logMessage("  Scenario: turning on when on");
		this.logMessage("    Given the vacuum cleaner is on");
		this.given(AspirateurClassiqueState.ON);
		this.logMessage("    When the vacuum cleaner is turned on");
		this.logMessage("    Then a precondition exception is thrown");
		this.expectPreconditionViolation(() -> this.acop.turnOn());
		this.statistics.updateStatistics();

		this.logMessage("  Scenario: turning off when on");
		this.logMessage("    Given the vacuum cleaner is on");
		this.given(AspirateurClassiqueState.ON);
		try {
			this.logMessage("    When the vacuum cleaner is turned off");
			this.acop.turnOff();
			this.logMessage("    Then the vacuum cleaner is off");
			if (!AspirateurClassiqueState.OFF.equals(this.acop.getState())) {
				this.logMessage("     but was: " + this.acop.getState());
				this.statistics.incorrectResult();
			}
		} catch (Throwable e) {
			this.statistics.incorrectResult();
			this.logMessage("     but the exception " + e + " has been raised");
		}
		this.statistics.updateStatistics();

		this.logMessage("  Scenario: turning off when off");
		this.logMessage("    Given the vacuum cleaner is off");
		this.given(AspirateurClassiqueState.OFF);
		this.logMessage("    When the vacuum cleaner is turned off");
		this.logMessage("    Then a precondition exception is thrown");
		this.expectPreconditionViolation(() -> this.acop.turnOff());
		this.statistics.updateStatistics();
	}

	public void			testSetLowHigh()
	{
		this.logMessage("Feature: setting the suction mode of the vacuum cleaner");

		this.logMessage("  Scenario: setting high when low");
		this.logMessage("    Given the vacuum cleaner is on and in mode low");
		try {
			this.acop.turnOn();
			this.logMessage("    When the vacuum cleaner is set high");
			this.acop.setHigh();
			this.logMessage("    Then the vacuum cleaner is in mode high");
			if (!AspirateurClassiqueMode.HIGH.equals(this.acop.getMode())) {
				this.logMessage("     but was: " + this.acop.getMode());
				this.statistics.incorrectResult();
			}
		} catch (Throwable e) {
			this.statistics.incorrectResult();
			this.logMessage("     but the exception " + e + " has been raised");
		}
		this.statistics.updateStatistics();

		this.logMessage("  Scenario: setting high when high");
		this.logMessage("    Given the vacuum cleaner is on and in mode high");
		this.givenMode(AspirateurClassiqueMode.HIGH);
		this.logMessage("    When the vacuum cleaner is set high");
		this.logMessage("    Then a precondition exception is thrown");
		this.expectPreconditionViolation(() -> this.acop.setHigh());
		this.statistics.updateStatistics();

		this.logMessage("  Scenario: setting low when high");
		this.logMessage("    Given the vacuum cleaner is on and in mode high");
		this.givenMode(AspirateurClassiqueMode.HIGH);
		try {
			this.logMessage("    When the vacuum cleaner is set low");
			this.acop.setLow();
			this.logMessage("    Then the vacuum cleaner is in mode low");
			if (!AspirateurClassiqueMode.LOW.equals(this.acop.getMode())) {
				this.logMessage("     but was: " + this.acop.getMode());
				this.statistics.incorrectResult();
			}
		} catch (Throwable e) {
			this.statistics.incorrectResult();
			this.logMessage("     but the exception " + e + " has been raised");
		}
		this.statistics.updateStatistics();

		this.logMessage("  Scenario: setting low when low");
		this.logMessage("    Given the vacuum cleaner is on and in mode low");
		this.givenMode(AspirateurClassiqueMode.LOW);
		this.logMessage("    When the vacuum cleaner is set low");
		this.logMessage("    Then a precondition exception is thrown");
		this.expectPreconditionViolation(() -> this.acop.setLow());
		this.statistics.updateStatistics();

		this.logMessage("  Scenario: setting high when off");
		this.logMessage("    Given the vacuum cleaner is off");
		try {
			this.acop.turnOff();
		} catch (Throwable e) {
			this.statistics.failedCondition();
			this.logMessage("     but the exception " + e + " has been raised");
		}
		this.given(AspirateurClassiqueState.OFF);
		this.logMessage("    When the vacuum cleaner is set high");
		this.logMessage("    Then a precondition exception is thrown");
		this.expectPreconditionViolation(() -> this.acop.setHigh());
		this.statistics.updateStatistics();

		this.logMessage("  Scenario: setting low when off");
		this.logMessage("    Given the vacuum cleaner is off");
		this.given(AspirateurClassiqueState.OFF);
		this.logMessage("    When the vacuum cleaner is set low");
		this.logMessage("    Then a precondition exception is thrown");
		this.expectPreconditionViolation(() -> this.acop.setLow());
		this.statistics.updateStatistics();
	}

	/** check that the vacuum cleaner is in the expected suction mode.		*/
	protected void		givenMode(AspirateurClassiqueMode expected)
	{
		try {
			AspirateurClassiqueMode m = this.acop.getMode();
			this.given(expected.equals(m), "the mode was " + m);
		} catch (Throwable e) {
			this.given(false, "the exception " + e + " has been raised");
		}
	}

	/** check that the mopping function is in the expected state.			*/
	protected void		givenMop(boolean expected)
	{
		try {
			boolean m = AspirateurClassiqueState.MOP_ON.equals(this.acop.getMopState());
			this.given(m == expected, "the mopping function was "
										+ (m ? "active" : "not active"));
		} catch (Throwable e) {
			this.given(false, "the exception " + e + " has been raised");
		}
	}

	public void			testMop()
	{
		this.logMessage("Feature: mopping with the vacuum cleaner");

		this.logMessage("  Scenario: activating the mop when on");
		this.logMessage("    Given the vacuum cleaner is on without mopping");
		try {
			this.acop.turnOn();
			this.logMessage("    When the mopping function is activated");
			this.acop.activateMop();
			this.logMessage("    Then the mopping function is active");
			if (AspirateurClassiqueState.MOP_OFF.equals(this.acop.getMopState())) {
				this.logMessage("     but it was not active");
				this.statistics.incorrectResult();
			}
			this.logMessage("    And the vacuum cleaner is still on");
			if (!AspirateurClassiqueState.ON.equals(this.acop.getState())) {
				this.logMessage("     but was: " + this.acop.getState());
				this.statistics.incorrectResult();
			}
		} catch (Throwable e) {
			this.statistics.incorrectResult();
			this.logMessage("     but the exception " + e + " has been raised");
		}
		this.statistics.updateStatistics();

		this.logMessage("  Scenario: activating the mop when already active");
		this.logMessage("    Given the mopping function is active");
		this.givenMop(true);
		this.logMessage("    When the mopping function is activated");
		this.logMessage("    Then a precondition exception is thrown");
		this.expectPreconditionViolation(() -> this.acop.activateMop());
		this.statistics.updateStatistics();

		this.logMessage("  Scenario: changing the suction mode while mopping");
		this.logMessage("    Given the mopping function is active");
		this.givenMop(true);
		this.logMessage("    And the vacuum cleaner is in mode low");
		this.givenMode(AspirateurClassiqueMode.LOW);
		try {
			this.logMessage("    When the vacuum cleaner is set high");
			this.acop.setHigh();
			this.logMessage("    Then the vacuum cleaner is in mode high");
			if (!AspirateurClassiqueMode.HIGH.equals(this.acop.getMode())) {
				this.logMessage("     but was: " + this.acop.getMode());
				this.statistics.incorrectResult();
			}
			this.logMessage("    And the mopping function is still active");
			if (AspirateurClassiqueState.MOP_OFF.equals(this.acop.getMopState())) {
				this.logMessage("     but it was not active");
				this.statistics.incorrectResult();
			}
		} catch (Throwable e) {
			this.statistics.incorrectResult();
			this.logMessage("     but the exception " + e + " has been raised");
		}
		this.statistics.updateStatistics();

		this.logMessage("  Scenario: deactivating the mop when active");
		this.logMessage("    Given the mopping function is active");
		this.givenMop(true);
		try {
			this.logMessage("    When the mopping function is deactivated");
			this.acop.deactivateMop();
			this.logMessage("    Then the mopping function is not active");
			if (AspirateurClassiqueState.MOP_ON.equals(this.acop.getMopState())) {
				this.logMessage("     but it was active");
				this.statistics.incorrectResult();
			}
			this.logMessage("    And the suction mode has not changed");
			if (!AspirateurClassiqueMode.HIGH.equals(this.acop.getMode())) {
				this.logMessage("     but was: " + this.acop.getMode());
				this.statistics.incorrectResult();
			}
		} catch (Throwable e) {
			this.statistics.incorrectResult();
			this.logMessage("     but the exception " + e + " has been raised");
		}
		this.statistics.updateStatistics();

		this.logMessage("  Scenario: deactivating the mop when not active");
		this.logMessage("    Given the mopping function is not active");
		this.givenMop(false);
		this.logMessage("    When the mopping function is deactivated");
		this.logMessage("    Then a precondition exception is thrown");
		this.expectPreconditionViolation(() -> this.acop.deactivateMop());
		this.statistics.updateStatistics();

		this.logMessage("  Scenario: turning off while mopping");
		this.logMessage("    Given the vacuum cleaner is on and mopping");
		try {
			this.acop.activateMop();
			this.logMessage("    When the vacuum cleaner is turned off");
			this.acop.turnOff();
			this.logMessage("    Then the mopping function is not active");
			if (AspirateurClassiqueState.MOP_ON.equals(this.acop.getMopState())) {
				this.logMessage("     but it was active");
				this.statistics.incorrectResult();
			}
		} catch (Throwable e) {
			this.statistics.incorrectResult();
			this.logMessage("     but the exception " + e + " has been raised");
		}
		this.statistics.updateStatistics();

		this.logMessage("  Scenario: activating the mop when off");
		this.logMessage("    Given the vacuum cleaner is off");
		this.given(AspirateurClassiqueState.OFF);
		this.logMessage("    When the mopping function is activated");
		this.logMessage("    Then a precondition exception is thrown");
		this.expectPreconditionViolation(() -> this.acop.activateMop());
		this.statistics.updateStatistics();

		this.logMessage("  Scenario: deactivating the mop when off");
		this.logMessage("    Given the vacuum cleaner is off");
		this.given(AspirateurClassiqueState.OFF);
		this.logMessage("    When the mopping function is deactivated");
		this.logMessage("    Then a precondition exception is thrown");
		this.expectPreconditionViolation(() -> this.acop.deactivateMop());
		this.statistics.updateStatistics();
	}

	/**
	 * test that turning the vacuum cleaner off always brings it back to its
	 * rest state (low suction, no mopping), whatever it was doing, so that it
	 * always starts again gently.
	 *
	 * <pre>
	 * Feature: turning off brings the vacuum cleaner back to its rest state
	 *   Scenario: turning off in high mode while mopping
	 *     Given the vacuum cleaner is on, in mode high and mopping
	 *     When the vacuum cleaner is turned off
	 *     Then the vacuum cleaner is off
	 *     And it is in mode low
	 *     And the mopping function is not active
	 *   Scenario: turning on again after a full use
	 *     Given the vacuum cleaner has been turned off in mode high while mopping
	 *     When the vacuum cleaner is turned on
	 *     Then it starts in mode low without mopping
	 * </pre>
	 */
	public void			testRestState()
	{
		this.logMessage("Feature: turning off brings the vacuum cleaner back to its rest state");

		this.logMessage("  Scenario: turning off in high mode while mopping");
		this.logMessage("    Given the vacuum cleaner is on, in mode high and mopping");
		try {
			this.acop.turnOn();
			this.acop.setHigh();
			this.acop.activateMop();
			this.given(AspirateurClassiqueState.ON);
			this.givenMode(AspirateurClassiqueMode.HIGH);
			this.givenMop(true);

			this.logMessage("    When the vacuum cleaner is turned off");
			this.acop.turnOff();

			this.logMessage("    Then the vacuum cleaner is off");
			if (!AspirateurClassiqueState.OFF.equals(this.acop.getState())) {
				this.logMessage("     but was: " + this.acop.getState());
				this.statistics.incorrectResult();
			}
			this.logMessage("    And it is in mode low");
			if (!AspirateurClassiqueMode.LOW.equals(this.acop.getMode())) {
				this.logMessage("     but was: " + this.acop.getMode());
				this.statistics.incorrectResult();
			}
			this.logMessage("    And the mopping function is not active");
			if (AspirateurClassiqueState.MOP_ON.equals(this.acop.getMopState())) {
				this.logMessage("     but it was active");
				this.statistics.incorrectResult();
			}
		} catch (Throwable e) {
			this.statistics.incorrectResult();
			this.logMessage("     but the exception " + e + " has been raised");
		}
		this.statistics.updateStatistics();

		this.logMessage("  Scenario: turning on again after a full use");
		this.logMessage("    Given the vacuum cleaner has been turned off in mode high while mopping");
		this.given(AspirateurClassiqueState.OFF);
		try {
			this.logMessage("    When the vacuum cleaner is turned on");
			this.acop.turnOn();
			this.logMessage("    Then it starts in mode low without mopping");
			if (!AspirateurClassiqueMode.LOW.equals(this.acop.getMode()) ||
					AspirateurClassiqueState.MOP_ON.equals(this.acop.getMopState())) {
				this.logMessage("     but was: " + this.snapshot());
				this.statistics.incorrectResult();
			}
			// remise à l'arrêt pour terminer proprement
			this.acop.turnOff();
		} catch (Throwable e) {
			this.statistics.incorrectResult();
			this.logMessage("     but the exception " + e + " has been raised");
		}
		this.statistics.updateStatistics();
	}

	/**
	 * test the water tank of the mop: it is full at the start, the user can
	 * empty and refill it when not mopping, and the mop cannot run dry.
	 *
	 * <pre>
	 * Feature: the water tank of the mop
	 *   Scenario: the tank is full at the start
	 *     Given the vacuum cleaner has never mopped
	 *     When I read the water level
	 *     Then it is the capacity of the tank
	 *   Scenario: emptying the tank
	 *     Given the mop is not active
	 *     When the user empties the tank
	 *     Then the water level is 0
	 *   Scenario: activating the mop with an empty tank
	 *     Given the vacuum cleaner is on and its tank is empty
	 *     When the mopping function is activated
	 *     Then a precondition exception is thrown
	 *     And nothing has changed in the vacuum cleaner
	 *   Scenario: refilling the tank
	 *     Given the tank is empty and the mop is not active
	 *     When the user refills the tank
	 *     Then the water level is the capacity of the tank
	 *   Scenario: activating the mop after refilling
	 *     Given the vacuum cleaner is on and its tank is full
	 *     When the mopping function is activated
	 *     Then the mopping function is active
	 *   Scenario: refilling the tank while mopping
	 *     Given the mopping function is active
	 *     When the user refills the tank
	 *     Then a precondition exception is thrown
	 *     And nothing has changed in the vacuum cleaner
	 *   Scenario: emptying the tank while mopping
	 *     Given the mopping function is active
	 *     When the user empties the tank
	 *     Then a precondition exception is thrown
	 *     And nothing has changed in the vacuum cleaner
	 * </pre>
	 *
	 * <p>Départ : éteint, réservoir plein. Arrivée : éteint, réservoir plein.</p>
	 */
	public void			testWaterTank()
	{
		this.logMessage("Feature: the water tank of the mop");

		this.logMessage("  Scenario: the tank is full at the start");
		this.logMessage("    Given the vacuum cleaner has never mopped");
		try {
			this.logMessage("    When I read the water level");
			double level = this.water();
			this.logMessage("    Then it is the capacity of the tank");
			if (level != capacity()) {
				this.logMessage("     but was: " + level);
				this.statistics.incorrectResult();
			}
		} catch (Throwable e) {
			this.statistics.incorrectResult();
			this.logMessage("     but the exception " + e + " has been raised");
		}
		this.statistics.updateStatistics();

		this.logMessage("  Scenario: emptying the tank");
		this.logMessage("    Given the mop is not active");
		this.givenMop(false);
		try {
			this.logMessage("    When the user empties the tank");
			this.acop.emptyWaterTank();
			this.logMessage("    Then the water level is 0");
			if (this.water() != 0.0) {
				this.logMessage("     but was: " + this.water());
				this.statistics.incorrectResult();
			}
		} catch (Throwable e) {
			this.statistics.incorrectResult();
			this.logMessage("     but the exception " + e + " has been raised");
		}
		this.statistics.updateStatistics();

		this.logMessage("  Scenario: activating the mop with an empty tank");
		this.logMessage("    Given the vacuum cleaner is on and its tank is empty");
		try {
			this.acop.turnOn();
			this.given(AspirateurClassiqueState.ON);
			this.given(this.water() == 0.0, "the water level was " + this.water());
		} catch (Throwable e) {
			this.statistics.failedCondition();
			this.logMessage("     but the exception " + e + " has been raised");
		}
		this.logMessage("    When the mopping function is activated");
		this.logMessage("    Then a precondition exception is thrown");
		this.expectPreconditionViolation(() -> this.acop.activateMop());
		this.statistics.updateStatistics();

		this.logMessage("  Scenario: refilling the tank");
		this.logMessage("    Given the tank is empty and the mop is not active");
		this.givenMop(false);
		try {
			this.given(this.water() == 0.0, "the water level was " + this.water());
			this.logMessage("    When the user refills the tank");
			this.acop.refillWater();
			this.logMessage("    Then the water level is the capacity of the tank");
			if (this.water() != capacity()) {
				this.logMessage("     but was: " + this.water());
				this.statistics.incorrectResult();
			}
		} catch (Throwable e) {
			this.statistics.incorrectResult();
			this.logMessage("     but the exception " + e + " has been raised");
		}
		this.statistics.updateStatistics();

		this.logMessage("  Scenario: activating the mop after refilling");
		this.logMessage("    Given the vacuum cleaner is on and its tank is full");
		this.given(AspirateurClassiqueState.ON);
		try {
			this.given(this.water() == capacity(),
					   "the water level was " + this.water());
			this.logMessage("    When the mopping function is activated");
			this.acop.activateMop();
			this.logMessage("    Then the mopping function is active");
			if (!AspirateurClassiqueState.MOP_ON.equals(this.acop.getMopState())) {
				this.logMessage("     but it was not active");
				this.statistics.incorrectResult();
			}
		} catch (Throwable e) {
			this.statistics.incorrectResult();
			this.logMessage("     but the exception " + e + " has been raised");
		}
		this.statistics.updateStatistics();

		this.logMessage("  Scenario: refilling the tank while mopping");
		this.logMessage("    Given the mopping function is active");
		this.givenMop(true);
		this.logMessage("    When the user refills the tank");
		this.logMessage("    Then a precondition exception is thrown");
		this.expectPreconditionViolation(() -> this.acop.refillWater());
		this.statistics.updateStatistics();

		this.logMessage("  Scenario: emptying the tank while mopping");
		this.logMessage("    Given the mopping function is active");
		this.givenMop(true);
		this.logMessage("    When the user empties the tank");
		this.logMessage("    Then a precondition exception is thrown");
		this.expectPreconditionViolation(() -> this.acop.emptyWaterTank());
		this.statistics.updateStatistics();

		// remise à l'arrêt pour terminer proprement
		try {
			this.acop.turnOff();
		} catch (Throwable e) {
			this.logMessage("     but the exception " + e + " has been raised");
		}
	}

	/**
	 * run all the unit tests, in the order required by the state they leave
	 * the vacuum cleaner in, and print the statistics.
	 */
	protected void		runAllUnitTests()
	{
		this.testGetState();
		this.testGetMode();
		this.testTurnOnOff();
		this.testSetLowHigh();
		this.testMop();
		this.testRestState();
		this.testWaterTank();
		this.statistics.statisticsReport(this);
	}

	// -------------------------------------------------------------------------
	// Component life-cycle
	// -------------------------------------------------------------------------

	/**
	 * @see fr.sorbonne_u.components.AbstractComponent#start()
	 */
	@Override
	public synchronized void	start() throws ComponentStartException
	{
		super.start();

		try {
			this.doPortConnection(
					this.acop.getPortURI(),
					this.aspirateurInboundPortURI,
					AspirateurClassiqueConnector.class.getCanonicalName());
		} catch (Throwable e) {
			throw new ComponentStartException(e);
		}
	}

	/**
	 * @see fr.sorbonne_u.components.AbstractComponent#execute()
	 */
	@Override
	public synchronized void	execute() throws Exception
	{
		this.traceMessage("Vacuum cleaner tester starts the tests.\n");
		this.runAllUnitTests();
		this.traceMessage("Vacuum cleaner tester ends.\n");
	}

	/**
	 * @see fr.sorbonne_u.components.AbstractComponent#finalise()
	 */
	@Override
	public synchronized void	finalise() throws Exception
	{
		this.doPortDisconnection(this.acop.getPortURI());
		super.finalise();
	}

	/**
	 * @see fr.sorbonne_u.components.AbstractComponent#shutdown()
	 */
	@Override
	public synchronized void	shutdown() throws ComponentShutdownException
	{
		try {
			this.acop.unpublishPort();
		} catch (Throwable e) {
			throw new ComponentShutdownException(e);
		}
		super.shutdown();
	}
}
