package equipements.simple.hotte.mil;

import equipements.simple.hotte.mil.events.SwitchOffHotte;
import equipements.simple.hotte.mil.events.SwitchOnHotte;

import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import equipements.simple.Hotte;
import equipements.simple.HotteMode;
import equipements.simple.HotteState;
import equipements.simple.hotte.mil.events.AbstractHotteEvent;
import equipements.simple.hotte.mil.events.SetModeHotte;
import fr.sorbonne_u.alasca.physical_data.MeasurementUnit;
import fr.sorbonne_u.components.hem2026e1.equipments.meter.ElectricMeterConfigurationI;
import fr.sorbonne_u.components.hem2026e1.equipments.meter.ElectricMeterImplementationI;
import fr.sorbonne_u.components.hem2026e2.GlobalReportI;
import fr.sorbonne_u.components.hem2026e2.utils.Electricity;
import fr.sorbonne_u.devs_simulation.exceptions.MissingRunParameterException;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.hioa.annotations.ExportedVariable;
import fr.sorbonne_u.devs_simulation.hioa.annotations.ModelExportedVariable;
import fr.sorbonne_u.devs_simulation.hioa.models.AtomicHIOA;
import fr.sorbonne_u.devs_simulation.hioa.models.vars.Value;
import fr.sorbonne_u.devs_simulation.models.annotations.ModelExternalEvents;
import fr.sorbonne_u.devs_simulation.models.events.Event;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.interfaces.ModelI;
import fr.sorbonne_u.devs_simulation.models.time.Duration;
import fr.sorbonne_u.devs_simulation.models.time.Time;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.AtomicSimulatorI;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.SimulationReportI;
import fr.sorbonne_u.devs_simulation.utils.StandardLogger;
import fr.sorbonne_u.exceptions.AssertionChecking;



@ModelExternalEvents(imported = {SwitchOnHotte.class,
		SwitchOffHotte.class,
		SetModeHotte.class})
@ModelExportedVariable(name = "currentIntensity", type = Double.class)
public class HotteElectricityModel extends AtomicHIOA implements HotteOperationI {
	
	
	private static final long		serialVersionUID = 1L;

	public static boolean			VERBOSE = true;

	public static boolean			DEBUG = false;

	public static final String		URI = HotteElectricityModel.class.
																getSimpleName();

	protected HotteState		currentState = Hotte.INITIAL_STATE;

	protected HotteMode			currentMode = Hotte.INITIAL_MODE;

	
	protected double				vitesse1Consumption;

	protected double				vitesse2Consumption;

	protected double				vitesse3Consumption;

	protected double				boostConsumption;
	
	protected double				tension;

	protected double				totalConsumption;
	
	public static final String		VITESSE1_CONSUMPTION_RPNAME =
														"VITESSE1_CONSUMPTION";

	public static final String		VITESSE2_CONSUMPTION_RPNAME =
														"VITESSE2_CONSUMPTION";
	
	public static final String		VITESSE3_CONSUMPTION_RPNAME =
			"VITESSE3_CONSUMPTION";
	
	public static final String		BOOST_CONSUMPTION_RPNAME =
			"BOOST_CONSUMPTION";

