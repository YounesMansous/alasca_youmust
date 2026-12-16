package equipements.variable.refrigerateur.mil;

import java.util.ArrayList;
import java.util.Formatter;
import java.util.concurrent.TimeUnit;

import equipements.variable.Refrigerateur;
import equipements.variable.Refrigerateur.RefrigerateurState;
import equipements.variable.RefrigerateurExternalControlI;
import equipements.variable.RefrigerateurMode;
import equipements.variable.refrigerateur.mil.events.Cool;
import equipements.variable.refrigerateur.mil.events.DoNotCool;
import equipements.variable.refrigerateur.mil.events.RefrigerateurEventI;
import equipements.variable.refrigerateur.mil.events.SwitchOffRefrigerateur;
import equipements.variable.refrigerateur.mil.events.SwitchOnRefrigerateur;
import equipements.variable.refrigerateur.mil.events.SuspendRefrigerateur;
import equipements.variable.refrigerateur.mil.events.ResumeRefrigerateur;
import fr.sorbonne_u.components.hem2026e2.GlobalReportI;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.hioa.annotations.ExportedVariable;
import fr.sorbonne_u.devs_simulation.hioa.annotations.ImportedVariable;
import fr.sorbonne_u.devs_simulation.hioa.annotations.ModelExportedVariable;
import fr.sorbonne_u.devs_simulation.hioa.annotations.ModelImportedVariable;
import fr.sorbonne_u.devs_simulation.hioa.models.AtomicHIOA;
import fr.sorbonne_u.devs_simulation.hioa.models.vars.DerivableValue;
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

// SwitchOnRefrigerateur ajoute : ce modele demarre OFF, et Cool verifie
// que l'etat est ON. Sans SwitchOn, l'etat resterait OFF ici et Cool
// echouerait. (Le radiateur contourne ca en demarrant ON.)
@ModelExternalEvents(imported = {SwitchOnRefrigerateur.class,
		 SwitchOffRefrigerateur.class,
		 Cool.class,
		 DoNotCool.class,
		 SuspendRefrigerateur.class,
		 ResumeRefrigerateur.class})
@ModelImportedVariable(name = "externalTemperature", type = Double.class)
@ModelImportedVariable(name = "currentCoolingPower", type = Double.class)
@ModelExportedVariable(name = "currentTemperature", type = Double.class)
public class RefrigerateurInternalTemperatureModel extends AtomicHIOA implements RefrigerateurOperationI{

	
	private static final long		serialVersionUID = 1L;

	
	public static String URI = RefrigerateurInternalTemperatureModel.class.getSimpleName();

	public static boolean		VERBOSE = false;

	public static boolean		DEBUG = false;
	

	public static double		INITIAL_TEMPERATURE = 4.0;

	protected static double 	INSULATION_TRANSFER_CONSTANT = 50.0;


	// 4.0 et non 40.0 comme le radiateur : avec 40, en mode ECO (50 W)
	// le froid produit (-0,2 C/h) etait plus faible que la chaleur qui
	// entre (+0,32 C/h) : le frigo se rechauffait meme en COOLING.
	// Avec 4.0, a 4 C : ECO -1,7 C/h, NORMAL -3,7 C/h, RAPIDE -5,7 C/h.
	protected static double		MIN_COOLING_TRANSFER_CONSTANT = 4.0;

	protected static double		STANDARD_COOLING_TEMP = -20.0;

	protected static double		TEMPERATURE_UPDATE_TOLERANCE = 0.0001;

	protected static double		POWER_COOL_TRANSFER_TOLERANCE = 0.0001;

	protected static double		STEP = 60.0/3600.0;	// 60 seconds
	
	protected RefrigerateurState currentState = Refrigerateur.INITIAL_STATE;

	// vrai si le HEM a suspendu le frigo
	protected boolean suspended = false;
	
	protected final Duration	integrationStep;

	protected double			temperatureAcc;

	protected Time				start;

	protected double			meanTemperature;

	protected final Formatter	fmt = new Formatter();

	
	@ImportedVariable(type = Double.class)
	protected Value<Double> externalTemperature;

	@ImportedVariable(type = Double.class)
	protected Value<Double> currentCoolingPower;

	@ExportedVariable(type = Double.class)
	protected final DerivableValue<Double>	currentTemperature = new DerivableValue<Double>(this);
	
