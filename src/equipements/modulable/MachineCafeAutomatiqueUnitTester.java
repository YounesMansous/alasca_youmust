package equipements.modulable;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

import equipements.CVMIntegrationTest;
import equipements.modulable.connections.MachineCafeAutomatiqueExternalControlConnector;
import equipements.modulable.connections.MachineCafeAutomatiqueExternalControlOutboundPort;
import equipements.modulable.connections.MachineCafeAutomatiqueInternalControlConnector;
import equipements.modulable.connections.MachineCafeAutomatiqueInternalControlOutboundPort;
import equipements.modulable.connections.MachineCafeAutomatiqueUserConnector;
import equipements.modulable.connections.MachineCafeAutomatiqueUserOutboundPort;
import fr.sorbonne_u.alasca.physical_data.Measure;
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
import fr.sorbonne_u.utils.aclocks.AcceleratedClock;
import fr.sorbonne_u.utils.aclocks.ClocksServer;
import fr.sorbonne_u.utils.aclocks.ClocksServerCI;
import fr.sorbonne_u.utils.aclocks.ClocksServerConnector;
import fr.sorbonne_u.utils.aclocks.ClocksServerOutboundPort;

@RequiredInterfaces(required = { MachineCafeAutomatiqueUserCI.class, MachineCafeAutomatiqueInternalControlCI.class,
		MachineCafeAutomatiqueExternalControlCI.class, ClocksServerCI.class })
public class MachineCafeAutomatiqueUnitTester extends AbstractComponent {
	// -------------------------------------------------------------------------
	// Types internes
	// -------------------------------------------------------------------------

	/** une action qui peut lever une exception (pour tester les refus). */
	protected interface Action {
		void run() throws Exception;
	}

	// -------------------------------------------------------------------------
	// Constantes et variables
	// -------------------------------------------------------------------------

	public static final MachineCafeAutomatiqueDrink initialCoffeeTypeChoice = MachineCafeAutomatiqueDrink.ESPRESSO;
	/**
	 * in clock-driven scenario, the delay from the start instant at which the
	 * Machine cafe automatique is started.
	 */
	public static final int SWITCH_ON_DELAY = 2;
	/**
	 * in clock-driven scenario, the delay from the start instant at which the
	 * Machine cafe automatique is switched off.
	 */
	public static final int SWITCH_OFF_DELAY = 9;
	protected final boolean isUnitTest;
	/** URI of the user component interface inbound port. */
	protected String MCAUserInboundPortURI;
	/** URI of the internal control component interface inbound port. */
	protected String MCAInternalControlInboundPortURI;
	/** URI of the external control component interface inbound port. */
	protected String MCAExternalControlInboundPortURI;

	/** user component interface outbound port. */
	protected MachineCafeAutomatiqueUserOutboundPort mcaop;
	/** internal control component interface outbound port. */
	protected MachineCafeAutomatiqueInternalControlOutboundPort mcaicop;
	/** external control component interface outbound port. */
	protected MachineCafeAutomatiqueExternalControlOutboundPort mcaecop;

	/** collector of test statistics. */
	protected TestsStatistics statistics;

	/** Si vrai, la machine affiche des traces. */
	public static boolean VERBOSE = false;
	/** Position de la fenêtre de trace. */
	public static int X_RELATIVE_POSITION = 0;

	public static int Y_RELATIVE_POSITION = 0;

	// -------------------------------------------------------------------------
	// Invariants
	// -------------------------------------------------------------------------

	/**
	 * return true if the implementation invariants are observed, false otherwise.
	 *
	 * <p>
	 * <strong>Contract</strong>
	 * </p>
	 *
	 * <pre>
	 * pre	{@code
	 * mca != null
	 * }
	 * post	{@code
	 * true
	 * }	// no postcondition.
	 * </pre>
	 *
	 * @param mca instance to be tested.
	 * @return true if the implementation invariants are observed, false otherwise.
	 */
	protected static boolean implementationInvariants(MachineCafeAutomatiqueUnitTester mca) {
		assert mca != null : new PreconditionException("mca != null");

		boolean ret = true;
		ret &= AssertionChecking.checkImplementationInvariant(
				mca.MCAUserInboundPortURI != null && !mca.MCAUserInboundPortURI.isEmpty(),
				MachineCafeAutomatiqueUnitTester.class, mca,
				"mca.MCAUserInboundPortURI != null && " + "!mca.MCAUserInboundPortURI.isEmpty()");
		ret &= AssertionChecking.checkImplementationInvariant(
				mca.MCAExternalControlInboundPortURI != null && !mca.MCAExternalControlInboundPortURI.isEmpty(),
				MachineCafeAutomatiqueUnitTester.class, mca,
				"mca.MCAExternalControlInboundPortURI != null && " + "!mca.MCAExternalControlInboundPortURI.isEmpty()");
		ret &= AssertionChecking.checkImplementationInvariant(
				mca.MCAInternalControlInboundPortURI != null && !mca.MCAInternalControlInboundPortURI.isEmpty(),
				MachineCafeAutomatiqueUnitTester.class, mca,
				"mca.MCAInternalControlInboundPortURI != null &&" + "!mca.MCAInternalControlInboundPortURI.isEmpty()");
		return ret;
	}

