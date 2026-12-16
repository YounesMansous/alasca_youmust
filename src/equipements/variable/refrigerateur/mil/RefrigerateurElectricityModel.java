package equipements.variable.refrigerateur.mil;

import java.util.ArrayList;
import java.util.concurrent.TimeUnit;
import equipements.variable.Refrigerateur;
import equipements.variable.Refrigerateur.RefrigerateurState;
import equipements.variable.RefrigerateurExternalControlI;
import equipements.variable.RefrigerateurMode;
import equipements.variable.refrigerateur.mil.events.Cool;
import equipements.variable.refrigerateur.mil.events.DoNotCool;
import equipements.variable.refrigerateur.mil.events.RefrigerateurEventI;
import equipements.variable.refrigerateur.mil.events.SetModeRefrigerateur;
import equipements.variable.refrigerateur.mil.events.SwitchOffRefrigerateur;
import equipements.variable.refrigerateur.mil.events.SwitchOnRefrigerateur;
import equipements.variable.refrigerateur.mil.events.SuspendRefrigerateur;
import equipements.variable.refrigerateur.mil.events.ResumeRefrigerateur;
import fr.sorbonne_u.components.hem2026e1.equipments.meter.ElectricMeterImplementationI;
import fr.sorbonne_u.components.hem2026e2.GlobalReportI;
import fr.sorbonne_u.components.hem2026e2.utils.Electricity;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.hioa.annotations.ExportedVariable;
import fr.sorbonne_u.devs_simulation.hioa.annotations.ModelExportedVariable;
import fr.sorbonne_u.devs_simulation.hioa.models.AtomicHIOA;
import fr.sorbonne_u.devs_simulation.hioa.models.vars.Value;
import fr.sorbonne_u.devs_simulation.models.annotations.ModelExternalEvents;
import fr.sorbonne_u.devs_simulation.models.events.Event;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.time.Duration;
import fr.sorbonne_u.devs_simulation.models.time.Time;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.AtomicSimulatorI;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.SimulationReportI;
import fr.sorbonne_u.devs_simulation.utils.AssertionChecking;
import fr.sorbonne_u.devs_simulation.utils.Pair;
import fr.sorbonne_u.devs_simulation.utils.StandardLogger;

// CORRECTION : ajout de Cool et DoNotCool.
// Pourquoi : un modele ne recoit QUE les evenements listes dans "imported".
// Sans eux, le frigo ne passerait jamais en refroidissement (COOLING).
@ModelExternalEvents(imported = {SwitchOnRefrigerateur.class,
		SwitchOffRefrigerateur.class,
		SetModeRefrigerateur.class,
		Cool.class,
		DoNotCool.class,
		SuspendRefrigerateur.class,
		ResumeRefrigerateur.class})
@ModelExportedVariable(name = "currentIntensity", type = Double.class)
@ModelExportedVariable(name = "currentCoolingPower", type = Double.class)
public class RefrigerateurElectricityModel extends AtomicHIOA implements RefrigerateurOperationI
{
	public RefrigerateurElectricityModel(String uri, TimeUnit simulatedTimeUnit,
						AtomicSimulatorI simulationEngine ) throws Exception
		{
			super(uri, simulatedTimeUnit, simulationEngine);
			
			this.ecoModeConsumption = Refrigerateur.ECO_POWER.getData();
			this.normalModeConsumption = Refrigerateur.NORMAL_POWER.getData();
			this.rapideModeConsumption = Refrigerateur.RAPIDE_POWER.getData();
			
			this.tension = Refrigerateur.TENSION.getData();
			
			this.getSimulationEngine().setLogger(new StandardLogger());

			assert RefrigerateurElectricityModel.implementationInvariants(this) :
					new NeoSim4JavaException("RefrigerateurElectricityModel.implementationInvariants(this)");
			
			assert RefrigerateurElectricityModel.invariants(this) :
					new NeoSim4JavaException("RefrigerateurElectricityModel.invariants(this)");
		}

	private static final long serialVersionUID = 1L;
	
	public static boolean VERBOSE = true;
	
	public static boolean DEBUG = false;
	
	public static final String URI = RefrigerateurElectricityModel.class.getSimpleName();

	protected RefrigerateurState currentState = Refrigerateur.INITIAL_STATE;
	
	protected RefrigerateurMode	currentMode = Refrigerateur.INITIAL_MODE;