	protected static boolean	staticImplementationInvariants()
	{
		boolean ret = true;
		ret &= AssertionChecking.checkStaticImplementationInvariant(
				TEMPERATURE_UPDATE_TOLERANCE >= 0.0,
						RefrigerateurInternalTemperatureModel.class,
				"TEMPERATURE_UPDATE_TOLERANCE >= 0.0");
		ret &= AssertionChecking.checkStaticImplementationInvariant(
				POWER_COOL_TRANSFER_TOLERANCE >= 0.0,
						RefrigerateurInternalTemperatureModel.class,
				"POWER_COOL_TRANSFER_TOLERANCE >= 0.0");
		ret &= AssertionChecking.checkStaticImplementationInvariant(
				INSULATION_TRANSFER_CONSTANT > 0.0,
				RefrigerateurInternalTemperatureModel.class,
				"INSULATION_TRANSFER_CONSTANT > 0.0");
		ret &= AssertionChecking.checkStaticImplementationInvariant(
				MIN_COOLING_TRANSFER_CONSTANT > 0.0,
				RefrigerateurInternalTemperatureModel.class,
				"MIN_COOLING_TRANSFER_CONSTANT > 0.0");
		ret &= AssertionChecking.checkStaticImplementationInvariant(
				STEP > 0.0,
				RefrigerateurInternalTemperatureModel.class,
				"STEP > 0.0");
		return ret;
	}
	
	protected static boolean implementationInvariants(RefrigerateurInternalTemperatureModel instance)
		{
			assert	instance != null :
					new NeoSim4JavaException("Precondition violation: "
							+ "instance != null");

			boolean ret = true;
			ret &= staticImplementationInvariants();
			ret &= AssertionChecking.checkImplementationInvariant(
					instance.currentState != null,
							RefrigerateurInternalTemperatureModel.class,
					instance,
					"currentState != null");
			ret &= AssertionChecking.checkImplementationInvariant(
					instance.integrationStep.getSimulatedDuration() > 0.0,
					RefrigerateurInternalTemperatureModel.class,
					instance,
					"integrationStep.getSimulatedDuration() > 0.0");
			ret &= AssertionChecking.checkImplementationInvariant(
					!instance.isStateInitialised() || instance.start != null,
							RefrigerateurInternalTemperatureModel.class,
					instance,
					"!isStateInitialised() || start != null");
			ret &= AssertionChecking.checkImplementationInvariant(
					instance.currentCoolingPower == null ||
						(!instance.currentCoolingPower.isInitialised() ||
									instance.currentCoolingPower.getValue() >= 0.0),
						RefrigerateurInternalTemperatureModel.class,
					instance,
					"currentCoolingPower == null || "
					+ "(!currentCoolingPower.isInitialised() || "
					+ "currentCoolingPower.getValue() >= 0.0)");
			ret &= AssertionChecking.checkImplementationInvariant(
					instance.currentTemperature != null,
							RefrigerateurInternalTemperatureModel.class,
					instance,
					"currentTemperature != null");
			return ret;
		}
	
	
	public static boolean	staticInvariants()
	{
		boolean ret = true;
		ret &= RefrigerateurSimulationConfigurationI.staticInvariants();
		ret &= AssertionChecking.checkStaticInvariant(
				URI != null && !URI.isEmpty(),
						RefrigerateurInternalTemperatureModel.class,
				"URI != null && !URI.isEmpty()");
		return ret;
	}
	
	protected static boolean invariants(RefrigerateurInternalTemperatureModel instance)
		{
			assert	instance != null :
					new NeoSim4JavaException(
							"Precondition violation: instance != null");

			boolean ret = true;
			ret &= staticInvariants();
			return ret;
		}
	
	public RefrigerateurInternalTemperatureModel(String uri, TimeUnit simulatedTimeUnit,
			AtomicSimulatorI simulationEngine) throws Exception
	{
		super(uri, simulatedTimeUnit, simulationEngine);

		this.integrationStep = new Duration(STEP, simulatedTimeUnit);
		this.getSimulationEngine().setLogger(new StandardLogger());

		assert	RefrigerateurInternalTemperatureModel.implementationInvariants(this) :
				new NeoSim4JavaException(
						"RefrigerateurTemperatureModel.implementationInvariants(this)");
		assert	RefrigerateurInternalTemperatureModel.invariants(this) :
				new NeoSim4JavaException(
						"RefrigerateurTemperatureModel.implementationInvariants(this)");
	}

	@Override
	public Duration timeAdvance() {

		return this.integrationStep;
	}

	@Override
	public boolean isSuspended() {
		return this.suspended;
	}

	// la temperature depend seulement de l'etat (ON ou COOLING)
	@Override
	public void setSuspended(boolean suspended) {
		this.suspended = suspended;
	}

	@Override
	public RefrigerateurState getState() {

		return this.currentState;
	}