	public static boolean staticInvariants() {
		boolean ret = true;
		ret &= AssertionChecking.checkStaticInvariant(X_RELATIVE_POSITION >= 0, MachineCafeAutomatiqueUnitTester.class,
				"X_RELATIVE_POSITION >= 0");
		ret &= AssertionChecking.checkStaticInvariant(Y_RELATIVE_POSITION >= 0, MachineCafeAutomatiqueUnitTester.class,
				"Y_RELATIVE_POSITION >= 0");
		return ret;
	}

	protected static boolean invariants(MachineCafeAutomatiqueUnitTester mca) {
		assert mca != null : new PreconditionException("mca != null");

		boolean ret = true;
		ret &= staticInvariants();
		return ret;
	}

	// -------------------------------------------------------------------------
	// Constructeurs
	// -------------------------------------------------------------------------

	protected MachineCafeAutomatiqueUnitTester(boolean isUnitTest) throws Exception {
		this(isUnitTest, MachineCafeAutomatique.USER_INBOUND_PORT_URI,
				MachineCafeAutomatique.INTERNAL_CONTROL_INBOUND_PORT_URI,
				MachineCafeAutomatique.EXTERNAL_CONTROL_INBOUND_PORT_URI);
	}

	protected MachineCafeAutomatiqueUnitTester(boolean isUnitTest, String MCAUserInboundPortURI,
			String MCAInternalControlInboundPortURI, String MCAExternalControlInboundPortURI) throws Exception {
		super(1, 1);
		this.isUnitTest = isUnitTest;
		this.initialise(MCAUserInboundPortURI, MCAInternalControlInboundPortURI, MCAExternalControlInboundPortURI);
	}

	protected MachineCafeAutomatiqueUnitTester(boolean isUnitTest, String reflectionInboundPortURI,
			String MCAUserInboundPortURI, String MCAInternalControlInboundPortURI,
			String MCAExternalControlInboundPortURI) throws Exception {
		super(reflectionInboundPortURI, 1, 1);
		this.isUnitTest = isUnitTest;
		this.initialise(MCAUserInboundPortURI, MCAInternalControlInboundPortURI, MCAExternalControlInboundPortURI);
	}

	protected void initialise(String MCAUserInboundPortURI, String MCAInternalControlInboundPortURI,
			String MCAExternalControlInboundPortURI) throws Exception {

		this.MCAUserInboundPortURI = MCAUserInboundPortURI;
		this.mcaop = new MachineCafeAutomatiqueUserOutboundPort(this);
		this.mcaop.publishPort();

		this.MCAInternalControlInboundPortURI = MCAInternalControlInboundPortURI;
		this.mcaicop = new MachineCafeAutomatiqueInternalControlOutboundPort(this);
		this.mcaicop.publishPort();

		this.MCAExternalControlInboundPortURI = MCAExternalControlInboundPortURI;
		this.mcaecop = new MachineCafeAutomatiqueExternalControlOutboundPort(this);
		this.mcaecop.publishPort();

		if (VERBOSE) {
			this.tracer.get().setTitle("Machine Cafe Automatique tester component");
			this.tracer.get().setRelativePosition(X_RELATIVE_POSITION, Y_RELATIVE_POSITION);
			this.toggleTracing();
		}

		this.statistics = new TestsStatistics();

		assert MachineCafeAutomatiqueUnitTester.implementationInvariants(this) : new ImplementationInvariantException(
				"MachineCafeAutomatiqueUnitTester.implementationInvariants(this)");
		assert MachineCafeAutomatiqueUnitTester.invariants(this)
				: new InvariantException("MachineCafeAutomatiqueUnitTester.invariants(this)");
	}

	// -------------------------------------------------------------------------
	// Outils pour écrire les tests
	// -------------------------------------------------------------------------

	/**
	 * vérifie la condition d'un "Given". Si elle est fausse, le scénario n'a pas pu
	 * être testé correctement : on compte une condition non remplie.
	 */
	protected void given(boolean condition, String message) {
		if (!condition) {
			this.logMessage("     but " + message);
			this.statistics.failedCondition();
		}
	}

	/**
	 * vérifie la condition d'un "Then" ou d'un "And". Si elle est fausse, la
	 * machine a un bug : on compte un résultat incorrect.
	 */
	protected void check(boolean condition, String message) {
		if (!condition) {
			this.logMessage("     but " + message);
			this.statistics.incorrectResult();
		}
	}

	/** compte comme une erreur une exception que le scénario n'attendait pas. */
	protected void unexpected(Throwable e) {
		this.logMessage("     but the exception " + e + " has been raised");
		this.statistics.incorrectResult();
	}