	protected double ecoModeConsumption;

	protected double normalModeConsumption;

	protected double rapideModeConsumption;
	
	protected double				tension;
	
	protected boolean consumptionHasChanged = false;

	// vrai si le HEM a suspendu le frigo
	protected boolean suspended = false;

	protected double totalConsumption;

	public static final String ECO_MODE_CONSUMPTION_RPNAME = "ECO_MODE_CONSUMPTION";

	public static final String NORMAL_MODE_CONSUMPTION_RPNAME = "NORMAL_MODE_CONSUMPTION";

	public static final String RAPIDE_MODE_CONSUMPTION_RPNAME = "RAPIDE_MODE_CONSUMPTION";
	
	public static final String		TENSION_RPNAME = "TENSION";

	
	@ExportedVariable(type = Double.class)
	protected final Value<Double>	currentCoolingPower = new Value<Double>(this);
	
	@ExportedVariable(type = Double.class)
	protected final Value<Double>	currentIntensity = new Value<Double>(this);
	
	
	protected static boolean	staticImplementationInvariants()
	{
		boolean ret = true;
		return ret;
	}
	
	
	protected static boolean	implementationInvariants(
			RefrigerateurElectricityModel instance
			)
		{
			assert	instance != null :
					new NeoSim4JavaException("Precondition violation: "
							+ "instance != null");

			boolean ret = true;
			ret &= staticImplementationInvariants();
			ret &= AssertionChecking.checkImplementationInvariant(
					instance.ecoModeConsumption > 0.0,
					RefrigerateurElectricityModel.class,
					instance,
					"ecoModeConsumption > 0.0");
			ret &= AssertionChecking.checkImplementationInvariant(
					instance.normalModeConsumption > instance.ecoModeConsumption,
					RefrigerateurElectricityModel.class,
					instance,
					"normalModeConsumption > ecoModeConsumption");
			
			ret &= AssertionChecking.checkImplementationInvariant(
					instance.rapideModeConsumption > instance.normalModeConsumption,
					RefrigerateurElectricityModel.class,
					instance,
					"rapideModeConsumption > normalModeConsumption");
			ret &= AssertionChecking.checkImplementationInvariant(
						instance.currentState != null,
								RefrigerateurElectricityModel.class,
						instance,
						"currentState != null");
			ret &= AssertionChecking.checkImplementationInvariant(
						instance.totalConsumption >= 0.0,
								RefrigerateurElectricityModel.class,
						instance,
						"totalConsumption >= 0.0");
			ret &= AssertionChecking.checkImplementationInvariant(
						!instance.currentCoolingPower.isInitialised() ||
									instance.currentCoolingPower.getValue() >= 0.0,
											RefrigerateurElectricityModel.class,
						instance,
						"!currentCoolingPower.isInitialised() || "
								+ "currentCoolingPower.getValue() >= 0.0");
			ret &= AssertionChecking.checkImplementationInvariant(
						!instance.currentIntensity.isInitialised() ||
										instance.currentIntensity.getValue() >= 0.0,
												RefrigerateurElectricityModel.class,
						instance,
						"!currentIntensity.isInitialised() || "
								+ "currentIntensity.getValue() >= 0.0");
			return ret;
		}

	
	public static boolean	staticInvariants()
	{
		boolean ret = true;
		ret &= RefrigerateurSimulationConfigurationI.staticInvariants();
		ret &= AssertionChecking.checkStaticInvariant(
				URI != null && !URI.isEmpty(),
						RefrigerateurElectricityModel.class,
				"URI != null && !URI.isEmpty()");
		ret &= AssertionChecking.checkStaticInvariant(
				ECO_MODE_CONSUMPTION_RPNAME != null && !ECO_MODE_CONSUMPTION_RPNAME.isEmpty(),
				RefrigerateurElectricityModel.class, "ECO_MODE_CONSUMPTION_RPNAME != null && "
				+ "!ECO_MODE_CONSUMPTION_RPNAME.isEmpty()");
		ret &= AssertionChecking.checkStaticInvariant(
				NORMAL_MODE_CONSUMPTION_RPNAME != null && !NORMAL_MODE_CONSUMPTION_RPNAME.isEmpty(),
				RefrigerateurElectricityModel.class, "NORMAL_MODE_CONSUMPTION_RPNAME != null && "
				+ "!NORMAL_MODE_CONSUMPTION_RPNAME.isEmpty()");
		ret &= AssertionChecking.checkStaticInvariant(
				RAPIDE_MODE_CONSUMPTION_RPNAME != null &&
										!RAPIDE_MODE_CONSUMPTION_RPNAME.isEmpty(),
										RefrigerateurElectricityModel.class,
				"RAPIDE_MODE_CONSUMPTION_RPNAME != null && "
								+ "!RAPIDE_MODE_CONSUMPTION_RPNAME.isEmpty()");
		ret &= AssertionChecking.checkStaticInvariant(
				TENSION_RPNAME != null && !TENSION_RPNAME.isEmpty(),
						RefrigerateurElectricityModel.class,
				"TENSION_RPNAME != null && !TENSION_RPNAME.isEmpty()");
		return ret;
	}
	
	
	protected static boolean invariants(RefrigerateurElectricityModel instance)
	{
		assert	instance != null :
				new NeoSim4JavaException(
						"Precondition violation: instance != null");

		boolean ret = true;
		ret &= staticInvariants();
		return ret;
	}

	

