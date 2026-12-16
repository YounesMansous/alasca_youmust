package equipements.uncontrolable.mil;

import java.util.ArrayList;
import java.util.concurrent.TimeUnit;

import equipements.uncontrolable.AspirateurClassique;
import equipements.uncontrolable.AspirateurClassiqueConfigurationI;
import equipements.uncontrolable.mil.events.AbstractAspirateurClassiqueEvent;
import equipements.uncontrolable.mil.events.ActivateMopAspirateurClassique;
import equipements.uncontrolable.mil.events.DeactivateMopAspirateurClassique;
import equipements.uncontrolable.mil.events.RefillWaterAspirateurClassique;
import equipements.uncontrolable.mil.events.SwitchOffAspirateurClassique;
import equipements.uncontrolable.mil.events.SwitchOnAspirateurClassique;
import equipements.uncontrolable.mil.events.WaterTankEmptyAspirateurClassique;
import fr.sorbonne_u.components.hem2026e2.GlobalReportI;
import fr.sorbonne_u.components.hem2026e2.utils.Electricity;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.models.AtomicModel;
import fr.sorbonne_u.devs_simulation.models.annotations.ModelExternalEvents;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.time.Duration;
import fr.sorbonne_u.devs_simulation.models.time.Time;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.AtomicSimulatorI;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.SimulationReportI;
import fr.sorbonne_u.devs_simulation.utils.StandardLogger;
import fr.sorbonne_u.exceptions.AssertionChecking;

@ModelExternalEvents(imported = {SwitchOnAspirateurClassique.class,
								 SwitchOffAspirateurClassique.class,
								 ActivateMopAspirateurClassique.class,
								 DeactivateMopAspirateurClassique.class,
								 RefillWaterAspirateurClassique.class},
					 exported = {WaterTankEmptyAspirateurClassique.class})
