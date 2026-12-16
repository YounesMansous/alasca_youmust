package equipements.meter.mil;

import java.util.ArrayList;
import java.util.concurrent.TimeUnit;

import fr.sorbonne_u.components.hem2026e1.equipments.meter.ElectricMeter;
import fr.sorbonne_u.components.hem2026e1.equipments.meter.ElectricMeterImplementationI;
import fr.sorbonne_u.components.hem2026e2.GlobalReportI;
import fr.sorbonne_u.components.hem2026e2.utils.Electricity;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.hioa.annotations.ImportedVariable;
import fr.sorbonne_u.devs_simulation.hioa.annotations.InternalVariable;
import fr.sorbonne_u.devs_simulation.hioa.annotations.ModelImportedVariable;
import fr.sorbonne_u.devs_simulation.hioa.annotations.ModelImportedVariables;
import fr.sorbonne_u.devs_simulation.hioa.models.AtomicHIOA;
import fr.sorbonne_u.devs_simulation.hioa.models.vars.Value;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.time.Duration;
import fr.sorbonne_u.devs_simulation.models.time.Time;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.AtomicSimulatorI;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.SimulationReportI;
import fr.sorbonne_u.devs_simulation.utils.AssertionChecking;
import fr.sorbonne_u.devs_simulation.utils.Pair;
import fr.sorbonne_u.devs_simulation.utils.StandardLogger;

// Compteur de la maison : il additionne le courant de chaque appareil
// et cumule l'energie consommee. Version simplifiee de celui du prof :
// seulement la consommation (pas de panneaux, batteries ni generateur).
// Pour ajouter le cafe : une variable importee de plus, ajoutee dans
// computeTotalIntensity et dans fixpointInitialiseVariables.
@ModelImportedVariables(
	{@ModelImportedVariable(name = "currentHotteIntensity",
							type = Double.class),
	 @ModelImportedVariable(name = "currentRefrigerateurIntensity",
							type = Double.class)
	})
public class ElectricMeterElectricityModel extends AtomicHIOA
{
	private static final long	serialVersionUID = 1L;

	public static final String	URI = ElectricMeterElectricityModel.class.getSimpleName();

	public static boolean			VERBOSE = false;

	public static boolean			DEBUG = false;

	protected static final double	TOLERANCE  = 1.0e-08;

	// le compteur relit les courants toutes les 60 secondes
	protected static final double	STEP = 60.0/3600.0;

	protected final Duration		evaluationStep;

	protected ElectricMeterElectricityReport	finalReport;

	@ImportedVariable(type = Double.class)
	protected Value<Double>			currentHotteIntensity;

	@ImportedVariable(type = Double.class)
	protected Value<Double>			currentRefrigerateurIntensity;

	// courant total de la maison (somme des appareils)
	@InternalVariable(type = Double.class)
	protected final Value<Double>	currentIntensity = new Value<Double>(this);

	// energie consommee depuis le debut, en kWh
	@InternalVariable(type = Double.class)
	protected final Value<Double>	cumulativeConsumption = new Value<Double>(this);


	protected static boolean	implementationInvariants(ElectricMeterElectricityModel instance)
	{
		assert	instance != null :
				new NeoSim4JavaException("Precondition violation: "
						+ "instance != null");

		boolean ret = true;
		ret &= AssertionChecking.checkImplementationInvariant(
				STEP > 0.0,
				ElectricMeterElectricityModel.class,
				instance,
				"STEP > 0.0");
		ret &= AssertionChecking.checkImplementationInvariant(
				instance.currentHotteIntensity == null ||
					!instance.currentHotteIntensity.isInitialised() ||
						instance.currentHotteIntensity.getValue() >= 0.0,
				ElectricMeterElectricityModel.class,
				instance,
				"currentHotteIntensity == null || "
				+ "!currentHotteIntensity.isInitialised() || "
				+ "currentHotteIntensity.getValue() >= 0.0");
		ret &= AssertionChecking.checkImplementationInvariant(
				instance.currentRefrigerateurIntensity == null ||
					!instance.currentRefrigerateurIntensity.isInitialised() ||
						instance.currentRefrigerateurIntensity.getValue() >= 0.0,
				ElectricMeterElectricityModel.class,
				instance,
				"currentRefrigerateurIntensity == null || "
				+ "!currentRefrigerateurIntensity.isInitialised() || "
				+ "currentRefrigerateurIntensity.getValue() >= 0.0");
		ret &= AssertionChecking.checkImplementationInvariant(
				!instance.currentIntensity.isInitialised() ||
							instance.currentIntensity.getValue() >= 0.0,
				ElectricMeterElectricityModel.class,
				instance,
				"!currentIntensity.isInitialised() || "
				+ "currentIntensity.getValue() >= 0.0");
		ret &= AssertionChecking.checkImplementationInvariant(
				!instance.cumulativeConsumption.isInitialised() ||
							instance.cumulativeConsumption.getValue() >= 0.0,
				ElectricMeterElectricityModel.class,
				instance,
				"!cumulativeConsumption.isInitialised() || "
				+ "cumulativeConsumption.getValue() >= 0.0");
		return ret;
	}