	@Override
	public void setState(RefrigerateurState s) {
		this.currentState = s;

		assert	RefrigerateurInternalTemperatureModel.implementationInvariants(this) :
				new NeoSim4JavaException(
						"RefrigerateurTemperatureModel.implementationInvariants(this)");
		assert	RefrigerateurInternalTemperatureModel.invariants(this) :
				new NeoSim4JavaException(
						"RefrigerateurTemperatureModel.implementationInvariants(this)");		
	}
	
	protected double	currentCoolTransfertConstant()
	{
		// the power gets lower, what is physically awaited.
		double c = 1.0/(MIN_COOLING_TRANSFER_CONSTANT *
				RefrigerateurExternalControlI.MAX_POWER_LEVEL.getData());
		return 1.0/(c*this.currentCoolingPower.getValue());
	}

	protected double	computeDerivatives(Double current)
	{
		double currentTempDerivative = 0.0;
		if (this.currentState == RefrigerateurState.COOLING) {

			if (this.currentCoolingPower.getValue() >
												POWER_COOL_TRANSFER_TOLERANCE) {
				currentTempDerivative =
						(STANDARD_COOLING_TEMP - current)/
											this.currentCoolTransfertConstant();
			}
		}

		
		Time t = this.getCurrentStateTime();
		currentTempDerivative +=
				(this.externalTemperature.evaluateAt(t) - current)/
												INSULATION_TRANSFER_CONSTANT;

		return currentTempDerivative;
	}
	
	protected double	computeNewTemperature(double deltaT)
	{
		Time t = this.currentTemperature.getTime();
		double oldTemp = this.currentTemperature.evaluateAt(t);
		double newTemp;

		if (deltaT > TEMPERATURE_UPDATE_TOLERANCE) {
			// update the room temperature using the Euler integration of the
			// differential equation
			double derivative = this.currentTemperature.getFirstDerivative();
			newTemp = oldTemp + derivative*deltaT;
		} else {
			newTemp = oldTemp;
		}

		// accumulate the temperature*time to compute the mean temperature
		this.temperatureAcc += ((oldTemp + newTemp)/2.0) * deltaT;
		return newTemp;
	}
	
	@Override
	public void			initialiseState(Time initialTime)
	{
		this.temperatureAcc = 0.0;
		this.start = initialTime;
		this.suspended = false;

		if (VERBOSE) {
			this.logMessage("simulation begins.");
		}

		super.initialiseState(initialTime);

		assert	RefrigerateurInternalTemperatureModel.implementationInvariants(this) :
				new NeoSim4JavaException(
						"RefrigerateurTemperatureModel.implementationInvariants(this)");
		assert	RefrigerateurInternalTemperatureModel.invariants(this) :
				new NeoSim4JavaException(
						"RefrigerateurTemperatureModel.implementationInvariants(this)");
	}

	@Override
	public boolean		useFixpointInitialiseVariables()
	{
		return true;
	}

	// La temperature initiale ne peut etre calculee que lorsque la
	// temperature exterieure (importee) est deja initialisee : sa derivee
	// en depend. Tant que ce n'est pas le cas, on repond "pas encore
	// initialisee" et le simulateur rappellera cette methode.
	@Override
	public Pair<Integer, Integer>	fixpointInitialiseVariables()
	{
		int justInitialised = 0;
		int notInitialisedYet = 0;

		if (!this.currentTemperature.isInitialised() &&
									this.externalTemperature.isInitialised()) {
			double derivative = this.computeDerivatives(INITIAL_TEMPERATURE);
			this.currentTemperature.initialise(INITIAL_TEMPERATURE, derivative);
			justInitialised++;
			if (VERBOSE) {
				StringBuffer message = new StringBuffer();
				message.append("initialising the current temperature at ");
				message.append(this.currentTemperature.getValue());
				this.logMessage(message.toString());
			}
		} else if (!this.currentTemperature.isInitialised()) {
			notInitialisedYet++;
		}

		assert	RefrigerateurInternalTemperatureModel.implementationInvariants(this) :
				new NeoSim4JavaException(
						"RefrigerateurTemperatureModel.implementationInvariants(this)");
		assert	RefrigerateurInternalTemperatureModel.invariants(this) :
				new NeoSim4JavaException(
						"RefrigerateurTemperatureModel.invariants(this)");

		return new Pair<>(justInitialised, notInitialisedYet);
	}

	// Ce modele n'envoie aucun evenement.
	@Override
	public ArrayList<EventI>	output()
	{
		return null;
	}

