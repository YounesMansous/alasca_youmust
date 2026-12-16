package equipements.hem;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

import equipements.variable.Refrigerateur;
import equipements.variable.RefrigerateurTester;
import fr.sorbonne_u.components.AbstractComponent;
import fr.sorbonne_u.components.annotations.OfferedInterfaces;
import fr.sorbonne_u.components.annotations.RequiredInterfaces;
import fr.sorbonne_u.components.exceptions.BCMException;
import fr.sorbonne_u.components.exceptions.BCMRuntimeException;
import fr.sorbonne_u.components.exceptions.ComponentShutdownException;
import fr.sorbonne_u.components.exceptions.ComponentStartException;
import fr.sorbonne_u.components.hem2026.bases.AdjustableCI;
import fr.sorbonne_u.components.hem2026.bases.RegistrationCI;
import equipements.CVMIntegrationTest;
import equipements.hem.connections.HotteConnector;
import equipements.hem.connections.RefrigerateurConnector;
import equipements.hem.connections.RegistrationInboundPort;
import equipements.modulable.MachineCafeAutomatique;
import equipements.modulable.MachineCafeAutomatiqueUnitTester;
import equipements.simple.Hotte;
import equipements.simple.HotteTester;
import javassistgen.ConnectorGenerator;
import utils.ControlAdapterParser;
import utils.ControlAdapterParser.ControlAdapterDescriptor;
import fr.sorbonne_u.components.hem2026e1.equipments.batteries.Batteries;
import fr.sorbonne_u.components.hem2026e1.equipments.batteries.BatteriesCI;
import fr.sorbonne_u.components.hem2026e1.equipments.batteries.BatteriesUnitTester;
import fr.sorbonne_u.components.hem2026e1.equipments.batteries.connections.BatteriesConnector;
import fr.sorbonne_u.components.hem2026e1.equipments.batteries.connections.BatteriesOutboundPort;
import fr.sorbonne_u.components.hem2026e1.equipments.generator.Generator;
import fr.sorbonne_u.components.hem2026e1.equipments.generator.GeneratorCI;
import fr.sorbonne_u.components.hem2026e1.equipments.generator.GeneratorUnitTester;
import fr.sorbonne_u.components.hem2026e1.equipments.generator.connections.GeneratorConnector;
import fr.sorbonne_u.components.hem2026e1.equipments.generator.connections.GeneratorOutboundPort;
import fr.sorbonne_u.components.hem2026e1.equipments.hem.AdjustableOutboundPort;
import fr.sorbonne_u.components.hem2026e1.equipments.meter.ElectricMeter;
import fr.sorbonne_u.components.hem2026e1.equipments.meter.ElectricMeterCI;
import fr.sorbonne_u.components.hem2026e1.equipments.meter.ElectricMeterUnitTester;
import fr.sorbonne_u.components.hem2026e1.equipments.meter.connections.ElectricMeterConnector;
import fr.sorbonne_u.components.hem2026e1.equipments.meter.connections.ElectricMeterOutboundPort;
import fr.sorbonne_u.components.hem2026e1.equipments.solar_panel.SolarPanel;
import fr.sorbonne_u.components.hem2026e1.equipments.solar_panel.SolarPanelCI;
import fr.sorbonne_u.components.hem2026e1.equipments.solar_panel.SolarPanelUnitTester;
import fr.sorbonne_u.components.hem2026e1.equipments.solar_panel.connections.SolarPanelConnector;
import fr.sorbonne_u.components.hem2026e1.equipments.solar_panel.connections.SolarPanelOutboundPort;
import fr.sorbonne_u.components.hem2026e1.equipments.weather_station.WeatherStation;
import fr.sorbonne_u.components.hem2026e1.equipments.weather_station.WeatherStationCI;
import fr.sorbonne_u.components.hem2026e1.equipments.weather_station.WeatherStationUnitTester;
import fr.sorbonne_u.components.hem2026e1.equipments.weather_station.connections.WeatherStationConnector;
import fr.sorbonne_u.components.hem2026e1.equipments.weather_station.connections.WeatherStationOutboundPort;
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

@RequiredInterfaces(required = {ClocksServerCI.class,
		AdjustableCI.class,
		ElectricMeterCI.class,
		BatteriesCI.class,
		SolarPanelCI.class,
		GeneratorCI.class,
		WeatherStationCI.class})
