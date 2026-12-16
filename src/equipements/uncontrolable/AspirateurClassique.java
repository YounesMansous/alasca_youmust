package equipements.uncontrolable;

import equipements.uncontrolable.connections.AspirateurClassiqueInboundPort;
import fr.sorbonne_u.alasca.physical_data.Measure;
import fr.sorbonne_u.alasca.physical_data.MeasurementUnit;
import fr.sorbonne_u.components.AbstractComponent;
import fr.sorbonne_u.components.annotations.OfferedInterfaces;
import fr.sorbonne_u.components.exceptions.ComponentShutdownException;
import fr.sorbonne_u.exceptions.AssertionChecking;
import fr.sorbonne_u.exceptions.ImplementationInvariantException;
import fr.sorbonne_u.exceptions.InvariantException;
import fr.sorbonne_u.exceptions.PreconditionException;

/**
 * La classe <code>AspirateurClassique</code> implémente un aspirateur
 * classique (traîneau), appareil <i>incontrôlable</i> : il est piloté
 * uniquement par son utilisateur, et le HEM ne peut que constater sa
 * consommation au compteur.
 *
 * <p><strong>Description</strong></p>
 *
 * <p>
 * L'aspirateur a deux modes d'aspiration, faible (500 W) et fort (1200 W), et
 * une fonction serpillière indépendante, qui ne marche que s'il est allumé et
 * que son réservoir d'eau (2 L) n'est pas vide.
 * </p>
 *
 * <pre>
 * OFF --turnOn--> ON (LOW, sans serpillière)
 * ON  LOW  --setHigh--> ON HIGH --setLow--> ON LOW
 * ON  --activateMop--> ON + serpillière --deactivateMop--> ON
 * ON  --turnOff--> OFF (remis en LOW, serpillière arrêtée)
 * serpillière arrêtée --refillWater / emptyWaterTank--> réservoir plein / vide
 * serpillière en marche --waterTankEmpty (simulateur, étape 3)--> arrêtée, réservoir vide
 * </pre>
 *
 * <p>
 * Le niveau d'eau est un « bouchon » à l'étape 1 : il ne baisse pas pendant que
 * la serpillière tourne. Cette consommation dépend du temps ; elle sera
 * calculée par le modèle de simulation du réservoir (étape 2) et lue par le
 * composant à l'étape 3.
 * </p>
 *
 * <p>
 * Comme l'aspirateur n'a qu'un seul thread, ses méthodes ne s'exécutent jamais
 * en même temps : il n'y a pas besoin de verrous.
 * </p>
 *
 * <p><strong>Implementation Invariants</strong></p>
 *
 * <pre>
 * invariant	{@code currentState != null}
 * invariant	{@code currentMode != null}
 * invariant	{@code currentMopState == MOP_ON || currentMopState == MOP_OFF}
 * invariant	{@code currentState == OFF implique currentMopState == MOP_OFF}
 * invariant	{@code currentState == OFF implique currentMode == LOW}
 * invariant	{@code waterLevel != null && waterLevel en LEQUID_UNIT}
 * invariant	{@code 0 <= waterLevel <= WATER_TANK_CAPACITY}
 * invariant	{@code currentMopState == MOP_ON implique waterLevel > 0}
 * </pre>
 *
 * <p><strong>Invariants</strong></p>
 *
 * <pre>
 * invariant	{@code REFLECTION_INBOUND_PORT_URI != null && !REFLECTION_INBOUND_PORT_URI.isEmpty()}
 * invariant	{@code INBOUND_PORT_URI != null && !INBOUND_PORT_URI.isEmpty()}
 * invariant	{@code 0 < LOW_POWER < HIGH_POWER}
 * invariant	{@code TENSION == 220 V}
 * invariant	{@code INITIAL_STATE == OFF && INITIAL_MODE == LOW}
 * invariant	{@code X_RELATIVE_POSITION >= 0 && Y_RELATIVE_POSITION >= 0}
 * </pre>
 *
 * <p>Created on : 2026-10-09</p>
 *
 * @author	ALASCA youmust team
 */