	public static final String		TENSION_RPNAME = "TENSION";

	
	@ExportedVariable(type = Double.class)
	protected final Value<Double>	currentIntensity = new Value<Double>(this);

	
	protected static boolean	implementationInvariants(
			HotteElectricityModel instance
			)
		{
			assert	instance != null :
					new NeoSim4JavaException("Precondition violation: "
							+ "instance != null");

			boolean ret = true;
			ret &= AssertionChecking.checkImplementationInvariant(
					instance.vitesse1Consumption > 0.0,
					HotteElectricityModel.class,
					instance,
					"vitesse1Consumption > 0.0");
			ret &= AssertionChecking.checkImplementationInvariant(
					instance.vitesse2Consumption > instance.vitesse1Consumption,
					HotteElectricityModel.class,
					instance,
					"vitesse2Consumption > vitesse1Consumption");
			
			ret &= AssertionChecking.checkImplementationInvariant(
					instance.vitesse3Consumption > instance.vitesse2Consumption,
					HotteElectricityModel.class,
					instance,
					"vitesse3Consumption > vitesse2Consumption");
			ret &= AssertionChecking.checkImplementationInvariant(
					instance.boostConsumption > instance.vitesse3Consumption,
					HotteElectricityModel.class,
					instance,
					"boostConsumption > vitesse3Consumption");
			ret &= AssertionChecking.checkImplementationInvariant(
					instance.totalConsumption >= 0.0,
					HotteElectricityModel.class,
					instance,
					"totalConsumption >= 0.0");
			ret &= AssertionChecking.checkImplementationInvariant(
					instance.currentState != null,
					HotteElectricityModel.class,
					instance,
					"currentState != null");
			ret &= AssertionChecking.checkImplementationInvariant(
					!instance.currentIntensity.isInitialised() ||
										instance.currentIntensity.getValue() >= 0.0,
					HotteElectricityModel.class,
					instance,
					"!currentIntensity.isInitialised() || "
					+ "currentIntensity.getValue() >= 0.0");
			return ret;
		}
	
	
	public static boolean	staticInvariants()
	{
		boolean ret = true;
		ret &= Hotte.staticInvariants();
		ret &= HotteSimulationConfigurationI.staticInvariants();
		ret &= AssertionChecking.checkStaticInvariant(
				URI != null && !URI.isEmpty(),
						HotteElectricityModel.class,
				"URI != null && !URI.isEmpty()");
		ret &= AssertionChecking.checkStaticInvariant(
				VITESSE1_CONSUMPTION_RPNAME != null &&
										!VITESSE1_CONSUMPTION_RPNAME.isEmpty(),
				HotteElectricityModel.class,
				"VITESSE1_CONSUMPTION_RPNAME != null && "
								+ "!VITESSE1_CONSUMPTION_RPNAME.isEmpty()");
		ret &= AssertionChecking.checkStaticInvariant(
				VITESSE2_CONSUMPTION_RPNAME != null &&
									!VITESSE2_CONSUMPTION_RPNAME.isEmpty(),
				HotteElectricityModel.class,
				"VITESSE2_CONSUMPTION_RPNAME != null && "
							+ "!VITESSE2_CONSUMPTION_RPNAME.isEmpty()");
		ret &= AssertionChecking.checkStaticInvariant(
				VITESSE3_CONSUMPTION_RPNAME != null &&
										!VITESSE3_CONSUMPTION_RPNAME.isEmpty(),
				HotteElectricityModel.class,
				"VITESSE3_CONSUMPTION_RPNAME != null && "
								+ "!VITESSE3_CONSUMPTION_RPNAME.isEmpty()");
		ret &= AssertionChecking.checkStaticInvariant(
				BOOST_CONSUMPTION_RPNAME != null &&
									!BOOST_CONSUMPTION_RPNAME.isEmpty(),
				HotteElectricityModel.class,
				"BOOST_CONSUMPTION_RPNAME != null && "
							+ "!BOOST_CONSUMPTION_RPNAME.isEmpty()");
		ret &= AssertionChecking.checkStaticInvariant(
				TENSION_RPNAME != null && !TENSION_RPNAME.isEmpty(),
						HotteElectricityModel.class,
				"TENSION_RPNAME != null && !TENSION_RPNAME.isEmpty()");
		return ret;
	}
	
	protected static boolean	invariants(
			HotteElectricityModel instance
			)
		{
			assert	instance != null :
					new NeoSim4JavaException(
							"Precondition violation: instance != null");

			boolean ret = true;
			ret &= staticInvariants();
			return ret;
		}

	
	public				HotteElectricityModel(
			String uri,
			TimeUnit simulatedTimeUnit,
			AtomicSimulatorI simulationEngine
			) throws Exception
		{
			super(uri, simulatedTimeUnit, simulationEngine);


			this.vitesse1Consumption = Hotte.VITESSE1_POWER.getData();
			this.vitesse2Consumption = Hotte.VITESSE2_POWER.getData();
			this.vitesse3Consumption = Hotte.VITESSE3_POWER.getData();
			this.boostConsumption = Hotte.BOOST_POWER.getData();
			
			this.tension = Hotte.TENSION.getData();

			this.getSimulationEngine().setLogger(new StandardLogger());

			assert	HotteElectricityModel.implementationInvariants(this) :
					new NeoSim4JavaException(
							"HotteElectricityModel.implementationInvariants("
							+ "this)");
			assert	HotteElectricityModel.invariants(this) :
					new NeoSim4JavaException(
							"HotteElectricityModel.invariants(this)");
		}
	
	
	
