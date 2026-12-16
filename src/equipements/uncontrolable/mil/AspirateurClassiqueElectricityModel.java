package equipements.uncontrolable.mil;

import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import equipements.uncontrolable.AspirateurClassique;
import equipements.uncontrolable.AspirateurClassiqueMode;
import equipements.uncontrolable.AspirateurClassiqueState;
import equipements.uncontrolable.mil.events.AbstractAspirateurClassiqueEvent;
import equipements.uncontrolable.mil.events.ActivateMopAspirateurClassique;
import equipements.uncontrolable.mil.events.DeactivateMopAspirateurClassique;
import equipements.uncontrolable.mil.events.SetHighAspirateurClassique;
import equipements.uncontrolable.mil.events.SetLowAspirateurClassique;
import equipements.uncontrolable.mil.events.SwitchOffAspirateurClassique;
import equipements.uncontrolable.mil.events.SwitchOnAspirateurClassique;
import equipements.uncontrolable.mil.events.WaterTankEmptyAspirateurClassique;
import fr.sorbonne_u.components.hem2026e2.GlobalReportI;
import fr.sorbonne_u.components.hem2026e2.utils.Electricity;
import fr.sorbonne_u.devs_simulation.exceptions.MissingRunParameterException;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.hioa.annotations.ExportedVariable;
import fr.sorbonne_u.devs_simulation.hioa.annotations.ModelExportedVariable;
import fr.sorbonne_u.devs_simulation.hioa.models.AtomicHIOA;
import fr.sorbonne_u.devs_simulation.hioa.models.vars.Value;
import fr.sorbonne_u.devs_simulation.models.annotations.ModelExternalEvents;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.interfaces.ModelI;
import fr.sorbonne_u.devs_simulation.models.time.Duration;
import fr.sorbonne_u.devs_simulation.models.time.Time;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.AtomicSimulatorI;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.SimulationReportI;
import fr.sorbonne_u.devs_simulation.utils.StandardLogger;
import fr.sorbonne_u.exceptions.AssertionChecking;

@ModelExternalEvents(imported = {SwitchOnAspirateurClassique.class,
								 SwitchOffAspirateurClassique.class,
								 SetHighAspirateurClassique.class,
								 SetLowAspirateurClassique.class,
								 ActivateMopAspirateurClassique.class,
								 DeactivateMopAspirateurClassique.class,
								 WaterTankEmptyAspirateurClassique.class})