@OfferedInterfaces(offered = {AspirateurClassiqueUserCI.class})
public class AspirateurClassique
extends		AbstractComponent
implements	AspirateurClassiqueImplementationI
{
	// -------------------------------------------------------------------------
	// Constantes et variables
	// -------------------------------------------------------------------------

	/** URI du port de réflexion du composant.								*/
	public static final String			REFLECTION_INBOUND_PORT_URI =
			"ASPIRATEUR-CLASSIQUE-RIP-URI";
	/** URI du port entrant de l'interface utilisateur.						*/
	public static final String			INBOUND_PORT_URI =
			"ASPIRATEUR-CLASSIQUE-INBOUND-PORT-URI";

	/** Si vrai, l'aspirateur affiche des traces.							*/
	public static boolean				VERBOSE = false;
	/** Position de la fenêtre de trace.									*/
	public static int					X_RELATIVE_POSITION = 0;
	public static int					Y_RELATIVE_POSITION = 0;

	/** Consommation en mode fort (HIGH), en watts.							*/
	public static final Measure<Double>	HIGH_POWER =
			new Measure<Double>(1200.0, POWER_UNIT);
	/** Consommation en mode faible (LOW), en watts.						*/
	public static final Measure<Double>	LOW_POWER =
			new Measure<Double>(500.0, POWER_UNIT);
	/** Tension d'alimentation, en volts.									*/
	public static final Measure<Double>	TENSION =
			new Measure<Double>(220.0, TENSION_UNIT);
	/** Puissance de la pompe qui humidifie la serpillière, en watts ; elle
	 *  s'ajoute à celle de l'aspiration quand la serpillière tourne.
	 *  Hypothèse : une petite pompe à eau de quelques dizaines de watts.	*/
	public static final Measure<Double>	MOP_POWER =
			new Measure<Double>(30.0, POWER_UNIT);
	/** Débit d'eau de la serpillière, en litres par heure : avec un
	 *  réservoir de 2 L, la serpillière tourne 1 h 40 avant qu'il soit vide.
	 *  Utilisé par la simulation (étape 2).									*/
	public static final Measure<Double>	MOP_WATER_FLOW =
			new Measure<Double>(1.2, MeasurementUnit.LITRES_PER_HOUR);

	/** État de départ de l'aspirateur.										*/
	public static final AspirateurClassiqueState	INITIAL_STATE =
			AspirateurClassiqueState.OFF;
	/** Mode de départ de l'aspirateur.										*/
	public static final AspirateurClassiqueMode		INITIAL_MODE =
			AspirateurClassiqueMode.LOW;
	/** Mode de départ de la serpilliere..										*/
	public static final AspirateurClassiqueState		INITIAL_MOP_STATE =
			AspirateurClassiqueState.MOP_OFF;
	/** État courant : allumé ou éteint.									*/
	protected AspirateurClassiqueState	currentState;
	/** Mode d'aspiration courant.											*/
	protected AspirateurClassiqueMode	currentMode;
	/** Mode courant de la serpilliere.										*/
	protected AspirateurClassiqueState	currentMopState;
	/** Niveau d'eau du réservoir de la serpillière, en litres.				*/
	protected Measure<Double>			waterLevel;
	/** Port entrant qui offre les services à l'utilisateur.				*/
	protected AspirateurClassiqueInboundPort	acip;

	// -------------------------------------------------------------------------
	// Invariants
	// -------------------------------------------------------------------------

	/**
	 * retourne vrai si les constantes internes du composant sont cohérentes.
	 *
	 * <p><strong>Contract</strong></p>
	 *
	 * <pre>
	 * pre	{@code true}	// no precondition.
	 * post	{@code true}	// no postcondition.
	 * </pre>
	 *
	 * @return	vrai si les invariants statiques d'implémentation sont respectés.
	 */
	public static boolean	staticImplementationInvariants()
	{
		boolean ret = true;
		// Les puissances sont en watts et le mode fort consomme plus
		ret &= AssertionChecking.checkStaticImplementationInvariant(
				HIGH_POWER.getMeasurementUnit().equals(POWER_UNIT) &&
						LOW_POWER.getMeasurementUnit().equals(POWER_UNIT),
				AspirateurClassique.class,
				"HIGH_POWER et LOW_POWER en POWER_UNIT");
		ret &= AssertionChecking.checkStaticImplementationInvariant(
				LOW_POWER.getData() > 0.0 &&
						LOW_POWER.getData() < HIGH_POWER.getData(),
				AspirateurClassique.class,
				"0 < LOW_POWER < HIGH_POWER");
		// Une prise française : 220 V
		ret &= AssertionChecking.checkStaticImplementationInvariant(
				TENSION.getMeasurementUnit().equals(TENSION_UNIT) &&
						TENSION.getData() == 220.0,
				AspirateurClassique.class,
				"TENSION en TENSION_UNIT && TENSION == 220");
		// L'état de départ respecte les invariants : éteint, en mode faible
		ret &= AssertionChecking.checkStaticImplementationInvariant(
				INITIAL_STATE == AspirateurClassiqueState.OFF &&
						INITIAL_MODE == AspirateurClassiqueMode.LOW,
				AspirateurClassique.class,
				"INITIAL_STATE == OFF && INITIAL_MODE == LOW");
		// La serpillière est arrêtée au départ
		ret &= AssertionChecking.checkStaticImplementationInvariant(
				INITIAL_MOP_STATE == AspirateurClassiqueState.MOP_OFF,
				AspirateurClassique.class,
				"INITIAL_MOP_STATE == MOP_OFF");
		// La pompe : en watts, positive, plus petite que l'aspiration
		ret &= AssertionChecking.checkStaticImplementationInvariant(
				MOP_POWER.getMeasurementUnit().equals(POWER_UNIT) &&
						MOP_POWER.getData() > 0.0 &&
						MOP_POWER.getData() < LOW_POWER.getData(),
				AspirateurClassique.class,
				"MOP_POWER en POWER_UNIT && 0 < MOP_POWER < LOW_POWER");
		// Le débit d'eau : en litres par heure, positif
		ret &= AssertionChecking.checkStaticImplementationInvariant(
				MOP_WATER_FLOW.getMeasurementUnit().equals(
										MeasurementUnit.LITRES_PER_HOUR) &&
						MOP_WATER_FLOW.getData() > 0.0,
				AspirateurClassique.class,
				"MOP_WATER_FLOW en LITRES_PER_HOUR && MOP_WATER_FLOW > 0");
		return ret;
	}

	/**
	 * retourne vrai si les attributs de l'aspirateur sont cohérents.
	 *
	 * <p><strong>Contract</strong></p>
	 *
	 * <pre>
	 * pre	{@code ac != null}
	 * post	{@code true}	// no postcondition.
	 * </pre>
	 *
	 * @param ac	instance à vérifier.
	 * @return		vrai si les invariants d'implémentation sont respectés.
	 */
	protected static boolean	implementationInvariants(AspirateurClassique ac)
	{
		assert	ac != null : new PreconditionException("ac != null");

		boolean ret = true;
		ret &= staticImplementationInvariants();
		ret &= AssertionChecking.checkImplementationInvariant(
				ac.currentState != null,
				AspirateurClassique.class, ac,
				"currentState != null");
		ret &= AssertionChecking.checkImplementationInvariant(
				ac.currentMode != null,
				AspirateurClassique.class, ac,
				"currentMode != null");
		// la serpillière n'a que deux états (l'énumération est partagée avec
		// ON et OFF, il faut donc le vérifier)
		ret &= AssertionChecking.checkImplementationInvariant(
				ac.currentMopState == AspirateurClassiqueState.MOP_ON ||
						ac.currentMopState == AspirateurClassiqueState.MOP_OFF,
				AspirateurClassique.class, ac,
				"currentMopState == MOP_ON || currentMopState == MOP_OFF");
		ret &= AssertionChecking.checkImplementationInvariant(
				ac.currentState != AspirateurClassiqueState.OFF || ac.currentMopState == AspirateurClassiqueState.MOP_OFF,
				AspirateurClassique.class, ac,
				"currentState == OFF implique currentMopState == MOP_OFF");
		ret &= AssertionChecking.checkImplementationInvariant(
				ac.currentState != AspirateurClassiqueState.OFF ||
						ac.currentMode == AspirateurClassiqueMode.LOW,
				AspirateurClassique.class, ac,
				"currentState == OFF implique currentMode == LOW");
		// Le réservoir : en litres, entre vide et plein
		ret &= AssertionChecking.checkImplementationInvariant(
				ac.waterLevel != null &&
						ac.waterLevel.getMeasurementUnit().equals(LEQUID_UNIT),
				AspirateurClassique.class, ac,
				"waterLevel != null && waterLevel en LEQUID_UNIT");
		ret &= AssertionChecking.checkImplementationInvariant(
				ac.waterLevel != null &&
						ac.waterLevel.getData() >= 0.0 &&
						ac.waterLevel.getData() <= WATER_TANK_CAPACITY.getData(),
				AspirateurClassique.class, ac,
				"0 <= waterLevel <= WATER_TANK_CAPACITY");
		// La serpillière ne tourne pas à sec
		ret &= AssertionChecking.checkImplementationInvariant(
				ac.currentMopState != AspirateurClassiqueState.MOP_ON ||
						(ac.waterLevel != null && ac.waterLevel.getData() > 0.0),
				AspirateurClassique.class, ac,
				"currentMopState == MOP_ON implique waterLevel > 0");
		return ret;
	}

	/**
	 * retourne vrai si les invariants statiques sont respectés.
	 *
	 * <p><strong>Contract</strong></p>
	 *
	 * <pre>
	 * pre	{@code true}	// no precondition.
	 * post	{@code true}	// no postcondition.
	 * </pre>
	 *
	 * @return	vrai si les invariants statiques sont respectés.
	 */
	public static boolean	staticInvariants()
	{
		boolean ret = true;
		ret &= AspirateurClassiqueImplementationI.staticInvariants();
		ret &= AssertionChecking.checkStaticInvariant(
				REFLECTION_INBOUND_PORT_URI != null &&
								!REFLECTION_INBOUND_PORT_URI.isEmpty(),
				AspirateurClassique.class,
				"REFLECTION_INBOUND_PORT_URI != null && "
								+ "!REFLECTION_INBOUND_PORT_URI.isEmpty()");
		ret &= AssertionChecking.checkStaticInvariant(
				INBOUND_PORT_URI != null && !INBOUND_PORT_URI.isEmpty(),
				AspirateurClassique.class,
				"INBOUND_PORT_URI != null && !INBOUND_PORT_URI.isEmpty()");
		ret &= AssertionChecking.checkStaticInvariant(
				X_RELATIVE_POSITION >= 0,
				AspirateurClassique.class,
				"X_RELATIVE_POSITION >= 0");
		ret &= AssertionChecking.checkStaticInvariant(
				Y_RELATIVE_POSITION >= 0,
				AspirateurClassique.class,
				"Y_RELATIVE_POSITION >= 0");
		return ret;
	}

	/**
	 * retourne vrai si les invariants vus de l'extérieur sont respectés : ceux
	 * du composant et ceux de son interface.
	 *
	 * <p><strong>Contract</strong></p>
	 *
	 * <pre>
	 * pre	{@code ac != null}
	 * post	{@code true}	// no postcondition.
	 * </pre>
	 *
	 * @param ac	instance à vérifier.
	 * @return		vrai si les invariants sont respectés.
	 */
	protected static boolean	invariants(AspirateurClassique ac)
	{
		assert	ac != null : new PreconditionException("ac != null");

		boolean ret = true;
		ret &= staticInvariants();
		ret &= AspirateurClassiqueImplementationI.invariants(ac);
		return ret;
	}

	// -------------------------------------------------------------------------
	// Constructeurs
	// -------------------------------------------------------------------------

	/**
	 * crée l'aspirateur avec l'URI par défaut de son port entrant.
	 *
	 * <p><strong>Contract</strong></p>
	 *
	 * <pre>
	 * pre	{@code true}	// no precondition.
	 * post	{@code getState() == INITIAL_STATE}
	 * post	{@code getMode() == INITIAL_MODE}
	 * post	{@code getMopState() == MOP_OFF}
	 * post	{@code getWaterLevel().getData() == WATER_TANK_CAPACITY.getData()}
	 * </pre>
	 *
	 * @throws Exception	<i>to do</i>.
	 */
	protected			AspirateurClassique() throws Exception
	{
		this(INBOUND_PORT_URI);
	}

	/**
	 * crée l'aspirateur avec l'URI donnée pour son port entrant.
	 *
	 * <p><strong>Contract</strong></p>
	 *
	 * <pre>
	 * pre	{@code inboundPortURI != null && !inboundPortURI.isEmpty()}
	 * post	{@code getState() == INITIAL_STATE}
	 * post	{@code getMode() == INITIAL_MODE}
	 * post	{@code getMopState() == MOP_OFF}
	 * post	{@code getWaterLevel().getData() == WATER_TANK_CAPACITY.getData()}
	 * </pre>
	 *
	 * @param inboundPortURI	URI du port entrant de l'aspirateur.
	 * @throws Exception		<i>to do</i>.
	 */
	protected			AspirateurClassique(String inboundPortURI)
	throws Exception
	{
		this(REFLECTION_INBOUND_PORT_URI, inboundPortURI);
	}

	/**
	 * crée l'aspirateur avec l'URI de son port de réflexion et celle de son
	 * port entrant.
	 *
	 * <p><strong>Contract</strong></p>
	 *
	 * <pre>
	 * pre	{@code reflectionInboundPortURI != null && !reflectionInboundPortURI.isEmpty()}
	 * pre	{@code inboundPortURI != null && !inboundPortURI.isEmpty()}
	 * post	{@code getState() == INITIAL_STATE}
	 * post	{@code getMode() == INITIAL_MODE}
	 * post	{@code getMopState() == MOP_OFF}
	 * post	{@code getWaterLevel().getData() == WATER_TANK_CAPACITY.getData()}
	 * </pre>
	 *
	 * @param reflectionInboundPortURI	URI du port de réflexion.
	 * @param inboundPortURI			URI du port entrant de l'aspirateur.
	 * @throws Exception				<i>to do</i>.
	 */
	protected			AspirateurClassique(
		String reflectionInboundPortURI,
		String inboundPortURI
		) throws Exception
	{
		// un seul thread, pas de thread planifiable : l'aspirateur ne fait
		// que répondre aux appels de son utilisateur
		super(reflectionInboundPortURI, 1, 0);
		this.initialise(inboundPortURI);
	}

	/**
	 * initialise l'état de l'aspirateur et publie son port entrant.
	 *
	 * @param inboundPortURI	URI du port entrant de l'aspirateur.
	 * @throws Exception		<i>to do</i>.
	 */
	protected void		initialise(String inboundPortURI) throws Exception
	{
		assert	inboundPortURI != null && !inboundPortURI.isEmpty() :
				new PreconditionException(
						"inboundPortURI != null && !inboundPortURI.isEmpty()");

		this.currentState = INITIAL_STATE;
		this.currentMode = INITIAL_MODE;
		this.currentMopState = INITIAL_MOP_STATE;
		// le réservoir est livré plein
		this.waterLevel = new Measure<Double>(WATER_TANK_CAPACITY.getData(),
											  LEQUID_UNIT);

		this.acip = new AspirateurClassiqueInboundPort(inboundPortURI, this);
		this.acip.publishPort();

		if (VERBOSE) {
			this.tracer.get().setTitle("Classic vacuum cleaner component");
			this.tracer.get().setRelativePosition(X_RELATIVE_POSITION,
												  Y_RELATIVE_POSITION);
			this.toggleTracing();
		}

		this.checkInvariants();
	}

	// -------------------------------------------------------------------------
	// Cycle de vie du composant
	// -------------------------------------------------------------------------

	/**
	 * dépublie le port entrant avant d'arrêter le composant. Il n'y a pas de
	 * {@code finalise()} : l'aspirateur n'a aucun port sortant à déconnecter.
	 *
	 * @see fr.sorbonne_u.components.AbstractComponent#shutdown()
	 */
	@Override
	public synchronized void	shutdown() throws ComponentShutdownException
	{
		try {
			this.acip.unpublishPort();
		} catch (Throwable e) {
			throw new ComponentShutdownException(e);
		}
		super.shutdown();
	}

	// -------------------------------------------------------------------------
	// Méthodes internes d'aide
	// -------------------------------------------------------------------------

	/** vérifie les invariants ; appelé à la fin de chaque modification.		*/
	protected void		checkInvariants()
	{
		assert	AspirateurClassique.implementationInvariants(this) :
				new ImplementationInvariantException(
						"AspirateurClassique.implementationInvariants(this)");
		assert	AspirateurClassique.invariants(this) :
				new InvariantException("AspirateurClassique.invariants(this)");
	}

	/** affiche un message si les traces sont actives.						*/
	protected void		trace(String message)
	{
		if (VERBOSE) {
			this.traceMessage(message);
		}
	}

	// -------------------------------------------------------------------------
	// Lectures de l'état
	// -------------------------------------------------------------------------

	/**
	 * @see equipements.uncontrolable.AspirateurClassiqueImplementationI#getState()
	 */
	@Override
	public AspirateurClassiqueState	getState()
	{
		return this.currentState;
	}

	/**
	 * @see equipements.uncontrolable.AspirateurClassiqueImplementationI#getMode()
	 */
	@Override
	public AspirateurClassiqueMode	getMode()
	{
		return this.currentMode;
	}

	/**
	 * @see equipements.uncontrolable.AspirateurClassiqueImplementationI#getMopState()
	 */
	@Override
	public AspirateurClassiqueState		getMopState()
	{
		return this.currentMopState;
	}

	/**
	 * bouchon de l'étape 1 : renvoie le niveau mémorisé, qui ne baisse pas
	 * pendant que la serpillière tourne ; à l'étape 3, ce sera le niveau
	 * calculé par le simulateur.
	 *
	 * @see equipements.uncontrolable.AspirateurClassiqueImplementationI#getWaterLevel()
	 */
	@Override
	public Measure<Double>		getWaterLevel()
	{
		return this.waterLevel;
	}

	// -------------------------------------------------------------------------
	// Actions de l'utilisateur
	// -------------------------------------------------------------------------

	/**
	 * @see equipements.uncontrolable.AspirateurClassiqueImplementationI#turnOn()
	 */
	@Override
	public void			turnOn()
	{
		this.trace("Vacuum cleaner is turned on.\n");

		assert	this.currentState == AspirateurClassiqueState.OFF :
				new PreconditionException("getState() == OFF");

		// On démarre toujours en aspiration faible, sans serpillière (c'est
		// déjà le cas à l'arrêt, par invariant)
		this.currentState = AspirateurClassiqueState.ON;
		this.currentMode = AspirateurClassiqueMode.LOW;
		this.currentMopState = AspirateurClassiqueState.MOP_OFF;

		this.checkInvariants();
	}

	/**
	 * @see equipements.uncontrolable.AspirateurClassiqueImplementationI#turnOff()
	 */
	@Override
	public void			turnOff()
	{
		this.trace("Vacuum cleaner is turned off.\n");

		assert	this.currentState == AspirateurClassiqueState.ON :
				new PreconditionException("getState() == ON");

		// Retour à l'état de repos : la serpillière s'arrête et l'aspiration
		// revient en mode faible
		this.currentState = AspirateurClassiqueState.OFF;
		this.currentMode = AspirateurClassiqueMode.LOW;
		this.currentMopState = AspirateurClassiqueState.MOP_OFF;

		this.checkInvariants();
	}

	/**
	 * @see equipements.uncontrolable.AspirateurClassiqueImplementationI#setHigh()
	 */
	@Override
	public void			setHigh()
	{
		this.trace("Vacuum cleaner is set high.\n");

		assert	this.currentState == AspirateurClassiqueState.ON :
				new PreconditionException("getState() == ON");
		assert	this.currentMode == AspirateurClassiqueMode.LOW :
				new PreconditionException("getMode() == LOW");

		this.currentMode = AspirateurClassiqueMode.HIGH;

		this.checkInvariants();
	}

	/**
	 * @see equipements.uncontrolable.AspirateurClassiqueImplementationI#setLow()
	 */
	@Override
	public void			setLow()
	{
		this.trace("Vacuum cleaner is set low.\n");

		assert	this.currentState == AspirateurClassiqueState.ON :
				new PreconditionException("getState() == ON");
		assert	this.currentMode == AspirateurClassiqueMode.HIGH :
				new PreconditionException("getMode() == HIGH");

		this.currentMode = AspirateurClassiqueMode.LOW;

		this.checkInvariants();
	}

	/**
	 * @see equipements.uncontrolable.AspirateurClassiqueImplementationI#activateMop()
	 */
	@Override
	public void			activateMop()
	{
		this.trace("Vacuum cleaner starts mopping.\n");

		assert	this.currentState == AspirateurClassiqueState.ON :
				new PreconditionException("getState() == ON");
		assert	this.currentMopState == AspirateurClassiqueState.MOP_OFF :
			new PreconditionException("currentMopState() == MOP_OFF");
		// pas de serpillière à sec
		assert	this.waterLevel.getData() > 0.0 :
				new PreconditionException("getWaterLevel().getData() > 0.0");

		// La serpillière est indépendante du mode d'aspiration
		this.currentMopState = AspirateurClassiqueState.MOP_ON;

		this.checkInvariants();
	}

	/**
	 * @see equipements.uncontrolable.AspirateurClassiqueImplementationI#deactivateMop()
	 */
	@Override
	public void			deactivateMop()
	{
		this.trace("Vacuum cleaner stops mopping.\n");

		assert	this.currentState == AspirateurClassiqueState.ON :
				new PreconditionException("getState() == ON");
		assert	this.currentMopState == AspirateurClassiqueState.MOP_ON :
			new PreconditionException("currentMopState() == MOP_ON");

		// La serpillière est indépendante du mode d'aspiration
		this.currentMopState = AspirateurClassiqueState.MOP_OFF;

		this.checkInvariants();
	}

	// -------------------------------------------------------------------------
	// Le réservoir d'eau de la serpillière
	// -------------------------------------------------------------------------

	/**
	 * @see equipements.uncontrolable.AspirateurClassiqueImplementationI#refillWater()
	 */
	@Override
	public void			refillWater()
	{
		this.trace("Vacuum cleaner water tank is refilled.\n");

		// on ne remplit pas le réservoir pendant le lavage
		assert	this.currentMopState == AspirateurClassiqueState.MOP_OFF :
				new PreconditionException("getMopState() == MOP_OFF");

		this.waterLevel = new Measure<Double>(WATER_TANK_CAPACITY.getData(),
											  LEQUID_UNIT);

		this.checkInvariants();
	}

	/**
	 * @see equipements.uncontrolable.AspirateurClassiqueImplementationI#emptyWaterTank()
	 */
	@Override
	public void			emptyWaterTank()
	{
		this.trace("Vacuum cleaner water tank is emptied.\n");

		// on ne vide pas le réservoir pendant le lavage
		assert	this.currentMopState == AspirateurClassiqueState.MOP_OFF :
				new PreconditionException("getMopState() == MOP_OFF");

		this.waterLevel = new Measure<Double>(0.0, LEQUID_UNIT);

		this.checkInvariants();
	}

	/**
	 * appelée par le simulateur à l'étape 3, quand son modèle du réservoir
	 * arrive à 0 : la serpillière s'arrête. Ce n'est pas une action de
	 * l'utilisateur, elle n'est donc pas offerte dans
	 * {@code AspirateurClassiqueUserCI}.
	 *
	 * @see equipements.uncontrolable.AspirateurClassiqueImplementationI#waterTankEmpty()
	 */
	@Override
	public void			waterTankEmpty()
	{
		this.trace("Vacuum cleaner water tank has run dry.\n");

		this.waterLevel = new Measure<Double>(0.0, LEQUID_UNIT);
		this.currentMopState = AspirateurClassiqueState.MOP_OFF;

		this.checkInvariants();
	}
}