	@Override
	public void			turnOn(Time currentTime)
	{
		if (this.currentState == HotteState.OFF) {

			this.currentState = HotteState.ON;
			this.currentMode = Hotte.INITIAL_MODE;
			this.setNewIntensity(currentTime);
		}
	}
	
	@Override
	public void			turnOff(Time currentTime)
	{

		if (this.currentState != HotteState.OFF) {

			this.currentState = HotteState.OFF;
			this.currentMode = Hotte.INITIAL_MODE;
			this.setNewIntensity(currentTime);
		}
	}
	



	@Override
	public void			setMode(HotteMode hotteMode ,Time currentTime)
	{
		assert	this.currentState == HotteState.ON :
				new NeoSim4JavaException("currentState == HotteState.ON");

		
		if (hotteMode != this.currentMode) {
			this.currentMode = hotteMode;
			this.setNewIntensity(currentTime);
		}
	
	}
	
	protected void		setNewIntensity(Time currentTime)
	{
		if (this.currentState == HotteState.ON) {
			switch (this.currentMode)
			{
				case VITESSE1 :
					this.currentIntensity.
						setNewValue(
							this.vitesse1Consumption/this.tension,
							currentTime);
					break;
				case VITESSE2 :
					this.currentIntensity.
						setNewValue(
							this.vitesse2Consumption/this.tension,
							currentTime);
					break;
				case VITESSE3 :
					this.currentIntensity.
						setNewValue(
							this.vitesse3Consumption/this.tension,
							currentTime);
					break;
				case BOOST :
					this.currentIntensity.
						setNewValue(
							this.boostConsumption/this.tension,
							currentTime);
					break;
			}
		} else {
			this.currentIntensity.setNewValue(0.0, currentTime);
		}
	}

	@Override
	public void			initialiseVariables()
	{
		super.initialiseVariables();


		this.currentIntensity.initialise(0.0);

		assert	HotteElectricityModel.implementationInvariants(this) :
				new NeoSim4JavaException(
						"HotteElectricityModel.implementationInvariants("
						+ "this)");
		assert	HotteElectricityModel.invariants(this) :
				new NeoSim4JavaException(
						"HotteElectricityModel.invariants(this)");
	}

	@Override
	public void			initialiseState(Time startTime)
	{
		super.initialiseState(startTime);


		this.currentState = Hotte.INITIAL_STATE;
		this.currentMode = Hotte.INITIAL_MODE;
		this.totalConsumption = 0.0;

		if (VERBOSE) {
			this.logMessage("simulation begins.");
		}

		assert	HotteElectricityModel.implementationInvariants(this) :
				new NeoSim4JavaException(
						"HotteElectricityModel.implementationInvariants("
						+ "this)");
		assert	HotteElectricityModel.invariants(this) :
				new NeoSim4JavaException(
						"HotteElectricityModel.invariants(this)");
	}

	@Override
	public ArrayList<EventI>	output()
	{

		return null;
	}
	
	@Override
	public Duration		timeAdvance()
	{

		
		return Duration.INFINITY;
	}