	@Override
	public boolean isSuspended() {
		return this.suspended;
	}

	// ne change pas le courant : c'est le passage a l'etat ON qui le fait
	@Override
	public void setSuspended(boolean suspended) {
		this.suspended = suspended;
	}

	@Override
	public RefrigerateurState getState() {
		return this.currentState;
	}

	@Override
	public void setState(RefrigerateurState s)
	{
		RefrigerateurState old = this.currentState;
		this.currentState = s;
		if (old != s) {
			this.consumptionHasChanged = true;					
		}

		assert	RefrigerateurElectricityModel.implementationInvariants(this) :
				new NeoSim4JavaException(
						"RefrigerateurElectricityModel.implementationInvariants(this)");
		assert	RefrigerateurElectricityModel.invariants(this) :
				new NeoSim4JavaException(
						"RefrigerateurElectricityModel.invariants(this)");
	}

	// CORRECTION : setMode reprenait la logique de la hotte (setNewIntensity).
	// Pourquoi c'etait faux :
	//  - elle mettait la puissance du mode meme en ON sans refroidir,
	//    alors qu'en ON le frigo ne consomme que NOT_COOLING_POWER (5 W) ;
	//  - elle ne mettait pas a jour currentCoolingPower, que le modele de
	//    temperature lit pour savoir a quelle puissance on refroidit ;
	//  - l'assert exigeait ON, donc on ne pouvait pas changer de mode
	//    pendant COOLING.
	// Maintenant : on change le mode et la puissance de refroidissement ;
	// setCurrentCoolingPower met consumptionHasChanged a true, donc
	// timeAdvance renvoie 0 et la transition interne calcule le bon courant
	// selon l'etat (ON -> 5 W, COOLING -> puissance du mode, OFF -> 0).
	// setNewIntensity a ete supprimee : c'est la transition interne qui
	// calcule le courant.
	@Override
	public void setMode(RefrigerateurMode mode, Time currentTime)
	{
		assert	this.currentState != RefrigerateurState.OFF :
				new NeoSim4JavaException("currentState != RefrigerateurState.OFF");

		if (mode != this.currentMode) {
			this.currentMode = mode;
			this.setCurrentCoolingPower(
					Refrigerateur.getPower(mode).getData(), currentTime);
		}
	}

	public void setCurrentCoolingPower(double newPower, Time t)
	{
		assert	newPower >= 0.0 && newPower <= RefrigerateurExternalControlI.MAX_POWER_LEVEL.getData() :
				new NeoSim4JavaException(
						"Precondition violation: newPower >= 0.0 && "
						+ "newPower <= RefrigerateurExternalControlI.MAX_COOLING_POWER,"
						+ " but newPower = " + newPower);

		double oldPower = this.currentCoolingPower.getValue();
		this.currentCoolingPower.setNewValue(newPower, t);
		if (newPower != oldPower) {
			this.consumptionHasChanged = true;
		}

		assert	RefrigerateurElectricityModel.implementationInvariants(this) :
				new NeoSim4JavaException(
						"RefrigerateurElectricityModel.implementationInvariants(this)");
		assert	RefrigerateurElectricityModel.invariants(this) :
				new NeoSim4JavaException(
						"RefrigerateurElectricityModel.invariants(this)");
	}
	