	/**
	 * exécute une action qui doit être refusée par une exception de précondition.
	 * Renvoie vrai si l'exception a bien été levée. Les traces de BCM sont coupées
	 * pendant l'appel, car l'exception est voulue.
	 */
	protected boolean isRejected(Action action) {
		boolean old = BCMException.VERBOSE;
		try {
			BCMException.VERBOSE = false;
			action.run();
			return false;
		} catch (Throwable e) {
			return true;
		} finally {
			BCMException.VERBOSE = old;
		}
	}

	/**
	 * "photo" de tout ce qu'on peut observer de la machine. Deux photos égales
	 * signifient que rien n'a changé : c'est ce qui permet de vérifier qu'un refus
	 * ne laisse aucune trace.
	 */
	protected String snapshot() throws Exception {
		return "state=" + this.mcaicop.getState() + " drink=" + this.mcaicop.getSelectedDrink() + " intensity="
				+ this.mcaicop.getSelectedIntensity() + " size=" + this.mcaicop.getSelectedSize() + " water="
				+ this.mcaicop.getWaterTankLevel().getData() + " milk=" + this.mcaicop.getMilkTankLevel().getData()
				+ " beans=" + this.mcaicop.getBeansTanklevel().getData() + " power="
				+ this.mcaecop.getCurrentPowerLevel().getData() + " heating=" + this.mcaicop.isHeating();
	}

	/** fabrique une puissance en watts, comme la règlerait le HEM. */
	protected static Measure<Double> watts(double value) {
		return new Measure<Double>(value, MachineCafeAutomatiqueConfigurationI.POWER_UNIT);
	}

	/**
	 * joue le contrôleur interne : fait avancer un cycle déjà lancé jusqu'au
	 * maintien au chaud (READY_HOT), en passant par la vapeur si la boisson
	 * contient du lait.
	 */
	protected void finishCycle() throws Exception {
		if (this.mcaicop.isWarmingUp()) {
			this.mcaicop.startRinsing();
		}
		if (this.mcaicop.isRinsing()) {
			this.mcaicop.startGrinding();
		}
		this.mcaicop.startInfusing();
		this.mcaicop.startBrewing();
		if (!this.mcaicop.startReady()) {
			this.mcaicop.startSteaming();
			this.mcaicop.startReady();
		}
	}

	public void testStartWithoutDrink() {
		this.logMessage("Feature: le bouton Start signale ce qui manque");
		this.logMessage("  Scenario: appuyer sur Start sans avoir choisi de boisson");
		try {
			this.logMessage("    Given la machine est neuve et éteinte");
			this.given(MachineCafeAutomatiqueState.OFF.equals(this.mcaicop.getState()), "la machine n'était pas OFF");
			this.logMessage("    And aucune boisson n'est choisie");
			this.given(this.mcaicop.getSelectedDrink() == null, "une boisson était déjà choisie");
			String before = this.snapshot();

			this.logMessage("    When l'utilisateur appuie sur Start");
			MachineCafeAutomatiqueStartResult result = this.mcaop.pressStart();

			this.logMessage("    Then la machine signale NO_DRINK_SELECTED");
			this.check(result == MachineCafeAutomatiqueStartResult.NO_DRINK_SELECTED, "le résultat était " + result);
			this.logMessage("    And rien n'a changé dans la machine");
			this.check(before.equals(this.snapshot()), "l'état a changé : " + this.snapshot());
		} catch (Throwable e) {
			this.unexpected(e);
		}
		this.statistics.updateStatistics();
	}

	public void testStartWhileBusy() {
		this.logMessage("Feature: le bouton Start signale ce qui manque");
		this.logMessage("  Scenario: appuyer sur Start alors qu'un café est en préparation");
		try {
			this.logMessage("    Given un cappuccino est en train de chauffer");
			this.mcaop.chooseCoffeeType(MachineCafeAutomatiqueDrink.CAPPUCCINO);
			MachineCafeAutomatiqueStartResult first = this.mcaop.pressStart();
			this.given(first == MachineCafeAutomatiqueStartResult.STARTED && this.mcaicop.isWarmingUp(),
					"le cycle n'a pas démarré (" + first + ")");
			String before = this.snapshot();

			this.logMessage("    When l'utilisateur appuie de nouveau sur Start");
			MachineCafeAutomatiqueStartResult result = this.mcaop.pressStart();

			this.logMessage("    Then la machine signale BUSY");
			this.check(result == MachineCafeAutomatiqueStartResult.BUSY, "le résultat était " + result);
			this.logMessage("    And le cycle en cours n'a pas changé");
			this.check(before.equals(this.snapshot()), "l'état a changé : " + this.snapshot());
		} catch (Throwable e) {
			this.unexpected(e);
		}
		this.statistics.updateStatistics();
	}