	@Override
	public void			userDefinedExternalTransition(Duration elapsedTime)
	{
		super.userDefinedExternalTransition(elapsedTime);


		ArrayList<EventI> currentEvents = this.getStoredEventAndReset();

		
		assert	currentEvents != null && currentEvents.size() == 1;

		Event ce = (Event) currentEvents.get(0);



		if (ElectricMeterImplementationI.POWER_UNIT.equals(MeasurementUnit.WATTS)) {
			this.totalConsumption +=
					Electricity.computeConsumption(
								elapsedTime,
								this.currentIntensity.getValue());
		} else {
			this.totalConsumption +=
					Electricity.computeConsumption(
								elapsedTime,
								this.tension *
										this.currentIntensity.getValue());
		}

		assert	ce instanceof AbstractHotteEvent :
				new RuntimeException(
						ce + " is not an event that an AbstractHotteEvent"
						+ " can receive and process.");

		ce.executeOn(this);


		if (VERBOSE) {
			StringBuffer message =
					new StringBuffer("external transition on ");
			message.append(ce.toString());
			message.append(" with new consumption ");
			message.append(this.currentIntensity.getValue());
			message.append(" ");
			message.append(ElectricMeterConfigurationI.POWER_UNIT);
			message.append(" at ");
			message.append(this.currentIntensity.getTime());
			this.logMessage(message.toString());
		}

		assert	HotteElectricityModel.implementationInvariants(this) :
				new NeoSim4JavaException(
						"HotteElectricityModel.implementationInvariants("
						+ "this)");
		assert	HotteElectricityModel.invariants(this) :
				new NeoSim4JavaException(
						"HotteElectricityModel.invariants(this)");
	}
	
	@Override
	public void			endSimulation(Time endTime)
	{
		Duration d = endTime.subtract(this.getCurrentStateTime());
		if (ElectricMeterImplementationI.POWER_UNIT.equals(MeasurementUnit.WATTS)) {
			this.totalConsumption +=
					Electricity.computeConsumption(
								d,
								this.currentIntensity.getValue());
		} else {
			this.totalConsumption +=
					Electricity.computeConsumption(
								d,
								this.tension * this.currentIntensity.getValue());
		}

		if (VERBOSE) {
			this.logMessage("simulation ends.");
		}
		super.endSimulation(endTime);
	}
	@Override
	public void			setSimulationRunParameters(
		Map<String, Object> simParams
		) throws MissingRunParameterException
	{
		super.setSimulationRunParameters(simParams);

		String vitesse1Name =
			ModelI.createRunParameterName(getURI(),VITESSE1_CONSUMPTION_RPNAME);
		if (simParams.containsKey(vitesse1Name)) {
			this.vitesse1Consumption = (double) simParams.get(vitesse1Name);
		}
		
		String vitesse2Name =
				ModelI.createRunParameterName(getURI(),VITESSE2_CONSUMPTION_RPNAME);
		if (simParams.containsKey(vitesse2Name)) {
				this.vitesse2Consumption = (double) simParams.get(vitesse2Name);
		}
		
		String vitesse3Name =
				ModelI.createRunParameterName(getURI(),VITESSE3_CONSUMPTION_RPNAME);
		if (simParams.containsKey(vitesse3Name)) {
				this.vitesse3Consumption = (double) simParams.get(vitesse3Name);
		}
			
		String boostName =
					ModelI.createRunParameterName(getURI(),BOOST_CONSUMPTION_RPNAME);
		if (simParams.containsKey(boostName)) {
					this.boostConsumption = (double) simParams.get(boostName);
		}


		String tensionName =
				ModelI.createRunParameterName(getURI(), TENSION_RPNAME);
		if (simParams.containsKey(tensionName)) {
			this.tension = (double) simParams.get(tensionName);
		}

		assert	HotteElectricityModel.implementationInvariants(this) :
				new NeoSim4JavaException(
						"HotteElectricityModel.implementationInvariants("
						+ "this)");
		assert	HotteElectricityModel.invariants(this) :
				new NeoSim4JavaException(
						"HotteElectricityModel.invariants(this)");
	}
	
	public static class		HotteElectricityReport
	implements	SimulationReportI, GlobalReportI
	{
		private static final long serialVersionUID = 1L;
		protected String	modelURI;
		protected double	totalConsumption; // in kwh

		public				HotteElectricityReport(
			String modelURI,
			double totalConsumption
			)
		{
			super();
			this.modelURI = modelURI;
			this.totalConsumption = totalConsumption;
		}

		@Override
		public String		getModelURI()
		{
			return this.modelURI;
		}

		@Override
		public String		printout(String indent)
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

		/**
		 * @see java.lang.Object#toString()
		 */
		@Override
		public String	toString()
		{
			return this.printout("");
			
		}
	}


	@Override
	public SimulationReportI	getFinalReport()
	{
		return new HotteElectricityReport(this.getURI(),
											  this.totalConsumption);
	}



}