@ModelExportedVariable(name = "currentIntensity", type = Double.class)
public class			AspirateurClassiqueElectricityModel
extends		AtomicHIOA
implements	AspirateurClassiqueOperationI
{
	// -------------------------------------------------------------------------
	// Constants and variables
	// -------------------------------------------------------------------------

	private static final long		serialVersionUID = 1L;
	/** si vrai, le modèle affiche ses transitions.							*/
	public static boolean			VERBOSE = true;
	/** si vrai, le modèle affiche des traces de débogage.					*/
	public static boolean			DEBUG = false;
	/** URI du modèle ; suffit tant qu'il n'y a qu'une instance.				*/
	public static final String		URI =
						AspirateurClassiqueElectricityModel.class.getSimpleName();

	/** nom du paramètre de lancement pour la puissance en mode faible.		*/
	public static final String		LOW_MODE_CONSUMPTION_RPNAME =
														"LOW_MODE_CONSUMPTION";
	/** nom du paramètre de lancement pour la puissance en mode fort.		*/
	public static final String		HIGH_MODE_CONSUMPTION_RPNAME =
														"HIGH_MODE_CONSUMPTION";
	/** nom du paramètre de lancement pour la puissance de la pompe.			*/
	public static final String		MOP_CONSUMPTION_RPNAME = "MOP_CONSUMPTION";
	/** nom du paramètre de lancement pour la tension.						*/
	public static final String		TENSION_RPNAME = "TENSION";

	/** allumé (ON) ou éteint (OFF).											*/
	protected AspirateurClassiqueState	currentState;
	/** mode d'aspiration (LOW ou HIGH).										*/
	protected AspirateurClassiqueMode	currentMode;
	/** vrai si la serpillière (et donc la pompe) tourne.					*/
	protected boolean				mopActive;

	/** puissance en mode faible, en watts.									*/
	protected double				lowModeConsumption;
	/** puissance en mode fort, en watts.									*/
	protected double				highModeConsumption;
	/** puissance de la pompe de la serpillière, en watts.					*/
	protected double				mopConsumption;
	/** tension, en volts.													*/
	protected double				tension;
	/** énergie consommée depuis le début de la simulation, en kWh.			*/
	protected double				totalConsumption;

	/** intensité consommée, en ampères, lue par le compteur électrique.		*/
	@ExportedVariable(type = Double.class)
	protected final Value<Double>	currentIntensity = new Value<Double>(this);

	// -------------------------------------------------------------------------
	// Invariants
	// -------------------------------------------------------------------------

	/**
	 * renvoie vrai si les attributs du modèle sont cohérents.
	 *
	 * <pre>
	 * pre	{@code instance != null}
	 * post	{@code true}	// no postcondition.
	 * </pre>
	 *
	 * @param instance	le modèle à vérifier.
	 * @return			vrai si les invariants d'implémentation sont respectés.
	 */
	protected static boolean	implementationInvariants(
		AspirateurClassiqueElectricityModel instance
		)
	{
		assert	instance != null :
				new NeoSim4JavaException("Precondition violation: instance != null");

		boolean ret = true;
		ret &= AssertionChecking.checkImplementationInvariant(
				instance.lowModeConsumption > 0.0 &&
					instance.lowModeConsumption < instance.highModeConsumption,
				AspirateurClassiqueElectricityModel.class, instance,
				"0 < lowModeConsumption < highModeConsumption");
		ret &= AssertionChecking.checkImplementationInvariant(
				instance.mopConsumption >= 0.0 && instance.tension > 0.0,
				AspirateurClassiqueElectricityModel.class, instance,
				"mopConsumption >= 0 && tension > 0");
		ret &= AssertionChecking.checkImplementationInvariant(
				instance.totalConsumption >= 0.0,
				AspirateurClassiqueElectricityModel.class, instance,
				"totalConsumption >= 0.0");
		ret &= AssertionChecking.checkImplementationInvariant(
				instance.currentState == AspirateurClassiqueState.ON ||
					instance.currentState == AspirateurClassiqueState.OFF,
				AspirateurClassiqueElectricityModel.class, instance,
				"currentState == ON || currentState == OFF");
		ret &= AssertionChecking.checkImplementationInvariant(
				instance.currentMode != null,
				AspirateurClassiqueElectricityModel.class, instance,
				"currentMode != null");
		// à l'arrêt : état de repos, comme dans le composant de l'étape 1
		ret &= AssertionChecking.checkImplementationInvariant(
				instance.currentState != AspirateurClassiqueState.OFF ||
					(!instance.mopActive &&
						instance.currentMode == AspirateurClassiqueMode.LOW),
				AspirateurClassiqueElectricityModel.class, instance,
				"currentState == OFF implique !mopActive && currentMode == LOW");
		ret &= AssertionChecking.checkImplementationInvariant(
				!instance.currentIntensity.isInitialised() ||
									instance.currentIntensity.getValue() >= 0.0,
				AspirateurClassiqueElectricityModel.class, instance,
				"!currentIntensity.isInitialised() || "
				+ "currentIntensity.getValue() >= 0.0");
		return ret;
	}

	/**
	 * renvoie vrai si les invariants statiques sont respectés.
	 *
	 * @return	vrai si les invariants statiques sont respectés.
	 */
	public static boolean	staticInvariants()
	{
		boolean ret = true;
		ret &= AspirateurClassiqueSimulationConfigurationI.staticInvariants();
		ret &= AssertionChecking.checkStaticInvariant(
				URI != null && !URI.isEmpty(),
				AspirateurClassiqueElectricityModel.class,
				"URI != null && !URI.isEmpty()");
		ret &= AssertionChecking.checkStaticInvariant(
				LOW_MODE_CONSUMPTION_RPNAME != null &&
					!LOW_MODE_CONSUMPTION_RPNAME.isEmpty() &&
					HIGH_MODE_CONSUMPTION_RPNAME != null &&
					!HIGH_MODE_CONSUMPTION_RPNAME.isEmpty() &&
					MOP_CONSUMPTION_RPNAME != null &&
					!MOP_CONSUMPTION_RPNAME.isEmpty() &&
					TENSION_RPNAME != null && !TENSION_RPNAME.isEmpty(),
				AspirateurClassiqueElectricityModel.class,
				"les noms des paramètres de lancement ne sont pas vides");
		return ret;
	}

	/**
	 * renvoie vrai si les invariants vus de l'extérieur sont respectés.
	 *
	 * @param instance	le modèle à vérifier.
	 * @return			vrai si les invariants sont respectés.
	 */
	protected static boolean	invariants(
		AspirateurClassiqueElectricityModel instance
		)
	{
		assert	instance != null :
				new NeoSim4JavaException("Precondition violation: instance != null");

		return staticInvariants();
	}

	/** vérifie les invariants ; appelé après chaque modification.			*/
	protected void		checkInvariants()
	{
		assert	implementationInvariants(this) :
				new NeoSim4JavaException(
					"AspirateurClassiqueElectricityModel.implementationInvariants(this)");
		assert	invariants(this) :
				new NeoSim4JavaException(
					"AspirateurClassiqueElectricityModel.invariants(this)");
	}

	// -------------------------------------------------------------------------
	// Constructors
	// -------------------------------------------------------------------------

	/**
	 * crée le modèle ; il est créé par {@code constructSimulator()}, grâce à
	 * son descripteur. Les puissances et la tension sont lues dans le
	 * composant de l'étape 1, pour n'être écrites qu'à un seul endroit.
	 *
	 * <pre>
	 * pre	{@code uri == null || !uri.isEmpty()}
	 * pre	{@code simulatedTimeUnit != null}
	 * post	{@code true}	// no postcondition.
	 * </pre>
	 *
	 * @param uri					URI du modèle.
	 * @param simulatedTimeUnit		unité du temps simulé.
	 * @param simulationEngine		moteur de simulation du modèle.
	 */
	public				AspirateurClassiqueElectricityModel(
		String uri,
		TimeUnit simulatedTimeUnit,
		AtomicSimulatorI simulationEngine
		)
	{
		super(uri, simulatedTimeUnit, simulationEngine);

		this.lowModeConsumption = AspirateurClassique.LOW_POWER.getData();
		this.highModeConsumption = AspirateurClassique.HIGH_POWER.getData();
		this.mopConsumption = AspirateurClassique.MOP_POWER.getData();
		this.tension = AspirateurClassique.TENSION.getData();
		this.currentState = AspirateurClassiqueState.OFF;
		this.currentMode = AspirateurClassiqueMode.LOW;
		this.mopActive = false;

		this.getSimulationEngine().setLogger(new StandardLogger());

		this.checkInvariants();
	}

	// -------------------------------------------------------------------------
	// Les opérations appelées par les événements
	// -------------------------------------------------------------------------

	/**
	 * @see equipements.uncontrolable.mil.AspirateurClassiqueMopOperationI#turnOn(fr.sorbonne_u.devs_simulation.models.time.Time)
	 */
	@Override
	public void			turnOn(Time currentTime)
	{
		if (this.currentState == AspirateurClassiqueState.OFF) {
			this.currentState = AspirateurClassiqueState.ON;
			this.currentMode = AspirateurClassique.INITIAL_MODE;
			this.mopActive = false;
			this.setNewIntensity(currentTime);
		}
	}

	/**
	 * @see equipements.uncontrolable.mil.AspirateurClassiqueMopOperationI#turnOff(fr.sorbonne_u.devs_simulation.models.time.Time)
	 */
	@Override
	public void			turnOff(Time currentTime)
	{
		if (this.currentState == AspirateurClassiqueState.ON) {
			// retour à l'état de repos, comme turnOff() dans le composant
			this.currentState = AspirateurClassiqueState.OFF;
			this.currentMode = AspirateurClassiqueMode.LOW;
			this.mopActive = false;
			this.setNewIntensity(currentTime);
		}
	}

	/**
	 * @see equipements.uncontrolable.mil.AspirateurClassiqueOperationI#setHigh(fr.sorbonne_u.devs_simulation.models.time.Time)
	 */
	@Override
	public void			setHigh(Time currentTime)
	{
		if (this.currentState == AspirateurClassiqueState.ON &&
								this.currentMode == AspirateurClassiqueMode.LOW) {
			this.currentMode = AspirateurClassiqueMode.HIGH;
			this.setNewIntensity(currentTime);
		}
	}

	/**
	 * @see equipements.uncontrolable.mil.AspirateurClassiqueOperationI#setLow(fr.sorbonne_u.devs_simulation.models.time.Time)
	 */
	@Override
	public void			setLow(Time currentTime)
	{
		if (this.currentState == AspirateurClassiqueState.ON &&
								this.currentMode == AspirateurClassiqueMode.HIGH) {
			this.currentMode = AspirateurClassiqueMode.LOW;
			this.setNewIntensity(currentTime);
		}
	}

	/**
	 * @see equipements.uncontrolable.mil.AspirateurClassiqueMopOperationI#activateMop(fr.sorbonne_u.devs_simulation.models.time.Time)
	 */
	@Override
	public void			activateMop(Time currentTime)
	{
		if (this.currentState == AspirateurClassiqueState.ON && !this.mopActive) {
			this.mopActive = true;
			this.setNewIntensity(currentTime);
		}
	}

	/**
	 * @see equipements.uncontrolable.mil.AspirateurClassiqueMopOperationI#deactivateMop(fr.sorbonne_u.devs_simulation.models.time.Time)
	 */
	@Override
	public void			deactivateMop(Time currentTime)
	{
		if (this.currentState == AspirateurClassiqueState.ON && this.mopActive) {
			this.mopActive = false;
			this.setNewIntensity(currentTime);
		}
	}

	/**
	 * @see equipements.uncontrolable.mil.AspirateurClassiqueOperationI#waterTankEmpty(fr.sorbonne_u.devs_simulation.models.time.Time)
	 */
	@Override
	public void			waterTankEmpty(Time currentTime)
	{
		// le réservoir est vide : la pompe s'arrête, l'aspiration continue
		if (this.mopActive) {
			this.mopActive = false;
			this.setNewIntensity(currentTime);
		}
	}

	/**
	 * calcule la nouvelle intensité à partir de l'état ; c'est le seul endroit
	 * où l'intensité est calculée.
	 *
	 * @param currentTime	instant de la nouvelle valeur.
	 */
	protected void		setNewIntensity(Time currentTime)
	{
		double power = 0.0;
		if (this.currentState == AspirateurClassiqueState.ON) {
			power = this.currentMode == AspirateurClassiqueMode.HIGH ?
							this.highModeConsumption : this.lowModeConsumption;
			if (this.mopActive) {
				power += this.mopConsumption;
			}
		}
		this.currentIntensity.setNewValue(power / this.tension, currentTime);
	}

	/** énergie, en kWh, consommée pendant {@code d} avec l'intensité actuelle. */
	protected double	energyDuring(Duration d)
	{
		// computeConsumption attend des watts : tension x intensité
		return Electricity.computeConsumption(
							d, this.tension * this.currentIntensity.getValue());
	}

	// -------------------------------------------------------------------------
	// DEVS simulation protocol
	// -------------------------------------------------------------------------

	/**
	 * @see fr.sorbonne_u.devs_simulation.hioa.models.AtomicHIOA#initialiseState(fr.sorbonne_u.devs_simulation.models.time.Time)
	 */
	@Override
	public void			initialiseState(Time initialTime)
	{
		super.initialiseState(initialTime);

		this.currentState = AspirateurClassiqueState.OFF;
		this.currentMode = AspirateurClassiqueMode.LOW;
		this.mopActive = false;
		this.totalConsumption = 0.0;

		if (VERBOSE) {
			this.logMessage("simulation begins.");
		}
		this.checkInvariants();
	}

	/**
	 * @see fr.sorbonne_u.devs_simulation.hioa.models.AtomicHIOA#initialiseVariables()
	 */
	@Override
	public void			initialiseVariables()
	{
		super.initialiseVariables();
		this.currentIntensity.initialise(0.0);
		this.checkInvariants();
	}

	/**
	 * l'aspirateur ne change jamais d'état tout seul.
	 *
	 * @see fr.sorbonne_u.devs_simulation.models.interfaces.ModelI#timeAdvance()
	 */
	@Override
	public Duration		timeAdvance()
	{
		return Duration.INFINITY;
	}

	/**
	 * le modèle n'envoie aucun événement.
	 *
	 * @see fr.sorbonne_u.devs_simulation.models.interfaces.AtomicModelI#output()
	 */
	@Override
	public ArrayList<EventI>	output()
	{
		return null;
	}

	/**
	 * le cœur du modèle : compter l'énergie de la tranche écoulée avec
	 * l'ancienne intensité, puis exécuter les événements reçus. S'il en arrive
	 * plusieurs à la même heure, ils sont exécutés dans l'ordre de priorité.
	 *
	 * @see fr.sorbonne_u.devs_simulation.models.AtomicModel#userDefinedExternalTransition(fr.sorbonne_u.devs_simulation.models.time.Duration)
	 */
	@Override
	public void			userDefinedExternalTransition(Duration elapsedTime)
	{
		super.userDefinedExternalTransition(elapsedTime);

		ArrayList<EventI> events = this.getStoredEventAndReset();
		assert	events != null && !events.isEmpty();

		// 1. l'énergie consommée depuis l'événement précédent
		this.totalConsumption += this.energyDuring(elapsedTime);

		// 2. les événements, dans l'ordre de priorité
		events.sort((a, b) -> ((AbstractAspirateurClassiqueEvent) a).rank()
							  - ((AbstractAspirateurClassiqueEvent) b).rank());
		for (EventI e : events) {
			assert	e instanceof AbstractAspirateurClassiqueEvent :
					new NeoSim4JavaException(
						e + " n'est pas un événement de l'aspirateur");
			e.executeOn(this);
			if (VERBOSE) {
				this.logMessage("external transition on " + e
								+ " with new intensity "
								+ this.currentIntensity.getValue()
								+ " AMPERES at "
								+ this.currentIntensity.getTime());
			}
		}

		this.checkInvariants();
	}

	/**
	 * compte la dernière tranche d'énergie, jusqu'à la fin de la simulation.
	 *
	 * @see fr.sorbonne_u.devs_simulation.hioa.models.AtomicHIOA#endSimulation(fr.sorbonne_u.devs_simulation.models.time.Time)
	 */
	@Override
	public void			endSimulation(Time endTime)
	{
		Duration d = endTime.subtract(this.getCurrentStateTime());
		this.totalConsumption += this.energyDuring(d);

		if (VERBOSE) {
			this.logMessage("simulation ends.");
		}
		super.endSimulation(endTime);
	}

	/**
	 * paramètres de lancement facultatifs : permettent de changer les
	 * puissances et la tension sans recompiler.
	 *
	 * @see fr.sorbonne_u.devs_simulation.models.Model#setSimulationRunParameters(java.util.Map)
	 */
	@Override
	public void			setSimulationRunParameters(
		Map<String, Object> simParams
		) throws MissingRunParameterException
	{
		super.setSimulationRunParameters(simParams);

		String name = ModelI.createRunParameterName(
									getURI(), LOW_MODE_CONSUMPTION_RPNAME);
		if (simParams.containsKey(name)) {
			this.lowModeConsumption = (double) simParams.get(name);
		}
		name = ModelI.createRunParameterName(
									getURI(), HIGH_MODE_CONSUMPTION_RPNAME);
		if (simParams.containsKey(name)) {
			this.highModeConsumption = (double) simParams.get(name);
		}
		name = ModelI.createRunParameterName(getURI(), MOP_CONSUMPTION_RPNAME);
		if (simParams.containsKey(name)) {
			this.mopConsumption = (double) simParams.get(name);
		}
		name = ModelI.createRunParameterName(getURI(), TENSION_RPNAME);
		if (simParams.containsKey(name)) {
			this.tension = (double) simParams.get(name);
		}
		this.checkInvariants();
	}

	// -------------------------------------------------------------------------
	// Rapport de simulation
	// -------------------------------------------------------------------------

	/**
	 * La classe <code>AspirateurClassiqueElectricityReport</code> donne
	 * l'énergie consommée par l'aspirateur pendant la simulation.
	 */
	public static class		AspirateurClassiqueElectricityReport
	implements	SimulationReportI, GlobalReportI
	{
		private static final long serialVersionUID = 1L;
		protected final String	modelURI;
		/** énergie consommée, en kWh.										*/
		protected final double	totalConsumption;

		public				AspirateurClassiqueElectricityReport(
			String modelURI,
			double totalConsumption
			)
		{
			this.modelURI = modelURI;
			this.totalConsumption = totalConsumption;
		}

		@Override
		public String		getModelURI()
		{
			return this.modelURI;
		}

		/** @return	l'énergie consommée, en kWh.								*/
		public double		getTotalConsumption()
		{
			return this.totalConsumption;
		}

		@Override
		public String		printout(String indent)
		{
			return indent + "---\n" + indent + "|" + this.modelURI
				   + " report\n" + indent + "|total consumption in kwh = "
				   + this.totalConsumption + ".\n" + indent + "---\n";
		}

		@Override
		public String		toString()
		{
			return this.printout("");
		}
	}

	/**
	 * @see fr.sorbonne_u.devs_simulation.models.Model#getFinalReport()
	 */
	@Override
	public SimulationReportI	getFinalReport()
	{
		return new AspirateurClassiqueElectricityReport(this.getURI(),
														this.totalConsumption);
	}
}