	public void testCannotChangeDrinkDuringCycle() {
		this.logMessage("Feature: l'utilisateur ne peut pas interrompre un cycle");
		this.logMessage("  Scenario: changer de boisson pendant la préparation");
		try {
			this.logMessage("    Given un cappuccino est en train de chauffer");
			this.given(
					this.mcaicop.isWarmingUp()
							&& this.mcaicop.getSelectedDrink() == MachineCafeAutomatiqueDrink.CAPPUCCINO,
					"la machine ne chauffait pas un cappuccino");
			String before = this.snapshot();

			this.logMessage("    When l'utilisateur choisit un expresso");
			boolean rejected = this.isRejected(() -> this.mcaop.chooseCoffeeType(MachineCafeAutomatiqueDrink.ESPRESSO));

			this.logMessage("    Then le choix est refusé par une exception de précondition");
			this.check(rejected, "aucune exception n'a été levée");
			this.logMessage("    And la boisson en préparation est toujours le cappuccino");
			this.check(this.mcaicop.getSelectedDrink() == MachineCafeAutomatiqueDrink.CAPPUCCINO,
					"la boisson est devenue " + this.mcaicop.getSelectedDrink());
			this.logMessage("    And rien n'a changé dans la machine");
			this.check(before.equals(this.snapshot()), "l'état a changé : " + this.snapshot());
		} catch (Throwable e) {
			this.unexpected(e);
		}
		this.statistics.updateStatistics();
	}

	/**
	 * teste que l'utilisateur ne peut pas éteindre la machine pendant un cycle.
	 *
	 * <pre>
	 * Feature: l'utilisateur ne peut pas interrompre un cycle
	 *   Scenario: éteindre la machine pendant la préparation
	 *     Given un cappuccino est en train de chauffer
	 *     When l'utilisateur éteint la machine
	 *     Then l'extinction est refusée par une exception de précondition
	 *     And la machine est toujours en train de chauffer
	 * </pre>
	 *
	 * <p>
	 * Départ et arrivée : WARMING_UP (cappuccino).
	 * </p>
	 */
	public void testCannotSwitchOffDuringCycle() {
		this.logMessage("Feature: l'utilisateur ne peut pas interrompre un cycle");
		this.logMessage("  Scenario: éteindre la machine pendant la préparation");
		try {
			this.logMessage("    Given un cappuccino est en train de chauffer");
			this.given(this.mcaicop.isWarmingUp(), "la machine ne chauffait pas");
			String before = this.snapshot();

			this.logMessage("    When l'utilisateur éteint la machine");
			boolean rejected = this.isRejected(() -> this.mcaop.switchOff());

			this.logMessage("    Then l'extinction est refusée par une exception de précondition");
			this.check(rejected, "aucune exception n'a été levée");
			this.logMessage("    And la machine est toujours en train de chauffer");
			this.check(before.equals(this.snapshot()), "l'état a changé : " + this.snapshot());
		} catch (Throwable e) {
			this.unexpected(e);
		}
		this.statistics.updateStatistics();
	}

	/**
	 * teste que le HEM peut suspendre la chauffe, qui se met alors en pause.
	 *
	 * <pre>
	 * Feature: le HEM peut retarder un café sans le rater
	 *   Scenario: suspendre la machine pendant la chauffe
	 *     Given un cappuccino est en train de chauffer
	 *     When le HEM met la puissance de la chaudière à 0
	 *     Then la suspension est acceptée
	 *     And la machine indique qu'elle est suspendable
	 *   Scenario: la chauffe est en pause tant que le HEM suspend la machine
	 *     Given la machine est suspendue pendant la chauffe
	 *     When le contrôleur veut terminer la chauffe
	 *     Then la transition est refusée
	 *     And la machine est toujours en train de chauffer
	 *     And après la reprise par le HEM, la chauffe peut se terminer
	 * </pre>
	 *
	 * <p>
	 * Départ : WARMING_UP. Arrivée : RINSING, puissance maximale.
	 * </p>
	 */
	public void testHEMSuspendsWarmingUp() {
		this.logMessage("Feature: le HEM peut retarder un café sans le rater");

		this.logMessage("  Scenario: suspendre la machine pendant la chauffe");
		try {
			this.logMessage("    Given un cappuccino est en train de chauffer");
			this.given(this.mcaicop.isWarmingUp(), "la machine ne chauffait pas");

			this.logMessage("    When le HEM met la puissance de la chaudière à 0");
			boolean rejected = this.isRejected(() -> this.mcaecop.setCurrentPowerLevel(watts(0.0)));

			this.logMessage("    Then la suspension est acceptée");
			this.check(!rejected, "la suspension a été refusée");
			this.check(this.mcaecop.getCurrentPowerLevel().getData() == 0.0,
					"la puissance vaut " + this.mcaecop.getCurrentPowerLevel().getData());
			this.logMessage("    And la machine indique qu'elle est suspendable");
			this.check(this.mcaecop.isSuspendable(), "isSuspendable() a renvoyé false");
		} catch (Throwable e) {
			this.unexpected(e);
		}
		this.statistics.updateStatistics();

		this.logMessage("  Scenario: la chauffe est en pause tant que le HEM " + "suspend la machine");
		try {
			this.logMessage("    Given la machine est suspendue pendant la chauffe");
			this.given(this.mcaicop.isWarmingUp() && this.mcaecop.getCurrentPowerLevel().getData() == 0.0,
					"la machine n'était pas suspendue en chauffe");

			this.logMessage("    When le contrôleur veut terminer la chauffe");
			boolean result = this.mcaicop.startRinsing();

			this.logMessage("    Then la transition est refusée");
			this.check(!result, "startRinsing() a renvoyé true");
			this.logMessage("    And la machine est toujours en train de chauffer");
			this.check(this.mcaicop.isWarmingUp(), "l'état est devenu " + this.mcaicop.getState());
			this.logMessage("    And après la reprise par le HEM, la chauffe peut " + "se terminer");
			this.mcaecop.setCurrentPowerLevel(watts(MachineCafeAutomatiqueConfigurationI.MAX_POWER_LEVEL.getData()));
			this.check(this.mcaicop.startRinsing() && this.mcaicop.isRinsing(),
					"la chauffe ne s'est pas terminée après la reprise");
		} catch (Throwable e) {
			this.unexpected(e);
		}
		this.statistics.updateStatistics();
	}