@OfferedInterfaces(offered = {RegistrationCI.class})
public class HEM
extends		AbstractComponent{

	/** URI du port entrant par lequel les appareils s'enregistrent. */
	public static final String				REGISTRATION_INBOUND_PORT_URI =
												"HEM-REGISTRATION-INBOUND-PORT-URI";

	public static boolean					VERBOSE = false;

	public static boolean					DEBUG = false;

	public static int						X_RELATIVE_POSITION = 0;

	public static int						Y_RELATIVE_POSITION = 0;

	protected final ElectricMeterOutboundPort		meterop;

	protected final BatteriesOutboundPort			batteriesop;

	protected final SolarPanelOutboundPort		solarPanelop;

	protected final GeneratorOutboundPort			generatorop;

	protected final WeatherStationOutboundPort	weatherStationOp;
	
	protected boolean						isPreFirstStep;

	protected AdjustableOutboundPort		hotteop;

	protected AdjustableOutboundPort		refrigerateurop;

	/** port entrant du service d'enregistrement des appareils. */
	protected RegistrationInboundPort		registrationIp;

	/**
	 * les appareils enregistrés, par uid : pour chacun, le port sortant qui
	 * permet de le piloter, connecté avec le connecteur généré à partir de
	 * son descripteur XML. Les enregistrements arrivent sur le thread standard
	 * du HEM et les tests le lisent sur son thread planifiable, d'où une table
	 * concurrente.
	 */
	protected final Map<String,AdjustableOutboundPort>	registeredEquipments =
								new ConcurrentHashMap<String,AdjustableOutboundPort>();

	protected static int					NUMBER_OF_STANDARD_THREADS = 1;

	protected static int					NUMBER_OF_SCHEDULABLE_THREADS = 1;

	protected boolean						performTest;

	protected AcceleratedClock				ac;
	
	public static boolean	staticImplementationInvariants()
	{
		boolean ret = true;
		ret &= AssertionChecking.checkStaticImplementationInvariant(
				NUMBER_OF_STANDARD_THREADS >= 0,
				HEM.class,
				"NUMBER_OF_STANDARD_THREADS >= 0");
		ret &= AssertionChecking.checkStaticImplementationInvariant(
				NUMBER_OF_SCHEDULABLE_THREADS >= 0,
				HEM.class,
				"NUMBER_OF_SCHEDULABLE_THREADS");
		return ret;
	}

	protected static boolean	implementationInvariants(HEM hem)
	{
		assert	hem != null : new PreconditionException("hem != null");

		boolean ret = true;
		ret &= staticImplementationInvariants();
		return ret;
	}

	public static boolean	staticInvariants()
	{
		boolean ret = true;
		ret &= AssertionChecking.checkStaticInvariant(
				X_RELATIVE_POSITION >= 0,
				HEM.class,
				"X_RELATIVE_POSITION >= 0");
		ret &= AssertionChecking.checkStaticInvariant(
				Y_RELATIVE_POSITION >= 0,
				HEM.class,
				"Y_RELATIVE_POSITION >= 0");
		return ret;
	}
	
	protected static boolean	invariants(HEM hem)
	{
		assert	hem != null : new PreconditionException("hem != null");

		boolean ret = true;
		ret &= staticInvariants();
		return ret;
	}
	
	protected 			HEM() throws Exception
	{
		// by default, perform the tests planned in the method execute.
		this(true);
	}
	
	protected 			HEM(boolean performTest) throws Exception
	{
		// 1 standard thread to execute the method execute and 1 schedulable
		// thread that is used to perform the tests
		super(NUMBER_OF_STANDARD_THREADS, NUMBER_OF_SCHEDULABLE_THREADS);

		this.performTest = performTest;

		// by default, consider this execution as one in the pre-first step
		// and manage the hotte in a customised way.
		this.isPreFirstStep = true;

		this.meterop = new ElectricMeterOutboundPort(this);
		this.meterop.publishPort();
		this.batteriesop = new BatteriesOutboundPort(this);
		this.batteriesop.publishPort();
		this.solarPanelop = new SolarPanelOutboundPort(this);
		this.solarPanelop.publishPort();
		this.generatorop = new GeneratorOutboundPort(this);
		this.generatorop.publishPort();
		this.weatherStationOp = new WeatherStationOutboundPort(this);
		this.weatherStationOp.publishPort();

		// Le service d'enregistrement est publié dès la création, pour que
		// les appareils puissent se connecter au HEM dans leur start()
		this.registrationIp =
				new RegistrationInboundPort(REGISTRATION_INBOUND_PORT_URI, this);
		this.registrationIp.publishPort();

		if (VERBOSE) {
			this.tracer.get().setTitle("Home Energy Manager component");
			this.tracer.get().setRelativePosition(X_RELATIVE_POSITION,
												  Y_RELATIVE_POSITION);
			this.toggleTracing();
		}

		assert	HEM.implementationInvariants(this) :
				new ImplementationInvariantException(
						"HEM.implementationInvariants(this)");
		assert	HEM.invariants(this) :
				new InvariantException("HEM.invariants(this)");
	}
	
	@Override
	public synchronized void	start() throws ComponentStartException
	{
		super.start();

		try {
			this.doPortConnection(
					this.meterop.getPortURI(),
					ElectricMeter.ELECTRIC_METER_INBOUND_PORT_URI,
					ElectricMeterConnector.class.getCanonicalName());
			this.doPortConnection(
					batteriesop.getPortURI(),
					Batteries.STANDARD_INBOUND_PORT_URI,
					BatteriesConnector.class.getCanonicalName());
			this.doPortConnection(
					this.solarPanelop.getPortURI(),
					SolarPanel.STANDARD_INBOUND_PORT_URI,
					SolarPanelConnector.class.getCanonicalName());
			this.doPortConnection(
					this.generatorop.getPortURI(),
					Generator.STANDARD_INBOUND_PORT_URI,
					GeneratorConnector.class.getCanonicalName());
			this.doPortConnection(
					this.weatherStationOp.getPortURI(),
					WeatherStation.STANDARD_INBOUND_PORT_URI,
					WeatherStationConnector.class.getCanonicalName());

			if (this.isPreFirstStep) {
				// in this case, connect using the statically customised
				// hotte connector and keep a specific outbound port to
				// call the hotte.
				this.hotteop = new AdjustableOutboundPort(this);
				this.hotteop.publishPort();
				this.doPortConnection(
						this.hotteop.getPortURI(),
						Hotte.EXTERNAL_CONTROL_INBOUND_PORT_URI,
						HotteConnector.class.getCanonicalName());
				
				this.refrigerateurop = new AdjustableOutboundPort(this);
				this.refrigerateurop.publishPort();
				this.doPortConnection(
						this.refrigerateurop.getPortURI(),
						Refrigerateur.EXTERNAL_CONTROL_INBOUND_PORT_URI,
						RefrigerateurConnector.class.getCanonicalName());
				// la machine à café n'est plus connectée ici : elle
				// s'enregistre elle-même (voir register)
			}
		} catch (Throwable e) {
			throw new ComponentStartException(e) ;
		}
	}

	@Override
	public synchronized void	execute() throws Exception
	{
		// First, get the clock and wait until the start time that it specifies.
		this.ac = null;
		ClocksServerOutboundPort clocksServerOutboundPort =
											new ClocksServerOutboundPort(this);
		clocksServerOutboundPort.publishPort();
		this.doPortConnection(
					clocksServerOutboundPort.getPortURI(),
					ClocksServer.STANDARD_INBOUNDPORT_URI,
					ClocksServerConnector.class.getCanonicalName());
		this.traceMessage("HEM gets the clock.\n");
		this.ac = clocksServerOutboundPort.getClock(CVMIntegrationTest.CLOCK_URI);
		this.doPortDisconnection(clocksServerOutboundPort.getPortURI());
		clocksServerOutboundPort.unpublishPort();
		this.traceMessage("HEM waits until start time.\n");
		this.ac.waitUntilStart();
		this.traceMessage("HEM starts.\n");

		if (this.performTest) {
			this.logMessage("Electric meter tests start.");
			this.testMeter();
			this.logMessage("Electric meter tests end.");
			this.logMessage("Batteries tests start.");
			this.testBatteries();
			this.logMessage("Batteries tests end.");
			this.logMessage("Solar Panel tests start.");
			this.testSolarPanel();
			this.logMessage("Solar Panel tests end.");
			this.logMessage("Generator tests start.");
			this.testGenerator();
			this.logMessage("Generator tests end.");
			this.logMessage("WeatherStation tests start.");
			this.testWeatherStation();
			this.logMessage("WeatherStation tests end.");
			if (this.isPreFirstStep) {
				this.scheduleTestHotte();
				this.scheduleTestRefrigerateur();
			}
			// la machine à café s'enregistre dynamiquement : son test ne
			// dépend pas de isPreFirstStep
			this.scheduleTestMachineCafeAutomatique();
		}
	}

	// -------------------------------------------------------------------------
	// Service d'enregistrement (RegistrationCI)
	// -------------------------------------------------------------------------

	/**
	 * renvoie vrai si l'appareil d'uid {@code uid} est enregistré.
	 *
	 * <p><strong>Contract</strong></p>
	 *
	 * <pre>
	 * pre	{@code true}	// no precondition.
	 * post	{@code true}	// no postcondition.
	 * </pre>
	 *
	 * @param uid	identifiant unique de l'appareil.
	 * @return		vrai si l'appareil est enregistré.
	 */
	public boolean		registered(String uid)
	{
		return uid != null && !uid.isEmpty() &&
							this.registeredEquipments.containsKey(uid);
	}

	/**
	 * enregistre un appareil : génère avec Javassist le connecteur décrit par
	 * son descripteur XML, puis crée un port sortant {@code AdjustableCI} et
	 * le connecte au port de contrôle de l'appareil avec ce connecteur.
	 *
	 * <p>
	 * Cette méthode est exécutée sur le thread du HEM pendant que l'appareil
	 * attend la réponse : elle ne doit donc jamais appeler l'appareil, sinon
	 * les deux composants s'attendraient l'un l'autre.
	 * </p>
	 *
	 * <p><strong>Contract</strong></p>
	 *
	 * <pre>
	 * pre	{@code uid != null && !uid.isEmpty()}
	 * pre	{@code controlPortURI != null && !controlPortURI.isEmpty()}
	 * pre	{@code xmlControlAdapter == null || !xmlControlAdapter.isEmpty()}
	 * pre	{@code !registered(uid)}
	 * post	{@code !return || registered(uid)}
	 * </pre>
	 *
	 * @param uid				identifiant unique de l'appareil.
	 * @param controlPortURI	URI du port entrant de contrôle de l'appareil.
	 * @param xmlControlAdapter	descripteur XML du connecteur.
	 * @return					vrai si l'enregistrement a réussi.
	 * @throws Exception		<i>to do</i>.
	 */
	public boolean		register(
		String uid,
		String controlPortURI,
		String xmlControlAdapter
		) throws Exception
	{
		assert	uid != null && !uid.isEmpty() :
				new PreconditionException("uid != null && !uid.isEmpty()");
		assert	controlPortURI != null && !controlPortURI.isEmpty() :
				new PreconditionException(
						"controlPortURI != null && !controlPortURI.isEmpty()");
		assert	xmlControlAdapter == null || !xmlControlAdapter.isEmpty() :
				new PreconditionException(
						"xmlControlAdapter == null || !xmlControlAdapter.isEmpty()");
		assert	!this.registered(uid) :
				new PreconditionException("!registered(uid)");

		this.traceMessage("HEM registers the equipment " + uid + ".\n");

		// Sans descripteur, l'appareil devrait offrir AdjustableCI tel quel ;
		// aucun de nos appareils n'est dans ce cas
		if (xmlControlAdapter == null) {
			this.traceMessage("HEM refuses " + uid + ": no descriptor.\n");
			return false;
		}

		AdjustableOutboundPort port = null;
		try {
			ControlAdapterDescriptor d =
								ControlAdapterParser.parse(xmlControlAdapter);
			// le descripteur doit bien être celui de cet appareil
			if (!uid.equals(d.uid)) {
				this.traceMessage("HEM refuses " + uid + ": the descriptor is "
								  + "the one of " + d.uid + ".\n");
				return false;
			}
			Class<?> connectorClass = ConnectorGenerator.generate(d);
			port = new AdjustableOutboundPort(this);
			port.publishPort();
			this.doPortConnection(port.getPortURI(), controlPortURI,
								  connectorClass.getName());
		} catch (Exception e) {
			this.traceMessage("HEM failed to register " + uid + ": " + e
							  + "\n");
			if (port != null) {
				try {
					port.unpublishPort();
				} catch (Exception ignored) {
					// le port n'avait pas pu être publié
				}
			}
			return false;
		}

		this.registeredEquipments.put(uid, port);
		this.traceMessage("HEM has registered " + uid + ".\n");

		assert	this.registered(uid) :
				new fr.sorbonne_u.exceptions.PostconditionException(
														"registered(uid)");
		return true;
	}

	/**
	 * désenregistre un appareil : déconnecte et dépublie le port qui le
	 * pilotait.
	 *
	 * <p><strong>Contract</strong></p>
	 *
	 * <pre>
	 * pre	{@code uid != null && !uid.isEmpty()}
	 * pre	{@code registered(uid)}
	 * post	{@code !registered(uid)}
	 * </pre>
	 *
	 * @param uid			identifiant unique de l'appareil.
	 * @throws Exception	<i>to do</i>.
	 */
	public void			unregister(String uid) throws Exception
	{
		assert	uid != null && !uid.isEmpty() :
				new PreconditionException("uid != null && !uid.isEmpty()");
		assert	this.registered(uid) :
				new PreconditionException("registered(uid)");

		AdjustableOutboundPort port = this.registeredEquipments.remove(uid);
		this.doPortDisconnection(port.getPortURI());
		port.unpublishPort();
		this.traceMessage("HEM has unregistered " + uid + ".\n");

		assert	!this.registered(uid) :
				new fr.sorbonne_u.exceptions.PostconditionException(
														"!registered(uid)");
	}
	
	/**
	 * planifie les tests de la machine à café par le HEM. Le tester de la
	 * machine lance un café à {@code SWITCH_ON_DELAY} et le fait aller
	 * jusqu'au maintien au chaud (READY_HOT), puis l'éteint à
	 * {@code SWITCH_OFF_DELAY} : les tests ont lieu au milieu, quand la
	 * machine est en READY_HOT, la phase où le HEM peut moduler, suspendre et
	 * reprendre.
	 *
	 * <p><strong>Contract</strong></p>
	 *
	 * <pre>
	 * pre	{@code ac != null}
	 * post	{@code true}	// no postcondition.
	 * </pre>
	 */
	protected void		scheduleTestMachineCafeAutomatique()
	{
		Instant machineCafeTestStart =
				this.ac.getStartInstant().plusSeconds(
							(MachineCafeAutomatiqueUnitTester.SWITCH_ON_DELAY +
							 MachineCafeAutomatiqueUnitTester.SWITCH_OFF_DELAY)/2);
		this.traceMessage("HEM schedules the coffee machine test.\n");
		long delay = this.ac.nanoDelayUntilInstant(machineCafeTestStart);

		this.scheduleTaskOnComponent(
				new AbstractComponent.AbstractTask() {
					@Override
					public void run() {
						try {
							testMachineCafeAutomatique();
						} catch (Throwable e) {
							throw new BCMRuntimeException(e) ;
						}
					}
				}, delay, TimeUnit.NANOSECONDS);
	}

	/**
	 * exécute une action qui doit être refusée par une exception de
	 * précondition, et renvoie vrai si elle l'a bien été. Les traces de BCM
	 * sont coupées pendant l'appel, car l'exception est voulue.
	 */
	protected boolean	isRejected(Callable<?> action)
	{
		boolean old = BCMException.VERBOSE;
		try {
			BCMException.VERBOSE = false;
			action.call();
			return false;
		} catch (Throwable e) {
			return true;
		} finally {
			BCMException.VERBOSE = old;
		}
	}

	/**
	 * teste le pilotage de la machine à café par le HEM, à travers
	 * {@code AdjustableCI} : enregistrement, modes, suspension, urgence et
	 * reprise.
	 *
	 * <p>
	 * Au moment du test, le tester de la machine a lancé un expresso : la
	 * machine s'est enregistrée en démarrant, a servi le café et maintient
	 * l'eau au chaud (READY_HOT), une phase où le HEM peut moduler et
	 * suspendre. Le HEM pilote la machine par le port créé à son
	 * enregistrement, connecté avec le connecteur généré par Javassist.
	 * </p>
	 *
	 * <p><strong>Contract</strong></p>
	 *
	 * <pre>
	 * pre	{@code true}	// no precondition.
	 * post	{@code true}	// no postcondition.
	 * </pre>
	 *
	 * @throws Exception	<i>to do</i>.
	 */
	protected void		testMachineCafeAutomatique() throws Exception
	{
		this.logMessage("Coffee machine tests start.");
		TestsStatistics statistics = new TestsStatistics();
		final AdjustableOutboundPort mcaop =
				this.registeredEquipments.get(MachineCafeAutomatique.UID);

		this.logMessage("Feature: la machine à café s'enregistre auprès du HEM");
		this.logMessage("  Scenario: la machine s'est enregistrée en démarrant");
		this.logMessage("    Given l'utilisateur a lancé un café");
		this.logMessage("    When le HEM vérifie si la machine est enregistrée");
		this.logMessage("    Then elle l'est, et le HEM a un port pour la piloter");
		if (!this.registered(MachineCafeAutomatique.UID) || mcaop == null) {
			this.logMessage("     but it was not!");
			statistics.incorrectResult();
		}
		statistics.updateStatistics();

		if (mcaop == null) {
			// sans enregistrement, aucun autre scénario n'est possible
			statistics.statisticsReport(this);
			this.logMessage("Coffee machine tests end.");
			return;
		}

		try {
			final int maxMode = mcaop.maxMode();

			this.logMessage("Feature: le HEM règle la puissance de la machine par des modes");

			this.logMessage("  Scenario: connaître le nombre de modes");
			this.logMessage("    Given la machine maintient l'eau au chaud");
			this.logMessage("    When le HEM demande le nombre de modes");
			this.logMessage("    Then il y en a 3");
			if (maxMode != 3) {
				this.logMessage("     but was: " + maxMode);
				statistics.incorrectResult();
			}
			statistics.updateStatistics();

			this.logMessage("  Scenario: le mode de départ est la pleine puissance");
			this.logMessage("    Given la machine vient de s'enregistrer");
			this.logMessage("    When le HEM demande le mode courant");
			this.logMessage("    Then c'est le mode maximal");
			int mode = mcaop.currentMode();
			if (mode != maxMode) {
				this.logMessage("     but was: " + mode);
				statistics.incorrectResult();
			}
			statistics.updateStatistics();

			this.logMessage("  Scenario: connaître la consommation de chaque mode");
			this.logMessage("    Given la machine maintient l'eau au chaud");
			this.logMessage("    When le HEM demande la consommation des modes 1, 2 et 3");
			this.logMessage("    Then elles valent 500 W, 1000 W et 1500 W");
			for (int k = 1 ; k <= maxMode ; k++) {
				double expected = k * MachineCafeAutomatique.MAX_POWER_LEVEL.getData()
									/ maxMode;
				double c = mcaop.getModeConsumption(k);
				if (Math.abs(c - expected) > 1e-9) {
					this.logMessage("     but mode " + k + " was: " + c);
					statistics.incorrectResult();
				}
			}
			statistics.updateStatistics();

			this.logMessage("  Scenario: descendre d'un mode");
			this.logMessage("    Given la machine est au mode 3");
			mode = mcaop.currentMode();
			if (mode != 3) {
				this.logMessage("     but was: " + mode);
				statistics.failedCondition();
			}
			this.logMessage("    When le HEM descend d'un mode");
			boolean b = mcaop.downMode();
			this.logMessage("    Then la machine accepte");
			if (!b) {
				this.logMessage("     but downMode() returned false");
				statistics.incorrectResult();
			}
			this.logMessage("    And la machine est au mode 2");
			mode = mcaop.currentMode();
			if (mode != 2) {
				this.logMessage("     but was: " + mode);
				statistics.incorrectResult();
			}
			statistics.updateStatistics();

			this.logMessage("  Scenario: choisir directement le mode le plus bas");
			this.logMessage("    Given la machine est au mode 2");
			this.logMessage("    When le HEM choisit le mode 1");
			b = mcaop.setMode(1);
			this.logMessage("    Then la machine accepte");
			if (!b) {
				this.logMessage("     but setMode(1) returned false");
				statistics.incorrectResult();
			}
			this.logMessage("    And la machine est au mode 1");
			mode = mcaop.currentMode();
			if (mode != 1) {
				this.logMessage("     but was: " + mode);
				statistics.incorrectResult();
			}
			statistics.updateStatistics();

			this.logMessage("  Scenario: monter d'un mode");
			this.logMessage("    Given la machine est au mode 1");
			this.logMessage("    When le HEM monte d'un mode");
			b = mcaop.upMode();
			this.logMessage("    Then la machine accepte");
			if (!b) {
				this.logMessage("     but upMode() returned false");
				statistics.incorrectResult();
			}
			this.logMessage("    And la machine est au mode 2");
			mode = mcaop.currentMode();
			if (mode != 2) {
				this.logMessage("     but was: " + mode);
				statistics.incorrectResult();
			}
			// remise à la pleine puissance pour la suite
			mcaop.setMode(maxMode);
			statistics.updateStatistics();

			this.logMessage("Feature: le HEM peut couper le maintien au chaud");

			this.logMessage("  Scenario: la machine n'est pas suspendue au départ");
			this.logMessage("    Given la machine maintient l'eau au chaud");
			this.logMessage("    When le HEM demande si elle est suspendue");
			this.logMessage("    Then elle ne l'est pas");
			if (mcaop.suspended()) {
				this.logMessage("     but it was!");
				statistics.incorrectResult();
			}
			statistics.updateStatistics();

			this.logMessage("  Scenario: suspendre le maintien au chaud");
			this.logMessage("    Given la machine maintient l'eau au chaud");
			this.logMessage("    And elle n'est pas suspendue");
			if (mcaop.suspended()) {
				this.logMessage("     but it was!");
				statistics.failedCondition();
			}
			this.logMessage("    When le HEM suspend la machine");
			b = mcaop.suspend();
			this.logMessage("    Then la machine accepte, car le maintien au chaud est suspendable");
			if (!b) {
				this.logMessage("     but suspend() returned false");
				statistics.incorrectResult();
			}
			this.logMessage("    And la machine est suspendue");
			if (!mcaop.suspended()) {
				this.logMessage("     but it was not!");
				statistics.incorrectResult();
			}
			statistics.updateStatistics();

			this.logMessage("  Scenario: changer de mode pendant une suspension");
			this.logMessage("    Given la machine est suspendue");
			if (!mcaop.suspended()) {
				this.logMessage("     but it was not!");
				statistics.failedCondition();
			}
			this.logMessage("    When le HEM choisit le mode 1");
			this.logMessage("    Then l'appel est refusé par une exception de précondition");
			if (!this.isRejected(() -> mcaop.setMode(1))) {
				this.logMessage("     but it was not!");
				statistics.incorrectResult();
			}
			statistics.updateStatistics();

			this.logMessage("  Scenario: demander le mode pendant une suspension");
			this.logMessage("    Given la machine est suspendue");
			if (!mcaop.suspended()) {
				this.logMessage("     but it was not!");
				statistics.failedCondition();
			}
			this.logMessage("    When le HEM demande le mode courant");
			this.logMessage("    Then l'appel est refusé par une exception de précondition");
			if (!this.isRejected(() -> mcaop.currentMode())) {
				this.logMessage("     but it was not!");
				statistics.incorrectResult();
			}
			statistics.updateStatistics();

			this.logMessage("  Scenario: l'urgence d'une machine dont l'eau est chaude");
			this.logMessage("    Given la machine est suspendue juste après avoir servi un café");
			if (!mcaop.suspended()) {
				this.logMessage("     but it was not!");
				statistics.failedCondition();
			}
			this.logMessage("    When le HEM demande l'urgence de la reprise");
			double emergency = mcaop.emergency();
			this.logMessage("    Then elle est entre 0 et 1");
			if (emergency < 0.0 || emergency > 1.0) {
				this.logMessage("     but was: " + emergency);
				statistics.incorrectResult();
			}
			this.logMessage("    And elle est nulle, car l'eau est encore à sa température cible");
			if (emergency != 0.0) {
				this.logMessage("     but was: " + emergency);
				statistics.incorrectResult();
			}
			statistics.updateStatistics();

			this.logMessage("  Scenario: reprendre après une suspension");
			this.logMessage("    Given la machine est suspendue");
			if (!mcaop.suspended()) {
				this.logMessage("     but it was not!");
				statistics.failedCondition();
			}
			this.logMessage("    When le HEM reprend la machine");
			b = mcaop.resume();
			this.logMessage("    Then la machine accepte");
			if (!b) {
				this.logMessage("     but resume() returned false");
				statistics.incorrectResult();
			}
			this.logMessage("    And elle n'est plus suspendue");
			if (mcaop.suspended()) {
				this.logMessage("     but it was!");
				statistics.incorrectResult();
			}
			this.logMessage("    And elle est revenue au mode d'avant la suspension");
			mode = mcaop.currentMode();
			if (mode != maxMode) {
				this.logMessage("     but was: " + mode);
				statistics.incorrectResult();
			}
			statistics.updateStatistics();
		} catch (Throwable e) {
			this.logMessage("     but the exception " + e + " has been raised");
			statistics.incorrectResult();
			statistics.updateStatistics();
		}

		statistics.statisticsReport(this);
		this.logMessage("Coffee machine tests end.");
	}

	@Override
	public synchronized void	finalise() throws Exception
	{
		this.doPortDisconnection(this.meterop.getPortURI());
		this.doPortDisconnection(this.batteriesop.getPortURI());
		this.doPortDisconnection(this.solarPanelop.getPortURI());
		this.doPortDisconnection(this.generatorop.getPortURI());
		this.doPortDisconnection(this.weatherStationOp.getPortURI());
		if (this.isPreFirstStep) {
			this.doPortDisconnection(this.hotteop.getPortURI());
			this.doPortDisconnection(this.refrigerateurop.getPortURI());
		}
		// les appareils encore enregistrés à la fin de l'exécution
		for (AdjustableOutboundPort port : this.registeredEquipments.values()) {
			if (port.connected()) {
				this.doPortDisconnection(port.getPortURI());
			}
		}
		super.finalise();
	}
	
	@Override
	public synchronized void	shutdown() throws ComponentShutdownException
	{
		try {
			this.meterop.unpublishPort();
			this.batteriesop.unpublishPort();
			this.solarPanelop.unpublishPort();
			this.generatorop.unpublishPort();
			this.weatherStationOp.unpublishPort();
			if (this.isPreFirstStep) {
				this.hotteop.unpublishPort();
				this.refrigerateurop.unpublishPort();
			}
			for (AdjustableOutboundPort port :
										this.registeredEquipments.values()) {
				port.unpublishPort();
			}
			this.registeredEquipments.clear();
			this.registrationIp.unpublishPort();
		} catch (Throwable e) {
			throw new ComponentShutdownException(e) ;
		}
		super.shutdown();
	}

	protected void		testMeter() throws Exception
	{
		ElectricMeterUnitTester.runAllTests(this, this.meterop,
											new TestsStatistics());
	}
	
	protected void		testBatteries() throws Exception
	{
		BatteriesUnitTester.runAllTests(this, this.batteriesop,
										new TestsStatistics());
	}

	protected void		testSolarPanel() throws Exception
	{
		SolarPanelUnitTester.runAllTests(this, this.solarPanelop,
										 new TestsStatistics());
	}
	
	protected void		testGenerator() throws Exception
	{
		GeneratorUnitTester.runAllTests(this, this.generatorop,
										 new TestsStatistics());
	}
	
	protected void		testWeatherStation()
	{
		TestsStatistics ts = new TestsStatistics();
		WeatherStationUnitTester.testCurrentInsideTemperature(
										this, this.weatherStationOp, ts);
		WeatherStationUnitTester.testCurrentOutsideTemperature(
										this, this.weatherStationOp, ts);
		ts.statisticsReport(this);
	}
	
	protected void		testHotte() throws Exception
	{
		this.logMessage("Hotte tests start.");
		TestsStatistics statistics = new TestsStatistics();
		try {
			this.logMessage("Feature: adjustable appliance mode management");
			this.logMessage("  Scenario: getting the max mode index");
			this.logMessage("    Given the hotte has just been turned on");
			this.logMessage("    When I call maxMode()");
			this.logMessage("    Then the result is its max mode index");
			final int maxMode = hotteop.maxMode();

			statistics.updateStatistics();

			this.logMessage("  Scenario: getting the current mode index");
			this.logMessage("    Given the hotte has just been turned on");
			this.logMessage("    When I call currentMode()");
			this.logMessage("    Then the current mode is 1");
			int result = hotteop.currentMode();
			if (result != 1) {
				this.logMessage("      but was: " + result);
				statistics.incorrectResult();
			}

			statistics.updateStatistics();

			this.logMessage("  Scenario: going up one mode index");
			this.logMessage("    Given the hotte is turned on");
			this.logMessage("    And the current mode index is 1");
			result = hotteop.currentMode();
			if (result != 1) {
				this.logMessage("      but was: " + result);
				statistics.failedCondition();
			}
			this.logMessage("    When I call upMode()");
			this.logMessage("    Then the method returns true");
			boolean bResult = hotteop.upMode();
			if (!bResult) {
				this.logMessage("      but was: " + bResult);
				statistics.incorrectResult();
			}
			this.logMessage("    And the current mode is 2");
			result = hotteop.currentMode();
			if (result != 2) {
				this.logMessage("      but was: " + result);
				statistics.incorrectResult();
			}

			statistics.updateStatistics();
			
			this.logMessage("  Scenario: going down one mode index");
			this.logMessage("    Given the hotte is turned on");
			this.logMessage("    And the current mode index is 2");
			result = hotteop.currentMode();
			if (result != 2) {
				this.logMessage("      but was: " + result);
				statistics.failedCondition();
			}
			this.logMessage("    When I call downMode()");
			this.logMessage("    Then the method returns true");
			bResult = hotteop.downMode();
			if (!bResult) {
				this.logMessage("      but was: " + bResult);
				statistics.incorrectResult();
			}
			this.logMessage("    And the current mode is 1");
			result = hotteop.currentMode();
			if (result != 1) {
				this.logMessage("      but was: " + result);
				statistics.incorrectResult();
			}

			statistics.updateStatistics();

			this.logMessage("  Scenario: setting the mode index");
			this.logMessage("    Given the hotte is turned on");
			int index = maxMode;
			this.logMessage("    And the max mode index is legitimate");
			if (index > maxMode) {
				this.logMessage("      but was not!");
				statistics.failedCondition();
			}
			this.logMessage("    When I call setMode(maxMode)");
			this.logMessage("    Then the method returns true");
			bResult = hotteop.setMode(maxMode);
			if (!bResult) {
				this.logMessage("      but was: " + bResult);
				statistics.incorrectResult();
			}
			this.logMessage("    And the current mode is max mode");
			result = hotteop.currentMode();
			if (result != maxMode) {
				this.logMessage("      but was: " + result);
				statistics.incorrectResult();
			}

			statistics.updateStatistics();

			this.logMessage("Feature: Getting the power consumption given a mode");
			this.logMessage("  Scenario: getting the power consumption of the maximum mode");
			this.logMessage("    Given the hotte is turned on");
			this.logMessage("    When I get the power consumption of the maximum mode");
			double dResult = hotteop.getModeConsumption(maxMode);
			if (dResult != Hotte.BOOST_POWER.getData()) {
				this.logMessage("      but was: " + dResult);
				statistics.incorrectResult();
			}
			this.logMessage("    Then the result is the maximum power consumption of the hotte");

			statistics.updateStatistics();

			this.logMessage("Feature: suspending and resuming");
			this.logMessage("  Scenario: checking if suspended when not");
			this.logMessage("    Given the hotte is turned on");
			this.logMessage("    And it has not been suspended yet");
			this.logMessage("    When I check if suspended");
			bResult = hotteop.suspended();
			this.logMessage("    Then it is not");
			if (bResult) {
				this.logMessage("      but it was!");
				statistics.incorrectResult();
			}

			statistics.updateStatistics();

			this.logMessage("  Scenario: suspending");
			this.logMessage("    Given the hotte is turned on");
			this.logMessage("    And it is not suspended");
			bResult = hotteop.suspended();
			if (bResult) {
				this.logMessage("      but it was!");
				statistics.failedCondition();;
			}
			this.logMessage("    When I call suspend()");
			bResult = hotteop.suspend();
			this.logMessage("    Then the method returns true");
			if (!bResult) {
				this.logMessage("      but was: " + bResult);
				statistics.incorrectResult();
			}
			this.logMessage("    And the hotte is suspended");
			bResult = hotteop.suspended();
			if (!bResult) {
				this.logMessage("      but it was not!");
				statistics.incorrectResult();
			}

			statistics.updateStatistics();

			this.logMessage("  Scenario: going down one mode index when suspended");
			this.logMessage("    Given the hotte is turned on");
			this.logMessage("    And the hotte is suspended");
			bResult = hotteop.suspended();
			if (!bResult) {
				this.logMessage("      but it was not!");
				statistics.failedCondition();;
			}
			this.logMessage("    When I call downMode()");
			this.logMessage("    Then a precondition exception is thrown");
			boolean old = BCMException.VERBOSE;
			try {
				BCMException.VERBOSE = false;
				hotteop.downMode();
				this.logMessage("      but it was not!");
				statistics.incorrectResult();
			} catch (Throwable e) {
			} finally {
				BCMException.VERBOSE = old;
			}

			statistics.updateStatistics();

			this.logMessage("  Scenario: going up one mode index when suspended");
			this.logMessage("    Given the hotte is turned on");
			this.logMessage("    And the hotte is suspended");
			bResult = hotteop.suspended();
			if (!bResult) {
				this.logMessage("      but it was not!");
				statistics.failedCondition();;
			}
			this.logMessage("    When I call upMode()");
			this.logMessage("    Then a precondition exception is thrown");
			old = BCMException.VERBOSE;
			try {
				BCMException.VERBOSE = false;
				hotteop.upMode();
				this.logMessage("      but it was not!");
				statistics.incorrectResult();
			} catch (Throwable e) {
			} finally {
				BCMException.VERBOSE = old;
			}

			statistics.updateStatistics();

			this.logMessage("  Scenario: setting the mode when suspended");
			this.logMessage("    Given the hotte is turned on");
			this.logMessage("    And the hotte is suspended");
			bResult = hotteop.suspended();
			if (!bResult) {
				this.logMessage("      but it was not!");
				statistics.failedCondition();;
			}
			this.logMessage("    And the mode index 1 is legitimate");
			if (1 > maxMode) {
				this.logMessage("      but was not!");
				statistics.failedCondition();
			}
			this.logMessage("    When I call setMode(1)");
			this.logMessage("    Then a precondition exception is thrown");
			old = BCMException.VERBOSE;
			try {
				BCMException.VERBOSE = false;
				hotteop.setMode(1);
				this.logMessage("      but it was not!");
				statistics.incorrectResult();
			} catch (Throwable e) {
			} finally {
				BCMException.VERBOSE = old;
			}

			statistics.updateStatistics();

			this.logMessage("  Scenario: getting the current mode when suspended");
			this.logMessage("    Given the hotte is turned on");
			this.logMessage("    And the hotte is suspended");
			bResult = hotteop.suspended();
			if (!bResult) {
				this.logMessage("      but it was not!");
				statistics.failedCondition();;
			}
			this.logMessage("    When I get the current mode");
			this.logMessage("    Then a precondition exception is thrown");
			old = BCMException.VERBOSE;
			try {
				BCMException.VERBOSE = false;
				hotteop.currentMode();
				this.logMessage("      but it was not!");
				statistics.incorrectResult();
			} catch (Throwable e) {
			} finally {
				BCMException.VERBOSE = old;
			}

			statistics.updateStatistics();

			this.logMessage("  Scenario: checking the emergency");
			this.logMessage("    Given the hotte is turned on");
			this.logMessage("    And it has just been suspended");
			bResult = hotteop.suspended();
			if (!bResult) {
				this.logMessage("      but it was not!");
				statistics.failedCondition();;
			}
			this.logMessage("    When I call emergency()");
			dResult = hotteop.emergency();
			this.logMessage("    Then the emergency is between 0.0 and 1.0");
			if (dResult < 0.0 || dResult > 1.0) {
				this.logMessage("      but was: " + dResult);
				statistics.incorrectResult();
			}

			statistics.updateStatistics();

			this.logMessage("  Scenario: resuming");
			this.logMessage("    Given the hotte is turned on");
			this.logMessage("    And it is suspended");
			bResult = hotteop.suspended();
			if (!bResult) {
				this.logMessage("      but it was not!");
				statistics.failedCondition();;
			}
			this.logMessage("    When I call resume()");
			bResult = hotteop.resume();
			this.logMessage("    Then the method returns true");
			if (!bResult) {
				this.logMessage("      but was: " + bResult);
				statistics.incorrectResult();
			}
			this.logMessage("    And the hotte is not suspended");
			bResult = hotteop.suspended();
			if (bResult) {
				this.logMessage("      but it was!");
				statistics.incorrectResult();
			}
		} catch (Throwable e) {
			e.printStackTrace();
		}

		statistics.updateStatistics();
		statistics.statisticsReport(this);

		this.logMessage("hotte tests end.");
	}

	protected void		scheduleTestHotte()
	{
		// Test for the hotte
		Instant hotteTestStart =
				this.ac.getStartInstant().plusSeconds(
							(HotteTester.SWITCH_ON_DELAY +
									HotteTester.SWITCH_OFF_DELAY)/2);
		this.traceMessage("HEM schedules the hotte test.\n");
		long delay = this.ac.nanoDelayUntilInstant(hotteTestStart);

		// schedule the switch on hotte in one second
		this.scheduleTaskOnComponent(
				new AbstractComponent.AbstractTask() {
					@Override
					public void run() {
						try {
							testHotte();
						} catch (Throwable e) {
							throw new BCMRuntimeException(e) ;
						}
					}
				}, delay, TimeUnit.NANOSECONDS);
	}
	
	protected void		testRefrigerateur() throws Exception
	{
		this.logMessage("Refrigerateur tests start.");
		TestsStatistics statistics = new TestsStatistics();
		try {
			this.logMessage("Feature: adjustable appliance mode management");
			this.logMessage("  Scenario: getting the max mode index");
			this.logMessage("    Given the Refrigerateur has just been switched on");
			this.logMessage("    When I call maxMode()");
			this.logMessage("    Then the result is its max mode index");
			final int maxMode = refrigerateurop.maxMode();

			statistics.updateStatistics();

			this.logMessage("  Scenario: getting the current mode index");
			this.logMessage("    Given the refrigerateur has just been switched on");
			this.logMessage("    When I call currentMode()");
			this.logMessage("    Then the current mode is 2");
			int result = refrigerateurop.currentMode();
			if (result != 2) {
				this.logMessage("      but was: " + result);
				statistics.incorrectResult();
			}

			statistics.updateStatistics();

			this.logMessage("  Scenario: going up one mode index");
			this.logMessage("    Given the refrigerateur is switched on");
			this.logMessage("    And the current mode index is 2");
			result = refrigerateurop.currentMode();
			if (result != 2) {
				this.logMessage("      but was: " + result);
				statistics.failedCondition();
			}
			this.logMessage("    When I call upMode()");
			this.logMessage("    Then the method returns true");
			boolean bResult = refrigerateurop.upMode();
			if (!bResult) {
				this.logMessage("      but was: " + bResult);
				statistics.incorrectResult();
			}
			this.logMessage("    And the current mode is 3");
			result = refrigerateurop.currentMode();
			if (result != 3) {
				this.logMessage("      but was: " + result);
				statistics.incorrectResult();
			}

			statistics.updateStatistics();
			
			this.logMessage("  Scenario: going down one mode index");
			this.logMessage("    Given the refrigerateur is switched on");
			this.logMessage("    And the current mode index is 3");
			result = refrigerateurop.currentMode();
			if (result != 3) {
				this.logMessage("      but was: " + result);
				statistics.failedCondition();
			}
			this.logMessage("    When I call downMode()");
			this.logMessage("    Then the method returns true");
			bResult = refrigerateurop.downMode();
			if (!bResult) {
				this.logMessage("      but was: " + bResult);
				statistics.incorrectResult();
			}
			this.logMessage("    And the current mode is 2");
			result = refrigerateurop.currentMode();
			if (result != 2) {
				this.logMessage("      but was: " + result);
				statistics.incorrectResult();
			}

			statistics.updateStatistics();

			this.logMessage("  Scenario: setting the mode index");
			this.logMessage("    Given the refrigerateur is switched on");
			int index = maxMode;
			this.logMessage("    And the max mode index is legitimate");
			if (index > maxMode) {
				this.logMessage("      but was not!");
				statistics.failedCondition();
			}
			this.logMessage("    When I call setMode(maxMode)");
			this.logMessage("    Then the method returns true");
			bResult = refrigerateurop.setMode(maxMode);
			if (!bResult) {
				this.logMessage("      but was: " + bResult);
				statistics.incorrectResult();
			}
			this.logMessage("    And the current mode is max mode");
			result = refrigerateurop.currentMode();
			if (result != maxMode) {
				this.logMessage("      but was: " + result);
				statistics.incorrectResult();
			}

			statistics.updateStatistics();

			this.logMessage("Feature: Getting the power consumption given a mode");
			this.logMessage("  Scenario: getting the power consumption of the maximum mode");
			this.logMessage("    Given the refrigerateur is switched on");
			this.logMessage("    When I get the power consumption of the maximum mode");
			double dResult = refrigerateurop.getModeConsumption(maxMode);
			if (dResult != Refrigerateur.RAPIDE_POWER.getData()) {
				this.logMessage("      but was: " + dResult);
				statistics.incorrectResult();
			}
			this.logMessage("    Then the result is the maximum power consumption of the refrigerateur");

			statistics.updateStatistics();

			this.logMessage("Feature: suspending and resuming");
			this.logMessage("  Scenario: checking if suspended when not");
			this.logMessage("    Given the refrigerateur is switched on");
			this.logMessage("    And it has not been suspended yet");
			this.logMessage("    When I check if suspended");
			bResult = refrigerateurop.suspended();
			this.logMessage("    Then it is not");
			if (bResult) {
				this.logMessage("      but it was!");
				statistics.incorrectResult();
			}

			statistics.updateStatistics();

			this.logMessage("  Scenario: suspending");
			this.logMessage("    Given the refrigerateur is switched on");
			this.logMessage("    And it is not suspended");
			bResult = refrigerateurop.suspended();
			if (bResult) {
				this.logMessage("      but it was!");
				statistics.failedCondition();;
			}
			this.logMessage("    When I call suspend()");
			bResult = refrigerateurop.suspend();
			this.logMessage("    Then the method returns true");
			if (!bResult) {
				this.logMessage("      but was: " + bResult);
				statistics.incorrectResult();
			}
			this.logMessage("    And the refrigerateur is suspended");
			bResult = refrigerateurop.suspended();
			if (!bResult) {
				this.logMessage("      but it was not!");
				statistics.incorrectResult();
			}

			statistics.updateStatistics();

			this.logMessage("  Scenario: going down one mode index when suspended");
			this.logMessage("    Given the refrigerateur is switched on");
			this.logMessage("    And the refrigerateur is suspended");
			bResult = refrigerateurop.suspended();
			if (!bResult) {
				this.logMessage("      but it was not!");
				statistics.failedCondition();;
			}
			this.logMessage("    When I call downMode()");
			this.logMessage("    Then a precondition exception is thrown");
			boolean old = BCMException.VERBOSE;
			try {
				BCMException.VERBOSE = false;
				refrigerateurop.downMode();
				this.logMessage("      but it was not!");
				statistics.incorrectResult();
			} catch (Throwable e) {
			} finally {
				BCMException.VERBOSE = old;
			}

			statistics.updateStatistics();

			this.logMessage("  Scenario: going up one mode index when suspended");
			this.logMessage("    Given the refrigerateur is switched on");
			this.logMessage("    And the refrigerateur is suspended");
			bResult = refrigerateurop.suspended();
			if (!bResult) {
				this.logMessage("      but it was not!");
				statistics.failedCondition();;
			}
			this.logMessage("    When I call upMode()");
			this.logMessage("    Then a precondition exception is thrown");
			old = BCMException.VERBOSE;
			try {
				BCMException.VERBOSE = false;
				refrigerateurop.upMode();
				this.logMessage("      but it was not!");
				statistics.incorrectResult();
			} catch (Throwable e) {
			} finally {
				BCMException.VERBOSE = old;
			}

			statistics.updateStatistics();

			this.logMessage("  Scenario: setting the mode when suspended");
			this.logMessage("    Given the refrigerateur is switched on");
			this.logMessage("    And the refrigerateur is suspended");
			bResult = refrigerateurop.suspended();
			if (!bResult) {
				this.logMessage("      but it was not!");
				statistics.failedCondition();;
			}
			this.logMessage("    And the mode index 1 is legitimate");
			if (1 > maxMode) {
				this.logMessage("      but was not!");
				statistics.failedCondition();
			}
			this.logMessage("    When I call setMode(1)");
			this.logMessage("    Then a precondition exception is thrown");
			old = BCMException.VERBOSE;
			try {
				BCMException.VERBOSE = false;
				refrigerateurop.setMode(1);
				this.logMessage("      but it was not!");
				statistics.incorrectResult();
			} catch (Throwable e) {
			} finally {
				BCMException.VERBOSE = old;
			}

			statistics.updateStatistics();

			this.logMessage("  Scenario: getting the current mode when suspended");
			this.logMessage("    Given the refrigerateur is switched on");
			this.logMessage("    And the refrigerateur is suspended");
			bResult = refrigerateurop.suspended();
			if (!bResult) {
				this.logMessage("      but it was not!");
				statistics.failedCondition();;
			}
			this.logMessage("    When I get the current mode");
			this.logMessage("    Then a precondition exception is thrown");
			old = BCMException.VERBOSE;
			try {
				BCMException.VERBOSE = false;
				refrigerateurop.currentMode();
				this.logMessage("      but it was not!");
				statistics.incorrectResult();
			} catch (Throwable e) {
			} finally {
				BCMException.VERBOSE = old;
			}

			statistics.updateStatistics();

			this.logMessage("  Scenario: checking the emergency");
			this.logMessage("    Given the refrigerateur is switched on");
			this.logMessage("    And it has just been suspended");
			bResult = refrigerateurop.suspended();
			if (!bResult) {
				this.logMessage("      but it was not!");
				statistics.failedCondition();;
			}
			this.logMessage("    When I call emergency()");
			dResult = refrigerateurop.emergency();
			this.logMessage("    Then the emergency is between 0.0 and 1.0");
			if (dResult < 0.0 || dResult > 1.0) {
				this.logMessage("      but was: " + dResult);
				statistics.incorrectResult();
			}

			statistics.updateStatistics();

			this.logMessage("  Scenario: resuming");
			this.logMessage("    Given the refrigerateur is switched on");
			this.logMessage("    And it is suspended");
			bResult = refrigerateurop.suspended();
			if (!bResult) {
				this.logMessage("      but it was not!");
				statistics.failedCondition();;
			}
			this.logMessage("    When I call resume()");
			bResult = refrigerateurop.resume();
			this.logMessage("    Then the method returns true");
			if (!bResult) {
				this.logMessage("      but was: " + bResult);
				statistics.incorrectResult();
			}
			this.logMessage("    And the refrigerateur is not suspended");
			bResult = refrigerateurop.suspended();
			if (bResult) {
				this.logMessage("      but it was!");
				statistics.incorrectResult();
			}
		} catch (Throwable e) {
			e.printStackTrace();
		}

		statistics.updateStatistics();
		statistics.statisticsReport(this);

		this.logMessage("refrigerateur tests end.");
	}
	
	protected void		scheduleTestRefrigerateur()
	{
		// Test for the refrigerateur
		Instant refrigerateurTestStart =
				this.ac.getStartInstant().plusSeconds(
							(RefrigerateurTester.SWITCH_ON_DELAY +
									RefrigerateurTester.SWITCH_OFF_DELAY)/2);
		this.traceMessage("HEM schedules the refrigerateur test.\n");
		long delay = this.ac.nanoDelayUntilInstant(refrigerateurTestStart);

		// schedule the switch on refrigerateur in one second
		this.scheduleTaskOnComponent(
				new AbstractComponent.AbstractTask() {
					@Override
					public void run() {
						try {
							testRefrigerateur();
						} catch (Throwable e) {
							throw new BCMRuntimeException(e) ;
						}
					}
				}, delay, TimeUnit.NANOSECONDS);
	}
	

}