	// CORRECTION : initialiseVariables() a ete supprimee.
	// Pourquoi : useFixpointInitialiseVariables() renvoie true, donc c'est
	// fixpointInitialiseVariables() qui initialise les deux variables
	// exportees. initialiseVariables() faisait doublon (le radiateur ne l'a pas).

	@Override
	public void initialiseState(Time initialTime)
	{
		super.initialiseState(initialTime);

		this.currentState = Refrigerateur.INITIAL_STATE;
		this.currentMode = Refrigerateur.INITIAL_MODE;
		this.suspended = false;
		this.consumptionHasChanged = false;
		this.totalConsumption = 0.0;

		if (VERBOSE) {
			this.logMessage("simulation begins.");
		}

		assert	RefrigerateurElectricityModel.implementationInvariants(this) :
				new NeoSim4JavaException(
						"RefrigerateurElectricityModel.implementationInvariants(this)");
		assert	RefrigerateurElectricityModel.invariants(this) :
				new NeoSim4JavaException(
						"RefrigerateurElectricityModel.invariants(this)");
	}
	
	@Override
	public boolean		useFixpointInitialiseVariables()
	{
		return true;
	}

	
	@Override
	public Pair<Integer, Integer> fixpointInitialiseVariables()
	{
		Pair<Integer, Integer> ret = null;

		if (!this.currentIntensity.isInitialised() ||
								!this.currentCoolingPower.isInitialised()) {

			this.currentIntensity.initialise(0.0);
			// CORRECTION : on mettait MAX_POWER_LEVEL (150 W).
			// Pourquoi c'etait faux : le frigo demarre en mode INITIAL_MODE
			// (NORMAL = 100 W) ; la puissance doit correspondre au mode.
			this.currentCoolingPower.initialise(
					Refrigerateur.getPower(Refrigerateur.INITIAL_MODE).getData());

			if (VERBOSE) {
				StringBuffer sb = new StringBuffer("new consumption: ");
				sb.append(this.currentIntensity.getValue());
				sb.append(" ");
				sb.append(ElectricMeterImplementationI.POWER_UNIT);
				sb.append(" at ");
				sb.append(this.currentIntensity.getTime());
				sb.append(" seconds.");
				this.logMessage(sb.toString());
			}

			ret = new Pair<>(2, 0);
		} else {
			ret = new Pair<>(0, 0);
		}

		assert	RefrigerateurElectricityModel.implementationInvariants(this) :
				new NeoSim4JavaException(
						"RefrigerateurElectricityModel.implementationInvariants(this)");
		assert	RefrigerateurElectricityModel.invariants(this) :
				new NeoSim4JavaException(
						"RefrigerateurElectricityModel.invariants(this)");
		return ret;
	}

	@Override
	public ArrayList<EventI> output()
	{
		return null;
	}
	
	@Override
	public Duration timeAdvance()
	{
		Duration ret = null;

		if (this.consumptionHasChanged) {
			this.consumptionHasChanged = false;
			ret = Duration.zero(this.getSimulatedTimeUnit());
		} else {
			ret = Duration.INFINITY;
		}

		assert	RefrigerateurElectricityModel.implementationInvariants(this) :
				new NeoSim4JavaException(
						"RefrigerateurElectricityModel.implementationInvariants(this)");
		assert	RefrigerateurElectricityModel.invariants(this) :
				new NeoSim4JavaException(
						"RefrigerateurElectricityModel.invariants(this)");

		return ret;
	}

	@Override
	public void userDefinedInternalTransition(Duration elapsedTime)
	{
		super.userDefinedInternalTransition(elapsedTime);

		Time t = this.getCurrentStateTime();
		if (this.currentState == RefrigerateurState.ON) {
			this.currentIntensity.setNewValue(RefrigerateurExternalControlI.NOT_COOLING_POWER.getData()/
									RefrigerateurExternalControlI.TENSION.getData(), t);
		} else if (this.currentState == RefrigerateurState.COOLING) {
			this.currentIntensity.setNewValue(
					this.currentCoolingPower.getValue()/
					RefrigerateurExternalControlI.TENSION.getData(), t);
		} else {
			assert	this.currentState == RefrigerateurState.OFF;
			this.currentIntensity.setNewValue(0.0, t);
		}

		if (VERBOSE) {
			StringBuffer sb = new StringBuffer("new consumption: ");
			sb.append(this.currentIntensity.getValue());
			sb.append(" ");
			sb.append(ElectricMeterImplementationI.POWER_UNIT);
			sb.append(" at ");
			sb.append(this.currentIntensity.getTime());
			sb.append(".");
			this.logMessage(sb.toString());
		}

		assert	RefrigerateurElectricityModel.implementationInvariants(this) :
				new NeoSim4JavaException(
						"RefrigerateurElectricityModel.implementationInvariants(this)");
		assert	RefrigerateurElectricityModel.invariants(this) :
				new NeoSim4JavaException(
						"RefrigerateurElectricityModel.invariants(this)");
	}