	/**
	 * teste que le HEM ne peut pas couper la chaudière une fois l'eau chaude.
	 *
	 * <pre>
	 * Feature: le HEM peut retarder un café sans le rater
	 *   Scenario: couper la chaudière pendant le rinçage
	 *     Given la machine est en train de rincer
	 *     When le HEM met la puissance de la chaudière à 0
	 *     Then la coupure est refusée par une exception de précondition
	 *     And la machine indique qu'elle n'est pas suspendable
	 *     And la puissance n'a pas changé
	 * </pre>
	 *
	 * <p>
	 * Départ : RINSING. Arrivée : GRINDING.
	 * </p>
	 */
	public void testHEMCannotCutDuringCycle() {
		this.logMessage("Feature: le HEM peut retarder un café sans le rater");
		this.logMessage("  Scenario: couper la chaudière pendant le rinçage");
		try {
			this.logMessage("    Given la machine est en train de rincer");
			this.given(this.mcaicop.isRinsing(), "la machine ne rinçait pas");
			String before = this.snapshot();

			this.logMessage("    When le HEM met la puissance de la chaudière à 0");
			boolean rejected = this.isRejected(() -> this.mcaecop.setCurrentPowerLevel(watts(0.0)));

			this.logMessage("    Then la coupure est refusée par une exception de précondition");
			this.check(rejected, "aucune exception n'a été levée");
			this.logMessage("    And la machine indique qu'elle n'est pas suspendable");
			this.check(!this.mcaecop.isSuspendable(), "isSuspendable() a renvoyé true");
			this.logMessage("    And la puissance n'a pas changé");
			this.check(before.equals(this.snapshot()), "l'état a changé : " + this.snapshot());

			// préparation du test suivant : le rinçage est terminé
			this.mcaicop.startGrinding();
		} catch (Throwable e) {
			this.unexpected(e);
		}
		this.statistics.updateStatistics();
	}

	/**
	 * teste que le contrôleur ne peut pas sauter la pré-infusion.
	 *
	 * <pre>
	 * Feature: le cycle ne peut être ni sauté ni inversé
	 *   Scenario: infuser directement après le broyage
	 *     Given la machine est en train de broyer
	 *     When le contrôleur lance l'infusion sans pré-infusion
	 *     Then la transition est refusée
	 *     And l'eau n'a pas été consommée et rien n'a changé
	 * </pre>
	 *
	 * <p>
	 * Départ et arrivée : GRINDING.
	 * </p>
	 */
	public void testCannotSkipPreInfusion() {
		this.logMessage("Feature: le cycle ne peut être ni sauté ni inversé");
		this.logMessage("  Scenario: infuser directement après le broyage");
		try {
			this.logMessage("    Given la machine est en train de broyer");
			this.given(this.mcaicop.isGrinding(), "la machine ne broyait pas");
			String before = this.snapshot();

			this.logMessage("    When le contrôleur lance l'infusion sans pré-infusion");
			boolean result = this.mcaicop.startBrewing();

			this.logMessage("    Then la transition est refusée");
			this.check(!result, "startBrewing() a renvoyé true");
			this.logMessage("    And l'eau n'a pas été consommée et rien n'a changé");
			this.check(before.equals(this.snapshot()), "l'état a changé : " + this.snapshot());
		} catch (Throwable e) {
			this.unexpected(e);
		}
		this.statistics.updateStatistics();
	}

