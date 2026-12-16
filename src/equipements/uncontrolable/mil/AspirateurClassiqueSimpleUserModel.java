package equipements.uncontrolable.mil;

import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.apache.commons.math3.random.RandomDataGenerator;

import equipements.uncontrolable.mil.events.ActivateMopAspirateurClassique;
import equipements.uncontrolable.mil.events.DeactivateMopAspirateurClassique;
import equipements.uncontrolable.mil.events.RefillWaterAspirateurClassique;
import equipements.uncontrolable.mil.events.SetHighAspirateurClassique;
import equipements.uncontrolable.mil.events.SetLowAspirateurClassique;
import equipements.uncontrolable.mil.events.SwitchOffAspirateurClassique;
import equipements.uncontrolable.mil.events.SwitchOnAspirateurClassique;
import fr.sorbonne_u.devs_simulation.es.events.ES_EventI;
import fr.sorbonne_u.devs_simulation.es.models.AtomicES_Model;
import fr.sorbonne_u.devs_simulation.exceptions.MissingRunParameterException;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.models.annotations.ModelExternalEvents;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.interfaces.ModelI;
import fr.sorbonne_u.devs_simulation.models.time.Duration;
import fr.sorbonne_u.devs_simulation.models.time.Time;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.AtomicSimulatorI;
import fr.sorbonne_u.devs_simulation.utils.StandardLogger;
import fr.sorbonne_u.exceptions.AssertionChecking;

@ModelExternalEvents(exported = { RefillWaterAspirateurClassique.class, SwitchOnAspirateurClassique.class,
		SwitchOffAspirateurClassique.class, SetHighAspirateurClassique.class, SetLowAspirateurClassique.class,
		ActivateMopAspirateurClassique.class, DeactivateMopAspirateurClassique.class })
public class AspirateurClassiqueSimpleUserModel extends AtomicES_Model {
	// -------------------------------------------------------------------------
	// Constants and variables
	// -------------------------------------------------------------------------

	private static final long serialVersionUID = 1L;
	/** URI du modèle ; suffit tant qu'il n'y a qu'une instance. */
	public static final String URI = AspirateurClassiqueSimpleUserModel.class.getSimpleName();
	/** si vrai, le modèle affiche ses actions. */
	public static boolean VERBOSE = false;

	/**
	 * durée moyenne entre deux actions pendant une utilisation, en heures (10
	 * minutes).
	 */
	protected static double STEP_MEAN_DURATION = 10.0 / 60.0;
	/** durée moyenne entre deux utilisations, en heures. */
	protected static double DELAY_MEAN_DURATION = 8.0;
	/** délai entre le remplissage du réservoir et l'allumage, en heures. */
	protected static double REFILL_TO_ON_DURATION = 1.0 / 60.0;
	/** probabilité de basculer la serpillière, à chaque action. */
	protected static double MOP_PROBABILITY = 0.25;
	/** probabilité de basculer la puissance, à chaque action. */
	protected static double POWER_PROBABILITY = 0.35;

	/** nom du paramètre de lancement pour {@code STEP_MEAN_DURATION}. */
	public static final String MEAN_STEP_RPNAME = "STEP_MEAN_DURATION";
	/** nom du paramètre de lancement pour {@code DELAY_MEAN_DURATION}. */
	public static final String MEAN_DELAY_RPNAME = "DELAY_MEAN_DURATION";

	/** générateur aléatoire (Apache Commons Math). */
	protected final RandomDataGenerator rg;

	/** l'état dans lequel l'utilisateur pense avoir laissé l'aspirateur. */
	protected boolean on;
	protected boolean high;
	protected boolean mop;
	/**
	 * nombre d'actions faites depuis l'allumage : l'utilisateur fait au moins une
	 * action avant de pouvoir éteindre.
	 */
	protected int actionsInSession;

	// -------------------------------------------------------------------------
	// Invariants
	// -------------------------------------------------------------------------

	/**
	 * renvoie vrai si les constantes du modèle sont cohérentes.
	 *
	 * @return vrai si les invariants statiques d'implémentation sont respectés.
	 */
	protected static boolean staticImplementationInvariants() {
		boolean ret = true;
		ret &= AssertionChecking.checkStaticImplementationInvariant(
				STEP_MEAN_DURATION > 0.0 && DELAY_MEAN_DURATION > 0.0 && REFILL_TO_ON_DURATION > 0.0,
				AspirateurClassiqueSimpleUserModel.class,
				"STEP_MEAN_DURATION > 0 && DELAY_MEAN_DURATION > 0 && " + "REFILL_TO_ON_DURATION > 0");
		ret &= AssertionChecking.checkStaticImplementationInvariant(
				MOP_PROBABILITY >= 0.0 && POWER_PROBABILITY >= 0.0 && MOP_PROBABILITY + POWER_PROBABILITY <= 1.0,
				AspirateurClassiqueSimpleUserModel.class, "0 <= MOP_PROBABILITY, POWER_PROBABILITY && somme <= 1");
		return ret;
	}

	protected static boolean implementationInvariants(AspirateurClassiqueSimpleUserModel instance) {
		assert instance != null : new NeoSim4JavaException("Precondition violation: instance != null");

		boolean ret = true;
		ret &= staticImplementationInvariants();
		ret &= AssertionChecking.checkImplementationInvariant(instance.rg != null,
				AspirateurClassiqueSimpleUserModel.class, instance, "rg != null");
		ret &= AssertionChecking.checkImplementationInvariant(instance.on || (!instance.high && !instance.mop),
				AspirateurClassiqueSimpleUserModel.class, instance, "!on implique !high && !mop");
		return ret;
	}

	// -------------------------------------------------------------------------
	// Constructors
	// -------------------------------------------------------------------------