	// CORRECTION : cette methode manquait.
	// Pourquoi : c'est elle qui recoit un evenement externe (SwitchOn, Cool...).
	// Sans elle, les evenements arrivent mais ne sont jamais executes :
	// le frigo resterait OFF et la consommation totale vaudrait 0.
	// Ordre important : on ajoute d'abord l'energie consommee depuis le
	// dernier changement (avec l'ANCIEN courant), puis on execute l'evenement.
	@Override
	public void userDefinedExternalTransition(Duration elapsedTime)
	{
		super.userDefinedExternalTransition(elapsedTime);

		// les evenements recus a cet instant ; ici il y en a exactement un
		ArrayList<EventI> currentEvents = this.getStoredEventAndReset();
		assert	currentEvents != null && currentEvents.size() == 1;

		Event ce = (Event) currentEvents.get(0);
		assert	ce instanceof RefrigerateurEventI;

		// energie consommee pendant elapsedTime avec le courant actuel
		this.totalConsumption +=
				Electricity.computeConsumption(
						elapsedTime,
						RefrigerateurExternalControlI.TENSION.getData() *
											this.currentIntensity.getValue());

		if (VERBOSE) {
			StringBuffer sb = new StringBuffer("execute the external event: ");
			sb.append(ce.eventAsString());
			sb.append(".");
			this.logMessage(sb.toString());
		}

		// l'evenement appelle setState ou setMode ; si l'etat change,
		// consumptionHasChanged passe a true et la transition interne
		// immediate met a jour le courant
		ce.executeOn(this);

		assert	RefrigerateurElectricityModel.implementationInvariants(this) :
				new NeoSim4JavaException(
						"RefrigerateurElectricityModel.implementationInvariants(this)");
		assert	RefrigerateurElectricityModel.invariants(this) :
				new NeoSim4JavaException(
						"RefrigerateurElectricityModel.invariants(this)");
	}

	@Override
	public void			endSimulation(Time endTime)
	{
		Duration d = endTime.subtract(this.getCurrentStateTime());
		this.totalConsumption +=
				Electricity.computeConsumption(
						d,
						RefrigerateurExternalControlI.TENSION.getData() *
											this.currentIntensity.getValue());

		if (VERBOSE) {
			this.logMessage("simulation ends.");
		}
		super.endSimulation(endTime);
	}
	
	public static class RefrigerateurElectricityReport implements	SimulationReportI, GlobalReportI
	{
		private static final long serialVersionUID = 1L;
		protected String	modelURI;
		protected double	totalConsumption; // in kwh


		public			RefrigerateurElectricityReport(
			String modelURI,
			double totalConsumption
			)
		{
			super();
			this.modelURI = modelURI;
			this.totalConsumption = totalConsumption;
		}

		@Override
		public String	getModelURI()
		{
			return this.modelURI;
		}

		@Override
		public String	printout(String indent)
		{
			StringBuffer ret = new StringBuffer(indent);
			ret.append("---\n");
			ret.append(indent);
			ret.append('|');
			ret.append(this.modelURI);
			ret.append(" report\n");
			ret.append(indent);
			ret.append('|');
			ret.append("total consumption in kwh = ");
			ret.append(this.totalConsumption);
			ret.append(".\n");
			ret.append(indent);
			ret.append("---\n");
			return ret.toString();
		}

		// Comme la hotte : sans toString, le lanceur affiche seulement
		// l'adresse de l'objet au lieu de la consommation.
		@Override
		public String	toString()
		{
			return this.printout("");
		}
	}
	
	@Override
	public SimulationReportI	getFinalReport()
	{
		return new RefrigerateurElectricityReport(this.getURI(), this.totalConsumption);
	}

}