	/**
	 * teste qu'un cappuccino ne peut pas être servi sans la vapeur.
	 *
	 * <pre>
	 * Feature: le cycle ne peut être ni sauté ni inversé
	 *   Scenario: servir un cappuccino sans faire la vapeur
	 *     Given un cappuccino est en train d'infuser
	 *     When le contrôleur veut passer au maintien au chaud
	 *     Then la transition est refusée
	 *     And la machine est toujours en train d'infuser
	 * </pre>
	 *
	 * <p>
	 * Départ : GRINDING. Arrivée : READY_HOT (cappuccino servi).
	 * </p>
	 */
	public void testCannotSkipSteaming() {
		this.logMessage("Feature: le cycle ne peut être ni sauté ni inversé");
		this.logMessage("  Scenario: servir un cappuccino sans faire la vapeur");
		try {
			this.logMessage("    Given un cappuccino est en train d'infuser");
			this.mcaicop.startInfusing();
			this.mcaicop.startBrewing();
			this.given(
					this.mcaicop.isBrewing()
							&& this.mcaicop.getSelectedDrink() == MachineCafeAutomatiqueDrink.CAPPUCCINO,
					"la machine n'infusait pas un cappuccino");
			String before = this.snapshot();

			this.logMessage("    When le contrôleur veut passer au maintien au chaud");
			boolean result = this.mcaicop.startReady();

			this.logMessage("    Then la transition est refusée");
			this.check(!result, "startReady() a renvoyé true");
			this.logMessage("    And la machine est toujours en train d'infuser");
			this.check(before.equals(this.snapshot()), "l'état a changé : " + this.snapshot());

			// préparation du test suivant : la vapeur puis le maintien au chaud
			this.mcaicop.startSteaming();
			this.mcaicop.startReady();
		} catch (Throwable e) {
			this.unexpected(e);
		}
		this.statistics.updateStatistics();
	}

	/**
	 * teste qu'un Start sur une machine déjà chaude saute la chauffe.
	 *
	 * <pre>
	 * Feature: le bouton Start choisit le bon chemin
	 *   Scenario: relancer un café quand la machine est déjà chaude
	 *     Given la machine maintient l'eau au chaud
	 *     And le thermostat est en train de chauffer
	 *     When l'utilisateur appuie sur Start
	 *     Then le cycle démarre
	 *     And la machine passe directement au broyage, sans chauffe ni rinçage
	 *     And le thermostat est arrêté
	 * </pre>
	 *
	 * <p>
	 * Départ : READY_HOT. Arrivée : READY_HOT (2e cappuccino servi).
	 * </p>
	 */
	public void testHotStartGoesToGrinding() {
		this.logMessage("Feature: le bouton Start choisit le bon chemin");
		this.logMessage("  Scenario: relancer un café quand la machine est déjà chaude");
		try {
			this.logMessage("    Given la machine maintient l'eau au chaud");
			this.given(this.mcaicop.isReady(), "la machine n'était pas en READY_HOT");
			this.logMessage("    And le thermostat est en train de chauffer");
			this.mcaicop.startHeating();
			this.given(this.mcaicop.isHeating(), "le thermostat ne chauffait pas");

			this.logMessage("    When l'utilisateur appuie sur Start");
			MachineCafeAutomatiqueStartResult result = this.mcaop.pressStart();

			this.logMessage("    Then le cycle démarre");
			this.check(result == MachineCafeAutomatiqueStartResult.STARTED, "le résultat était " + result);
			this.logMessage("    And la machine passe directement au broyage, sans " + "chauffe ni rinçage");
			this.check(this.mcaicop.isGrinding(), "l'état est " + this.mcaicop.getState());
			this.logMessage("    And le thermostat est arrêté");
			this.check(!this.mcaicop.isHeating(), "le thermostat chauffe encore");

			// préparation du test suivant : le café est servi
			this.finishCycle();
		} catch (Throwable e) {
			this.unexpected(e);
		}
		this.statistics.updateStatistics();
	}

	public void testMilkLimit() {
		this.logMessage("Feature: le bouton Start signale ce qui manque");

		this.logMessage("  Scenario: commander un latte avec trop peu de lait");
		try {
			this.logMessage("    Given il reste 0,12 L de lait");
			// préparation : après deux cappuccinos il reste 0,30 L ; un latte
			// en consomme 0,18 L
			this.mcaop.chooseCoffeeType(MachineCafeAutomatiqueDrink.LATTE);
			this.mcaop.pressStart();
			this.finishCycle();
			this.given(Math.abs(this.mcaicop.getMilkTankLevel().getData() - 0.12) < 1e-9,
					"il reste " + this.mcaicop.getMilkTankLevel().getData() + " L");
			this.logMessage("    And un latte (0,18 L de lait) est choisi");
			this.given(this.mcaicop.getSelectedDrink() == MachineCafeAutomatiqueDrink.LATTE,
					"la boisson choisie n'est pas un latte");
			String before = this.snapshot();

			this.logMessage("    When l'utilisateur appuie sur Start");
			MachineCafeAutomatiqueStartResult result = this.mcaop.pressStart();

			this.logMessage("    Then la machine signale MISSING_MILK");
			this.check(result == MachineCafeAutomatiqueStartResult.MISSING_MILK, "le résultat était " + result);
			this.logMessage("    And ni l'eau, ni le lait, ni les grains n'ont été " + "consommés");
			this.check(before.equals(this.snapshot()), "l'état a changé : " + this.snapshot());
		} catch (Throwable e) {
			this.unexpected(e);
		}
		this.statistics.updateStatistics();

		this.logMessage("  Scenario: commander un expresso avec le même réservoir " + "de lait");
		try {
			this.logMessage("    Given il reste 0,12 L de lait");
			this.given(Math.abs(this.mcaicop.getMilkTankLevel().getData() - 0.12) < 1e-9,
					"il reste " + this.mcaicop.getMilkTankLevel().getData() + " L");
			this.logMessage("    And un expresso est choisi");
			this.mcaop.chooseCoffeeType(MachineCafeAutomatiqueDrink.ESPRESSO);

			this.logMessage("    When l'utilisateur appuie sur Start");
			MachineCafeAutomatiqueStartResult result = this.mcaop.pressStart();

			this.logMessage("    Then le cycle démarre, car un expresso ne demande " + "pas de lait");
			this.check(result == MachineCafeAutomatiqueStartResult.STARTED, "le résultat était " + result);

			// préparation du test suivant : l'expresso est servi
			this.finishCycle();
		} catch (Throwable e) {
			this.unexpected(e);
		}
		this.statistics.updateStatistics();
	}