	public AspirateurClassiqueSimpleUserModel(String uri, TimeUnit simulatedTimeUnit, AtomicSimulatorI simulationEngine)
			throws Exception {
		super(uri, simulatedTimeUnit, simulationEngine);

		this.rg = new RandomDataGenerator();
		this.getSimulationEngine().setLogger(new StandardLogger());

		assert implementationInvariants(this)
				: new NeoSim4JavaException("AspirateurClassiqueSimpleUserModel.implementationInvariants(this)");
	}

	// -------------------------------------------------------------------------
	// Le comportement de l'utilisateur
	// -------------------------------------------------------------------------

	/** un délai tiré au hasard autour de {@code mean} heures (au moins 1 min). */
	protected Time after(Time from, double mean) {
		double delay = Math.max(this.rg.nextGaussian(mean, mean / 3.0), 1.0 / 60.0);
		return from.add(new Duration(delay, this.getSimulatedTimeUnit()));
	}

	/**
	 * met à jour l'état que l'utilisateur croit avoir laissé, après l'événement
	 * {@code e} qu'il vient d'envoyer.
	 */
	protected void apply(EventI e) {
		if (e instanceof SwitchOnAspirateurClassique) {
			this.on = true;
			this.high = false;
			this.mop = false;
			this.actionsInSession = 0;
		} else if (e instanceof SwitchOffAspirateurClassique) {
			// comme le composant : éteindre ramène à l'état de repos
			this.on = false;
			this.high = false;
			this.mop = false;
		} else if (e instanceof SetHighAspirateurClassique) {
			this.high = true;
		} else if (e instanceof SetLowAspirateurClassique) {
			this.high = false;
		} else if (e instanceof ActivateMopAspirateurClassique) {
			this.mop = true;
		} else if (e instanceof DeactivateMopAspirateurClassique) {
			this.mop = false;
		}
	}

	/**
	 * choisit et programme l'action qui suit l'événement {@code current}, parmi
	 * celles qui sont possibles dans l'état laissé par cet événement.
	 */
	protected void generateNextEvent(EventI current) {
		this.apply(current);
		Time t = current.getTimeOfOccurrence();
		ES_EventI next;

		if (current instanceof SwitchOffAspirateurClassique) {
			// fin de l'utilisation : la prochaine commence plus tard, par le
			// remplissage du réservoir
			next = new RefillWaterAspirateurClassique(this.after(t, DELAY_MEAN_DURATION));
		} else if (current instanceof RefillWaterAspirateurClassique) {
			next = new SwitchOnAspirateurClassique(
					t.add(new Duration(REFILL_TO_ON_DURATION, this.getSimulatedTimeUnit())));
		} else {
			// l'aspirateur est allumé : une action au hasard ; juste après
			// l'allumage, l'utilisateur n'éteint pas tout de suite
			Time tn = this.after(t, STEP_MEAN_DURATION);
			double max = this.actionsInSession == 0 ? MOP_PROBABILITY + POWER_PROBABILITY : 1.0;
			double p = this.rg.nextUniform(0.0, max);
			this.actionsInSession++;
			if (p < MOP_PROBABILITY) {
				next = this.mop ? new DeactivateMopAspirateurClassique(tn) : new ActivateMopAspirateurClassique(tn);
			} else if (p < MOP_PROBABILITY + POWER_PROBABILITY) {
				next = this.high ? new SetLowAspirateurClassique(tn) : new SetHighAspirateurClassique(tn);
			} else {
				next = new SwitchOffAspirateurClassique(tn);
			}
		}
		this.scheduleEvent(next);
	}

	// -------------------------------------------------------------------------
	// DEVS simulation protocol
	// -------------------------------------------------------------------------

	@Override
	public void initialiseState(Time initialTime) {
		super.initialiseState(initialTime);

		this.rg.reSeedSecure();
		this.on = false;
		this.high = false;
		this.mop = false;
		this.actionsInSession = 0;

		this.scheduleEvent(
				new RefillWaterAspirateurClassique(this.after(this.getCurrentStateTime(), STEP_MEAN_DURATION)));
		// l'agenda a changé : il faut recalculer la prochaine action
		this.nextTimeAdvance = this.timeAdvance();
		this.timeOfNextEvent = this.getCurrentStateTime().add(this.getNextTimeAdvance());

		if (VERBOSE) {
			this.logMessage("simulation begins.");
		}
	}

	@Override
	public ArrayList<EventI> output() {
		EventI current = this.eventList.peek();
		if (current != null) {
			this.generateNextEvent(current);
			if (VERBOSE) {
				this.logMessage("output " + current);
			}
		}
		return super.output();
	}

	@Override
	public void endSimulation(Time endTime) {
		if (VERBOSE) {
			this.logMessage("simulation ends.");
		}
		super.endSimulation(endTime);
	}

	/**
	 * paramètres de lancement facultatifs.	 */
	@Override
	public void setSimulationRunParameters(Map<String, Object> simParams) throws MissingRunParameterException {
		super.setSimulationRunParameters(simParams);

		String name = ModelI.createRunParameterName(getURI(), MEAN_STEP_RPNAME);
		if (simParams.containsKey(name)) {
			STEP_MEAN_DURATION = (double) simParams.get(name);
		}
		name = ModelI.createRunParameterName(getURI(), MEAN_DELAY_RPNAME);
		if (simParams.containsKey(name)) {
			DELAY_MEAN_DURATION = (double) simParams.get(name);
		}
		assert implementationInvariants(this)
				: new NeoSim4JavaException("AspirateurClassiqueSimpleUserModel.implementationInvariants(this)");
	}
}
// -----------------------------------------------------------------------------