	protected static boolean	staticInvariants()
	{
		boolean ret = true;
		ret &= AssertionChecking.checkStaticInvariant(
				URI != null && !URI.isEmpty(),
				ElectricMeterElectricityModel.class,
				"URI != null && !URI.isEmpty()");
		return ret;
	}

	protected static boolean	invariants(ElectricMeterElectricityModel instance)
	{
		assert	instance != null :
				new NeoSim4JavaException("Precondition violation: "
						+ "instance != null");

		boolean ret = true;
		ret &= staticInvariants();
		return ret;
	}

	public ElectricMeterElectricityModel(String uri, TimeUnit simulatedTimeUnit,
			AtomicSimulatorI simulationEngine) throws Exception
	{
		super(uri, simulatedTimeUnit, simulationEngine);

		this.evaluationStep = new Duration(STEP, this.getSimulatedTimeUnit());
		this.getSimulationEngine().setLogger(new StandardLogger());

		assert	ElectricMeterElectricityModel.implementationInvariants(this) :
				new NeoSim4JavaException(
						"ElectricMeterElectricityModel.implementationInvariants(this)");
		assert	ElectricMeterElectricityModel.invariants(this) :
				new NeoSim4JavaException(
						"ElectricMeterElectricityModel.invariants(this)");
	}

	// ajoute l'energie consommee pendant d avec le courant total actuel
	protected void		updateCumulativeConsumption(Duration d)
	{
		double c = this.cumulativeConsumption.getValue();
		c += Electricity.computeConsumption(
				d,
				ElectricMeter.TENSION.getData()*this.currentIntensity.getValue());
		Time t = this.cumulativeConsumption.getTime().add(d);
		this.cumulativeConsumption.setNewValue(c, t);
	}

	// courant total = somme des courants des appareils
	protected double	computeTotalIntensity()
	{
		return this.currentHotteIntensity.getValue()
					+ this.currentRefrigerateurIntensity.getValue();
	}

	@Override
	public boolean		useFixpointInitialiseVariables()
	{
		return true;
	}

	// on attend que les courants des appareils soient initialises
	@Override
	public Pair<Integer, Integer>	fixpointInitialiseVariables()
	{
		int justInitialised = 0;
		int notInitialisedYet = 0;

		if (!this.currentIntensity.isInitialised()
				&& this.currentHotteIntensity.isInitialised()
				&& this.currentRefrigerateurIntensity.isInitialised()) {
			this.currentIntensity.initialise(this.computeTotalIntensity());
			this.cumulativeConsumption.initialise(0.0);
			justInitialised += 2;
		} else if (!this.currentIntensity.isInitialised()) {
			notInitialisedYet += 2;
		}

		assert	ElectricMeterElectricityModel.implementationInvariants(this) :
				new NeoSim4JavaException(
						"ElectricMeterElectricityModel.implementationInvariants(this)");
		assert	ElectricMeterElectricityModel.invariants(this) :
				new NeoSim4JavaException(
						"ElectricMeterElectricityModel.invariants(this)");

		return new Pair<>(justInitialised, notInitialisedYet);
	}

	@Override
	public ArrayList<EventI>	output()
	{
		return null;
	}

	@Override
	public Duration		timeAdvance()
	{
		return this.evaluationStep;
	}

	// toutes les 60 s : on cumule l'energie, puis on relit les courants
	@Override
	public void			userDefinedInternalTransition(Duration elapsedTime)
	{
		super.userDefinedInternalTransition(elapsedTime);

		this.updateCumulativeConsumption(elapsedTime);

		double total = this.computeTotalIntensity();
		if (VERBOSE && Math.abs(total - this.currentIntensity.getValue()) >= TOLERANCE) {
			this.logMessage("current total intensity: " + total + " "
							+ ElectricMeterImplementationI.POWER_UNIT
							+ " at " + this.getCurrentStateTime());
		}
		this.currentIntensity.setNewValue(total, this.getCurrentStateTime());

		assert	ElectricMeterElectricityModel.implementationInvariants(this) :
				new NeoSim4JavaException(
						"ElectricMeterElectricityModel.implementationInvariants(this)");
		assert	ElectricMeterElectricityModel.invariants(this) :
				new NeoSim4JavaException(
						"ElectricMeterElectricityModel.invariants(this)");
	}

	@Override
	public void			endSimulation(Time endTime)
	{
		this.updateCumulativeConsumption(
						endTime.subtract(this.cumulativeConsumption.getTime()));
		this.finalReport = new ElectricMeterElectricityReport(
										URI,
										this.cumulativeConsumption.getValue());
		if (VERBOSE) {
			this.logMessage("simulation ends.");
		}
		super.endSimulation(endTime);
	}

	public static class		ElectricMeterElectricityReport
	implements	SimulationReportI, GlobalReportI
	{
		private static final long serialVersionUID = 1L;
		protected String	modelURI;
		protected double	totalConsumption; // in kwh

		public			ElectricMeterElectricityReport(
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

		@Override
		public String	toString()
		{
			return this.printout("");
		}
	}

	@Override
	public SimulationReportI	getFinalReport()
	{
		return this.finalReport;
	}
}