	public void testStartWhileSuspended() {
		this.logMessage("Feature: le bouton Start signale ce qui manque");
		this.logMessage("  Scenario: appuyer sur Start pendant une suspension par le HEM");
		try {
			this.logMessage("    Given la machine maintient l'eau au chaud");
			this.given(this.mcaicop.isReady(), "la machine n'était pas en READY_HOT");
			this.logMessage("    And le HEM a mis la puissance de la chaudière à 0");
			this.mcaecop.setCurrentPowerLevel(watts(0.0));
			this.given(this.mcaecop.getCurrentPowerLevel().getData() == 0.0, "la puissance n'est pas à 0");
			String before = this.snapshot();

			this.logMessage("    When l'utilisateur appuie sur Start");
			MachineCafeAutomatiqueStartResult result = this.mcaop.pressStart();

			this.logMessage("    Then la machine signale NO_POWER");
			this.check(result == MachineCafeAutomatiqueStartResult.NO_POWER, "le résultat était " + result);
			this.logMessage("    And rien n'a changé dans la machine");
			this.check(before.equals(this.snapshot()), "l'état a changé : " + this.snapshot());
		} catch (Throwable e) {
			this.unexpected(e);
		}
		this.statistics.updateStatistics();
	}

	public void testPowerBackAfterSwitchOff() {
		this.logMessage("Feature: le HEM peut retarder un café sans le rater");
		this.logMessage("  Scenario: éteindre une machine suspendue puis relancer " + "un café");
		try {
			this.logMessage("    Given la machine est suspendue par le HEM en " + "maintien au chaud");
			this.given(this.mcaicop.isReady() && this.mcaecop.getCurrentPowerLevel().getData() == 0.0,
					"la machine n'était pas suspendue en READY_HOT");

			this.logMessage("    When l'utilisateur éteint la machine");
			this.mcaop.switchOff();

			this.logMessage("    Then la machine est en veille");
			this.check(MachineCafeAutomatiqueState.OFF.equals(this.mcaicop.getState()),
					"l'état est " + this.mcaicop.getState());
			this.logMessage("    And la puissance permise est revenue au maximum");
			// equals et non == : getData() renvoie deux objets Double, et ==
			// comparerait les objets eux-mêmes au lieu de leurs valeurs
			this.check(
					this.mcaecop.getCurrentPowerLevel().getData()
							.equals(MachineCafeAutomatiqueConfigurationI.MAX_POWER_LEVEL.getData()),
					"la puissance vaut " + this.mcaecop.getCurrentPowerLevel().getData());
			this.logMessage("    And un nouvel appui sur Start démarre la chauffe");
			MachineCafeAutomatiqueStartResult result = this.mcaop.pressStart();
			this.check(result == MachineCafeAutomatiqueStartResult.STARTED && this.mcaicop.isWarmingUp(),
					"le résultat était " + result + ", l'état " + this.mcaicop.getState());

			// remise en veille pour terminer proprement
			this.finishCycle();
			this.mcaop.switchOff();
		} catch (Throwable e) {
			this.unexpected(e);
		}
		this.statistics.updateStatistics();
	}

	/**
	 * lance tous les tests, dans l'ordre où chacun prépare le suivant, puis affiche
	 * le bilan.
	 */
	public void runAllUnitTests() {
		this.testStartWithoutDrink(); // test 1
		this.testStartWhileBusy(); // test 2
		this.testCannotChangeDrinkDuringCycle(); // test 9
		this.testCannotSwitchOffDuringCycle(); // test 24
		this.testHEMSuspendsWarmingUp(); // tests 27 et 28
		this.testHEMCannotCutDuringCycle(); // test 30
		this.testCannotSkipPreInfusion(); // test 12
		this.testCannotSkipSteaming(); // test 14
		this.testHotStartGoesToGrinding(); // test 20
		this.testMilkLimit(); // tests 3 et 4
		this.testStartWhileSuspended(); // test 7
		this.testPowerBackAfterSwitchOff(); // test 33

		this.statistics.statisticsReport(this);
	}

	// -------------------------------------------------------------------------
	// Component life-cycle
	// -------------------------------------------------------------------------