	// Toutes les 60 s (timeAdvance) : on calcule la nouvelle temperature
	// avec la methode d'Euler, puis la nouvelle derivee.
	@Override
	public void			userDefinedInternalTransition(Duration elapsedTime)
	{
		double newTemp =
				this.computeNewTemperature(elapsedTime.getSimulatedDuration());
		double newDerivative = this.computeDerivatives(newTemp);
		this.currentTemperature.setNewValue(
						newTemp,
						newDerivative,
						new Time(this.getCurrentStateTime().getSimulatedTime(),
								 this.getSimulatedTimeUnit()));

		if (VERBOSE) {
			String mark = this.currentState == RefrigerateurState.COOLING ?
														" (cooling)" : " (-------)";
			StringBuffer message = new StringBuffer("internal transition ");
			message.append(
				(new Formatter()).format(
						"%f",
						this.currentTemperature.getTime().getSimulatedTime()));
			message.append(mark);
			message.append(" : ");
			message.append(
				(new Formatter()).format(
						"%f",
						this.currentTemperature.getValue()));
			this.logMessage(message.toString());
		}

		super.userDefinedInternalTransition(elapsedTime);

		assert	RefrigerateurInternalTemperatureModel.implementationInvariants(this) :
				new NeoSim4JavaException(
						"RefrigerateurTemperatureModel.implementationInvariants(this)");
		assert	RefrigerateurInternalTemperatureModel.invariants(this) :
				new NeoSim4JavaException(
						"RefrigerateurTemperatureModel.invariants(this)");
	}

	// Un evenement arrive (SwitchOff, Cool, DoNotCool) :
	// 1. on calcule la temperature jusqu'a maintenant avec l'ANCIEN etat ;
	// 2. on execute l'evenement (il change l'etat) ;
	// 3. on recalcule la derivee avec le NOUVEL etat.
	@Override
	public void			userDefinedExternalTransition(Duration elapsedTime)
	{
		ArrayList<EventI> currentEvents = this.getStoredEventAndReset();
		assert	currentEvents != null && currentEvents.size() == 1;

		Event ce = (Event) currentEvents.get(0);
		assert	ce instanceof RefrigerateurEventI;

		if (VERBOSE) {
			StringBuffer sb = new StringBuffer("executing the external event: ");
			sb.append(ce.eventAsString());
			sb.append(".");
			this.logMessage(sb.toString());
		}

		double newTemp =
				this.computeNewTemperature(elapsedTime.getSimulatedDuration());
		ce.executeOn(this);
		double newDerivative = this.computeDerivatives(newTemp);
		this.currentTemperature.setNewValue(
					newTemp,
					newDerivative,
					new Time(this.getCurrentStateTime().getSimulatedTime()
										+ elapsedTime.getSimulatedDuration(),
							 this.getSimulatedTimeUnit()));

		super.userDefinedExternalTransition(elapsedTime);

		assert	RefrigerateurInternalTemperatureModel.implementationInvariants(this) :
				new NeoSim4JavaException(
						"RefrigerateurTemperatureModel.implementationInvariants(this)");
		assert	RefrigerateurInternalTemperatureModel.invariants(this) :
				new NeoSim4JavaException(
						"RefrigerateurTemperatureModel.invariants(this)");
	}

	// Temperature moyenne = somme (temperature x duree) / duree totale.
	@Override
	public void			endSimulation(Time endTime)
	{
		this.meanTemperature =
				this.temperatureAcc/
						endTime.subtract(this.start).getSimulatedDuration();

		if (VERBOSE) {
			this.logMessage("simulation ends.");
		}
		super.endSimulation(endTime);
	}

	public static class		RefrigerateurTemperatureReport
	implements	SimulationReportI, GlobalReportI
	{
		private static final long serialVersionUID = 1L;
		protected String	modelURI;
		protected double	meanTemperature;

		public			RefrigerateurTemperatureReport(
			String modelURI,
			double meanTemperature
			)
		{
			super();
			this.modelURI = modelURI;
			this.meanTemperature = meanTemperature;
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
			ret.append("mean temperature = ");
			ret.append((new Formatter()).format("%f", this.meanTemperature));
			ret.append(".\n");
			ret.append(indent);
			ret.append("---\n");
			return ret.toString();
		}

		// Pour que le lanceur affiche la temperature moyenne.
		@Override
		public String	toString()
		{
			return this.printout("");
		}
	}

	@Override
	public SimulationReportI	getFinalReport()
	{
		return new RefrigerateurTemperatureReport(this.getURI(),
												  this.meanTemperature);
	}
	
	
	@Override
	public void setMode(RefrigerateurMode refrigerateurMode, Time currentTime) {
		// Rien a faire ici : setMode est dans RefrigerateurOperationI, donc
		// la methode doit exister. Mais l'evenement SetModeRefrigerateur
		// n'est pas importe par ce modele : le changement de mode arrive
		// par la variable importee currentCoolingPower, mise a jour par
		// le modele electrique.
		
	}

}