public class			AspirateurClassiqueWaterTankModel
extends		AtomicModel
implements	AspirateurClassiqueWaterTankOperationI
{
	// -------------------------------------------------------------------------
	// Constants and variables
	// -------------------------------------------------------------------------

	private static final long		serialVersionUID = 1L;
	/** si vrai, le modèle affiche ses transitions.							*/
	public static boolean			VERBOSE = true;
	/** URI du modèle ; suffit tant qu'il n'y a qu'une instance.				*/
	public static final String		URI =
						AspirateurClassiqueWaterTankModel.class.getSimpleName();
	/** tolérance pour les comparaisons de niveaux (calculs en double).		*/
	protected static final double	EPSILON = 1e-9;

	/** capacité du réservoir, en litres.										*/
	protected double				capacity;
	/** débit d'eau quand la serpillière tourne, en litres par heure.		*/
	protected double				flowRate;
	/** niveau d'eau, en litres.												*/
	protected double				level;
	/** vrai si l'aspirateur est allumé.										*/
	protected boolean				on;
	/** vrai si la serpillière est en marche.								*/
	protected boolean				mopActive;
	/** vrai si l'eau coule (serpillière en marche et réservoir non vide).	*/
	protected boolean				flowing;
	/** eau consommée depuis le début de la simulation, en litres.			*/
	protected double				totalWaterUsed;

	// -------------------------------------------------------------------------
	// Invariants
	// -------------------------------------------------------------------------

	/**
	 * renvoie vrai si les attributs du modèle sont cohérents.
	 *
	 * @param instance	le modèle à vérifier.
	 * @return			vrai si les invariants d'implémentation sont respectés.
	 */
	protected static boolean	implementationInvariants(
		AspirateurClassiqueWaterTankModel instance
		)
	{
		assert	instance != null :
				new NeoSim4JavaException("Precondition violation: instance != null");

		boolean ret = true;
		ret &= AssertionChecking.checkImplementationInvariant(
				instance.capacity > 0.0 && instance.flowRate > 0.0,
				AspirateurClassiqueWaterTankModel.class, instance,
				"capacity > 0 && flowRate > 0");
		ret &= AssertionChecking.checkImplementationInvariant(
				instance.level >= 0.0 &&
							instance.level <= instance.capacity + EPSILON,
				AspirateurClassiqueWaterTankModel.class, instance,
				"0 <= level <= capacity");
		ret &= AssertionChecking.checkImplementationInvariant(
				!instance.flowing || (instance.on && instance.mopActive),
				AspirateurClassiqueWaterTankModel.class, instance,
				"flowing implique on && mopActive");
		ret &= AssertionChecking.checkImplementationInvariant(
				instance.on || !instance.mopActive,
				AspirateurClassiqueWaterTankModel.class, instance,
				"!on implique !mopActive");
		ret &= AssertionChecking.checkImplementationInvariant(
				instance.totalWaterUsed >= 0.0,
				AspirateurClassiqueWaterTankModel.class, instance,
				"totalWaterUsed >= 0");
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
				AspirateurClassiqueWaterTankModel.class,
				"URI != null && !URI.isEmpty()");
		return ret;
	}

	/** vérifie les invariants ; appelé après chaque modification.			*/
	protected void		checkInvariants()
	{
		assert	implementationInvariants(this) :
				new NeoSim4JavaException(
					"AspirateurClassiqueWaterTankModel.implementationInvariants(this)");
		assert	staticInvariants() :
				new NeoSim4JavaException(
					"AspirateurClassiqueWaterTankModel.staticInvariants()");
	}

	// -------------------------------------------------------------------------
	// Constructors
	// -------------------------------------------------------------------------

	/**
	 * crée le modèle ; la capacité et le débit sont lus dans le composant de
	 * l'étape 1, pour n'être écrits qu'à un seul endroit.
	 *
	 * <pre>
	 * pre	{@code simulatedTimeUnit == TimeUnit.HOURS}	// le débit est en litres par heure
	 * post	{@code true}	// no postcondition.
	 * </pre>
	 *
	 * @param uri					URI du modèle.
	 * @param simulatedTimeUnit		unité du temps simulé.
	 * @param simulationEngine		moteur de simulation du modèle.
	 */
	public				AspirateurClassiqueWaterTankModel(
		String uri,
		TimeUnit simulatedTimeUnit,
		AtomicSimulatorI simulationEngine
		)
	{
		super(uri, simulatedTimeUnit, simulationEngine);

		assert	TimeUnit.HOURS.equals(simulatedTimeUnit) :
				new NeoSim4JavaException("simulatedTimeUnit == HOURS");

		this.capacity =
				AspirateurClassiqueConfigurationI.WATER_TANK_CAPACITY.getData();
		this.flowRate = AspirateurClassique.MOP_WATER_FLOW.getData();
		this.level = this.capacity;
		this.getSimulationEngine().setLogger(new StandardLogger());

		this.checkInvariants();
	}

	// -------------------------------------------------------------------------
	// Les opérations appelées par les événements
	// -------------------------------------------------------------------------

	/** l'eau coule si la serpillière tourne et que le réservoir a de l'eau.	*/
	protected void		updateFlowing()
	{
		this.flowing = this.on && this.mopActive && this.level > EPSILON;
	}

	@Override
	public void			turnOn(Time currentTime)
	{
		if (!this.on) {
			this.on = true;
			this.mopActive = false;
			this.updateFlowing();
		}
	}

	@Override
	public void			turnOff(Time currentTime)
	{
		if (this.on) {
			this.on = false;
			this.mopActive = false;
			this.updateFlowing();
		}
	}

	@Override
	public void			activateMop(Time currentTime)
	{
		if (this.on && !this.mopActive) {
			this.mopActive = true;
			// si le réservoir est déjà vide, l'eau ne coule pas : le modèle
			// électrique sera prévenu aussitôt (voir timeAdvance)
			this.updateFlowing();
		}
	}

	@Override
	public void			deactivateMop(Time currentTime)
	{
		if (this.on && this.mopActive) {
			this.mopActive = false;
			this.updateFlowing();
		}
	}

	@Override
	public void			refillWater(Time currentTime)
	{
		// comme dans le composant : on ne remplit pas pendant le lavage
		if (!this.mopActive) {
			this.level = this.capacity;
			this.updateFlowing();
		}
	}

	// -------------------------------------------------------------------------
	// DEVS simulation protocol
	// -------------------------------------------------------------------------

	/**
	 * @see fr.sorbonne_u.devs_simulation.models.AtomicModel#initialiseState(fr.sorbonne_u.devs_simulation.models.time.Time)
	 */
	@Override
	public void			initialiseState(Time initialTime)
	{
		// l'état d'abord : initialiseState de la classe mère appelle
		// timeAdvance(), qui en dépend
		this.level = this.capacity;
		this.on = false;
		this.mopActive = false;
		this.flowing = false;
		this.totalWaterUsed = 0.0;

		super.initialiseState(initialTime);

		if (VERBOSE) {
			this.logMessage("simulation begins with " + this.level + " L.");
		}
		this.checkInvariants();
	}

	/**
	 * si l'eau coule, le temps avant que le réservoir soit vide ; si la
	 * serpillière vient d'être mise en marche avec un réservoir vide, zéro
	 * (le modèle électrique est prévenu tout de suite) ; sinon l'infini.
	 *
	 * @see fr.sorbonne_u.devs_simulation.models.interfaces.ModelI#timeAdvance()
	 */
	@Override
	public Duration		timeAdvance()
	{
		if (this.flowing) {
			return new Duration(this.level / this.flowRate,
								this.getSimulatedTimeUnit());
		}
		if (this.on && this.mopActive) {
			// serpillière en marche mais réservoir vide
			return Duration.zero(this.getSimulatedTimeUnit());
		}
		return Duration.INFINITY;
	}

	/**
	 * envoie {@code WaterTankEmpty} à l'heure où le réservoir se vide.
	 *
	 * @see fr.sorbonne_u.devs_simulation.models.interfaces.AtomicModelI#output()
	 */
	@Override
	public ArrayList<EventI>	output()
	{
		if (!(this.on && this.mopActive)) {
			return null;
		}
		ArrayList<EventI> ret = new ArrayList<EventI>();
		ret.add(new WaterTankEmptyAspirateurClassique(this.getTimeOfNextEvent()));
		if (VERBOSE) {
			this.logMessage("output " + ret.get(0));
		}
		return ret;
	}

	/**
	 * le réservoir vient de se vider : tout ce qui restait a coulé, et la
	 * serpillière s'arrête faute d'eau.
	 *
	 * @see fr.sorbonne_u.devs_simulation.models.AtomicModel#userDefinedInternalTransition(fr.sorbonne_u.devs_simulation.models.time.Duration)
	 */
	@Override
	public void			userDefinedInternalTransition(Duration elapsedTime)
	{
		super.userDefinedInternalTransition(elapsedTime);

		this.totalWaterUsed += this.level;
		this.level = 0.0;
		this.mopActive = false;
		this.flowing = false;

		if (VERBOSE) {
			this.logMessage("internal transition: the water tank is empty at "
							+ this.getCurrentStateTime() + ".");
		}
		this.checkInvariants();
	}

	/**
	 * retire l'eau écoulée depuis l'événement précédent, puis exécute les
	 * événements reçus, dans l'ordre de priorité.
	 *
	 * @see fr.sorbonne_u.devs_simulation.models.AtomicModel#userDefinedExternalTransition(fr.sorbonne_u.devs_simulation.models.time.Duration)
	 */
	@Override
	public void			userDefinedExternalTransition(Duration elapsedTime)
	{
		super.userDefinedExternalTransition(elapsedTime);

		ArrayList<EventI> events = this.getStoredEventAndReset();
		assert	events != null && !events.isEmpty();

		// 1. l'eau écoulée depuis l'événement précédent
		this.consumeWater(elapsedTime);

		// 2. les événements, dans l'ordre de priorité
		events.sort((a, b) -> ((AbstractAspirateurClassiqueEvent) a).rank()
							  - ((AbstractAspirateurClassiqueEvent) b).rank());
		for (EventI e : events) {
			assert	e instanceof AbstractAspirateurClassiqueEvent :
					new NeoSim4JavaException(
						e + " n'est pas un événement de l'aspirateur");
			e.executeOn(this);
			if (VERBOSE) {
				this.logMessage("external transition on " + e + ", level "
								+ this.level + " L, water flowing: "
								+ this.flowing);
			}
		}

		this.checkInvariants();
	}

	/**
	 * retire du réservoir l'eau écoulée pendant {@code d} si l'eau coulait.
	 *
	 * @param d	durée écoulée.
	 */
	protected void		consumeWater(Duration d)
	{
		if (this.flowing) {
			double used = Math.min(this.level,
								   this.flowRate * Electricity.toHours(d));
			this.level -= used;
			this.totalWaterUsed += used;
			this.updateFlowing();
		}
	}

	/**
	 * @see fr.sorbonne_u.devs_simulation.models.AtomicModel#endSimulation(fr.sorbonne_u.devs_simulation.models.time.Time)
	 */
	@Override
	public void			endSimulation(Time endTime)
	{
		this.consumeWater(endTime.subtract(this.getCurrentStateTime()));
		if (VERBOSE) {
			this.logMessage("simulation ends with " + this.level + " L.");
		}
		super.endSimulation(endTime);
	}

	// -------------------------------------------------------------------------
	// Rapport de simulation
	// -------------------------------------------------------------------------

	/**
	 * La classe <code>AspirateurClassiqueWaterTankReport</code> donne l'eau
	 * consommée par la serpillière et le niveau final du réservoir.
	 */
	public static class		AspirateurClassiqueWaterTankReport
	implements	SimulationReportI, GlobalReportI
	{
		private static final long serialVersionUID = 1L;
		protected final String	modelURI;
		/** eau consommée, en litres.										*/
		protected final double	totalWaterUsed;
		/** niveau d'eau à la fin, en litres.								*/
		protected final double	finalLevel;

		public				AspirateurClassiqueWaterTankReport(
			String modelURI,
			double totalWaterUsed,
			double finalLevel
			)
		{
			this.modelURI = modelURI;
			this.totalWaterUsed = totalWaterUsed;
			this.finalLevel = finalLevel;
		}

		@Override
		public String		getModelURI()
		{
			return this.modelURI;
		}

		/** @return	l'eau consommée, en litres.								*/
		public double		getTotalWaterUsed()
		{
			return this.totalWaterUsed;
		}

		/** @return	le niveau d'eau à la fin, en litres.						*/
		public double		getFinalLevel()
		{
			return this.finalLevel;
		}

		@Override
		public String		printout(String indent)
		{
			return indent + "---\n" + indent + "|" + this.modelURI
				   + " report\n" + indent + "|water used in litres = "
				   + this.totalWaterUsed + ".\n" + indent
				   + "|final water level in litres = " + this.finalLevel
				   + ".\n" + indent + "---\n";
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
		return new AspirateurClassiqueWaterTankReport(
							this.getURI(), this.totalWaterUsed, this.level);
	}
}