	/**
	 * @see fr.sorbonne_u.components.AbstractComponent#start()
	 */
	@Override
	public synchronized void start() throws ComponentStartException {
		super.start();

		try {
			this.doPortConnection(this.mcaop.getPortURI(), this.MCAUserInboundPortURI,
					MachineCafeAutomatiqueUserConnector.class.getCanonicalName());
			this.doPortConnection(this.mcaicop.getPortURI(), MCAInternalControlInboundPortURI,
					MachineCafeAutomatiqueInternalControlConnector.class.getCanonicalName());
			this.doPortConnection(this.mcaecop.getPortURI(), MCAExternalControlInboundPortURI,
					MachineCafeAutomatiqueExternalControlConnector.class.getCanonicalName());
		} catch (Throwable e) {
			throw new ComponentStartException(e);
		}
	}

	/**
	 * @see fr.sorbonne_u.components.AbstractComponent#execute()
	 */
	@Override
	public synchronized void execute() throws Exception {
		if (this.isUnitTest) {
			this.runAllUnitTests();
		} else {
			// Test d'intégration : le tester joue l'utilisateur et le
			// contrôleur interne. À SWITCH_ON_DELAY, il lance un café et le
			// fait aller jusqu'au maintien au chaud (READY_HOT) ; le HEM fait
			// ses tests au milieu ; à SWITCH_OFF_DELAY, il éteint la machine
			// (permis en READY_HOT).
			ClocksServerOutboundPort clocksServerOutboundPort = new ClocksServerOutboundPort(this);
			clocksServerOutboundPort.publishPort();
			this.doPortConnection(clocksServerOutboundPort.getPortURI(), ClocksServer.STANDARD_INBOUNDPORT_URI,
					ClocksServerConnector.class.getCanonicalName());
			this.traceMessage("Machine Cafe Automatique tester gets the clock.\n");
			AcceleratedClock ac = clocksServerOutboundPort.getClock(CVMIntegrationTest.CLOCK_URI);
			this.doPortDisconnection(clocksServerOutboundPort.getPortURI());
			clocksServerOutboundPort.unpublishPort();
			clocksServerOutboundPort = null;

			Instant startInstant = ac.getStartInstant();
			Instant machineStart = startInstant.plusSeconds(SWITCH_ON_DELAY);
			Instant machineSwitchOff = startInstant.plusSeconds(SWITCH_OFF_DELAY);
			this.traceMessage("Machine Cafe Automatique tester waits until start.\n");
			ac.waitUntilStart();
			this.traceMessage("Machine Cafe Automatique tester schedules start and switch off.\n");
			long delayToStart = ac.nanoDelayUntilInstant(machineStart);
			long delayToSwitchOff = ac.nanoDelayUntilInstant(machineSwitchOff);

			// This is to avoid mixing the 'this' of the task object with the 'this'
			// representing the component object in the code of the next methods run
			AbstractComponent o = this;

			// schedule the start of a coffee
			this.scheduleTaskOnComponent(new AbstractComponent.AbstractTask() {
				@Override
				public void run() {
					try {
						o.traceMessage("Machine Cafe Automatique starts.\n");
						mcaop.chooseCoffeeType(initialCoffeeTypeChoice);
						MachineCafeAutomatiqueStartResult result =
												mcaop.pressStart();
						o.traceMessage("Start result : " + result + ".\n");
						// le tester joue le contrôleur interne : il fait
						// avancer les phases jusqu'au maintien au chaud
						finishCycle();
						o.traceMessage("Machine Cafe Automatique is "
									   + mcaicop.getState() + ".\n");
					} catch (Throwable e) {
						e.printStackTrace();
					}
				}
			}, delayToStart, TimeUnit.NANOSECONDS);

			// to be completed with a more covering scenario

			// schedule the switch off
			this.scheduleTaskOnComponent(new AbstractComponent.AbstractTask() {
				@Override
				public void run() {
					try {
						o.traceMessage("Machine Cafe Automatique switches off.\n");
						mcaop.switchOff();
					} catch (Throwable e) {
						e.printStackTrace();
					}
				}
			}, delayToSwitchOff, TimeUnit.NANOSECONDS);
		}
	}

	/**
	 * @see fr.sorbonne_u.components.AbstractComponent#finalise()
	 */
	@Override
	public synchronized void finalise() throws Exception {
		this.doPortDisconnection(this.mcaop.getPortURI());
		this.doPortDisconnection(this.mcaicop.getPortURI());
		this.doPortDisconnection(this.mcaecop.getPortURI());
		super.finalise();
	}

	/**
	 * @see fr.sorbonne_u.components.AbstractComponent#shutdown()
	 */
	@Override
	public synchronized void shutdown() throws ComponentShutdownException {
		try {
			this.mcaop.unpublishPort();
			this.mcaicop.unpublishPort();
			this.mcaecop.unpublishPort();
		} catch (Throwable e) {
			throw new ComponentShutdownException(e);
		}
		super.shutdown();
	}
}
