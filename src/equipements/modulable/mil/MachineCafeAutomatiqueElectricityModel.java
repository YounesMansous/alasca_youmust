package equipements.modulable.mil;

import java.util.ArrayList;
import java.util.concurrent.TimeUnit;

import equipements.modulable.MachineCafeAutomatique;
import equipements.modulable.MachineCafeAutomatiqueConfigurationI;
import equipements.modulable.MachineCafeAutomatiqueDrink;
import equipements.modulable.MachineCafeAutomatiqueState;
import equipements.modulable.mil.events.AbstractMachineCafeAutomatiqueEvent;
import equipements.modulable.mil.events.EndHeatingMachineCafeAutomatique;
import equipements.modulable.mil.events.PressStartMachineCafeAutomatique;
import equipements.modulable.mil.events.SetPowerLevelMachineCafeAutomatique;
import equipements.modulable.mil.events.StartBrewingMachineCafeAutomatique;
import equipements.modulable.mil.events.StartEcoStandByMachineCafeAutomatique;
import equipements.modulable.mil.events.StartGrindingMachineCafeAutomatique;
import equipements.modulable.mil.events.StartHeatingMachineCafeAutomatique;
import equipements.modulable.mil.events.StartInfusingMachineCafeAutomatique;
import equipements.modulable.mil.events.StartReadyMachineCafeAutomatique;
import equipements.modulable.mil.events.StartRinsingMachineCafeAutomatique;
import equipements.modulable.mil.events.StartSteamingMachineCafeAutomatique;
import equipements.modulable.mil.events.SwitchOffMachineCafeAutomatique;
import fr.sorbonne_u.components.hem2026e2.GlobalReportI;
import fr.sorbonne_u.components.hem2026e2.utils.Electricity;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.hioa.annotations.ExportedVariable;
import fr.sorbonne_u.devs_simulation.hioa.annotations.ModelExportedVariable;
import fr.sorbonne_u.devs_simulation.hioa.models.AtomicHIOA;
import fr.sorbonne_u.devs_simulation.hioa.models.vars.Value;
import fr.sorbonne_u.devs_simulation.models.annotations.ModelExternalEvents;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.time.Duration;
import fr.sorbonne_u.devs_simulation.models.time.Time;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.AtomicSimulatorI;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.SimulationReportI;
import fr.sorbonne_u.devs_simulation.utils.StandardLogger;
import fr.sorbonne_u.exceptions.AssertionChecking;

@ModelExternalEvents(imported = { PressStartMachineCafeAutomatique.class, SwitchOffMachineCafeAutomatique.class,
		StartRinsingMachineCafeAutomatique.class, StartGrindingMachineCafeAutomatique.class,
		StartInfusingMachineCafeAutomatique.class, StartBrewingMachineCafeAutomatique.class,
		StartSteamingMachineCafeAutomatique.class, StartReadyMachineCafeAutomatique.class,
		StartEcoStandByMachineCafeAutomatique.class, StartHeatingMachineCafeAutomatique.class,
		EndHeatingMachineCafeAutomatique.class, SetPowerLevelMachineCafeAutomatique.class })
@ModelExportedVariable(name = "currentIntensity", type = Double.class)
public class MachineCafeAutomatiqueElectricityModel extends AtomicHIOA implements MachineCafeAutomatiqueOperationI {
	private static final long serialVersionUID = 1L;
	public static boolean VERBOSE = true;
	public static final String URI = MachineCafeAutomatiqueElectricityModel.class.getSimpleName();

	protected MachineCafeAutomatiqueState currentState;
	protected MachineCafeAutomatiqueDrink drink;
	protected boolean heating;
	protected double powerCap;
	protected double maxPower;
	protected double tension;
	protected double totalConsumption;

	@ExportedVariable(type = Double.class)
	protected final Value<Double> currentIntensity = new Value<Double>(this);

	protected static boolean implementationInvariants(MachineCafeAutomatiqueElectricityModel instance) {
		assert instance != null : new NeoSim4JavaException("Precondition violation: instance != null");

		boolean ret = true;
		ret &= AssertionChecking.checkImplementationInvariant(instance.currentState != null,
				MachineCafeAutomatiqueElectricityModel.class, instance, "currentState != null");
		ret &= AssertionChecking.checkImplementationInvariant(
				instance.powerCap >= 0.0 && instance.powerCap <= instance.maxPower,
				MachineCafeAutomatiqueElectricityModel.class, instance, "0 <= powerCap <= maxPower");
		ret &= AssertionChecking.checkImplementationInvariant(
				instance.tension > 0.0 && instance.totalConsumption >= 0.0,
				MachineCafeAutomatiqueElectricityModel.class, instance, "tension > 0 && totalConsumption >= 0");
		ret &= AssertionChecking.checkImplementationInvariant(!instance.heating || instance.isKeepingWarm(),
				MachineCafeAutomatiqueElectricityModel.class, instance, "heating implique READY_HOT || ECO_STANDBY");
		ret &= AssertionChecking.checkImplementationInvariant(
				instance.currentState != MachineCafeAutomatiqueState.OFF
						|| (!instance.heating && instance.powerCap == instance.maxPower),
				MachineCafeAutomatiqueElectricityModel.class, instance,
				"currentState == OFF implique !heating && powerCap == maxPower");
		ret &= AssertionChecking.checkImplementationInvariant(!instance.isInCycle() || instance.drink != null,
				MachineCafeAutomatiqueElectricityModel.class, instance, "phase du cycle implique drink != null");
		ret &= AssertionChecking.checkImplementationInvariant(
				instance.currentState != MachineCafeAutomatiqueState.STEAMING || instance.isMilkDrink(),
				MachineCafeAutomatiqueElectricityModel.class, instance, "STEAMING implique boisson au lait");
		ret &= AssertionChecking.checkImplementationInvariant(
				instance.isSuspendable() || instance.currentState == MachineCafeAutomatiqueState.OFF
						|| instance.powerCap > 0.0,
				MachineCafeAutomatiqueElectricityModel.class, instance, "phase non suspendable implique powerCap > 0");
		ret &= AssertionChecking.checkImplementationInvariant(
				!instance.currentIntensity.isInitialised() || instance.currentIntensity.getValue() >= 0.0,
				MachineCafeAutomatiqueElectricityModel.class, instance, "currentIntensity >= 0");
		return ret;
	}

	public static boolean staticInvariants() {
		boolean ret = true;
		ret &= MachineCafeAutomatiqueSimulationConfigurationI.staticInvariants();
		ret &= AssertionChecking.checkStaticInvariant(URI != null && !URI.isEmpty(),
				MachineCafeAutomatiqueElectricityModel.class, "URI != null && !URI.isEmpty()");
		return ret;
	}

	protected void checkInvariants() {
		assert implementationInvariants(this)
				: new NeoSim4JavaException("MachineCafeAutomatiqueElectricityModel.implementationInvariants(this)");
		assert staticInvariants()
				: new NeoSim4JavaException("MachineCafeAutomatiqueElectricityModel.staticInvariants()");
	}

	public MachineCafeAutomatiqueElectricityModel(String uri, TimeUnit simulatedTimeUnit,
			AtomicSimulatorI simulationEngine) {
		super(uri, simulatedTimeUnit, simulationEngine);

		this.maxPower = MachineCafeAutomatiqueConfigurationI.MAX_POWER_LEVEL.getData();
		this.tension = MachineCafeAutomatiqueConfigurationI.TENSION.getData();
		this.currentState = MachineCafeAutomatiqueState.OFF;
		this.powerCap = this.maxPower;

		this.getSimulationEngine().setLogger(new StandardLogger());

		this.checkInvariants();
	}

	protected boolean isAtRest() {
		return this.currentState == MachineCafeAutomatiqueState.OFF || this.isKeepingWarm();
	}

	protected boolean isKeepingWarm() {
		return this.currentState == MachineCafeAutomatiqueState.READY_HOT
				|| this.currentState == MachineCafeAutomatiqueState.ECO_STANDBY;
	}

	protected boolean isInCycle() {
		return !this.isAtRest();
	}

	protected boolean isSuspendable() {
		return this.currentState == MachineCafeAutomatiqueState.WARMING_UP || this.isKeepingWarm();
	}

	protected boolean isMilkDrink() {
		return this.drink == MachineCafeAutomatiqueDrink.CAPPUCCINO || this.drink == MachineCafeAutomatiqueDrink.LATTE;
	}

	public MachineCafeAutomatiqueState getState() {
		return this.currentState;
	}

	protected double boiler(double phasePower) {
		return Math.min(phasePower, this.powerCap);
	}

	protected double currentPower() {
		switch (this.currentState) {
		case WARMING_UP:
			return this.boiler(this.maxPower);
		case RINSING:
			return this.boiler(MachineCafeAutomatique.RINSING_POWER.getData());
		case GRINDING:
			return MachineCafeAutomatique.GRINDING_POWER.getData();
		case PRE_INFUSION:
			return MachineCafeAutomatique.PRE_INFUSION_POWER.getData();
		case BREWING:
			return this.boiler(MachineCafeAutomatique.BREWING_POWER.getData());
		case STEAMING:
			return this.boiler(MachineCafeAutomatique.STEAMING_POWER.getData());
		case READY_HOT:
		case ECO_STANDBY:
			return this.heating ? this.boiler(this.maxPower) : MachineCafeAutomatique.STANDBY_POWER.getData();
		default:
			return 0.0;
		}
	}

	protected void setNewIntensity(Time t) {
		this.currentIntensity.setNewValue(this.currentPower() / this.tension, t);
	}

	protected void goTo(MachineCafeAutomatiqueState s, Time t) {
		this.currentState = s;
		this.setNewIntensity(t);
	}

	@Override
	public void pressStart(Time currentTime, MachineCafeAutomatiqueDrink d) {
		if (this.isAtRest() && this.powerCap > 0.0) {
			this.drink = d;
			boolean hot = this.currentState == MachineCafeAutomatiqueState.READY_HOT;
			this.heating = false;
			this.goTo(hot ? MachineCafeAutomatiqueState.GRINDING : MachineCafeAutomatiqueState.WARMING_UP, currentTime);
		}
	}

	@Override
	public void switchOff(Time currentTime) {
		if (this.isKeepingWarm()) {
			this.heating = false;
			this.powerCap = this.maxPower;
			this.goTo(MachineCafeAutomatiqueState.OFF, currentTime);
		}
	}

	@Override
	public void startRinsing(Time currentTime) {
		if (this.currentState == MachineCafeAutomatiqueState.WARMING_UP && this.powerCap > 0.0) {
			this.goTo(MachineCafeAutomatiqueState.RINSING, currentTime);
		}
	}

	@Override
	public void startGrinding(Time currentTime) {
		if (this.currentState == MachineCafeAutomatiqueState.RINSING) {
			this.goTo(MachineCafeAutomatiqueState.GRINDING, currentTime);
		}
	}

	@Override
	public void startInfusing(Time currentTime) {
		if (this.currentState == MachineCafeAutomatiqueState.GRINDING) {
			this.goTo(MachineCafeAutomatiqueState.PRE_INFUSION, currentTime);
		}
	}

	@Override
	public void startBrewing(Time currentTime) {
		if (this.currentState == MachineCafeAutomatiqueState.PRE_INFUSION) {
			this.goTo(MachineCafeAutomatiqueState.BREWING, currentTime);
		}
	}

	@Override
	public void startSteaming(Time currentTime) {
		if (this.currentState == MachineCafeAutomatiqueState.BREWING && this.isMilkDrink()) {
			this.goTo(MachineCafeAutomatiqueState.STEAMING, currentTime);
		}
	}

	@Override
	public void startReady(Time currentTime) {
		boolean afterSteaming = this.currentState == MachineCafeAutomatiqueState.STEAMING;
		boolean afterBrewing = this.currentState == MachineCafeAutomatiqueState.BREWING && !this.isMilkDrink();
		if (afterSteaming || afterBrewing) {
			this.goTo(MachineCafeAutomatiqueState.READY_HOT, currentTime);
		}
	}

	@Override
	public void startEcoStandBy(Time currentTime) {
		if (this.currentState == MachineCafeAutomatiqueState.READY_HOT) {
			this.goTo(MachineCafeAutomatiqueState.ECO_STANDBY, currentTime);
		}
	}

	@Override
	public void startHeating(Time currentTime) {
		if (this.isKeepingWarm() && !this.heating) {
			this.heating = true;
			this.setNewIntensity(currentTime);
		}
	}

	@Override
	public void endHeating(Time currentTime) {
		if (this.isKeepingWarm() && this.heating) {
			this.heating = false;
			this.setNewIntensity(currentTime);
		}
	}

	@Override
	public void setPowerLevel(Time currentTime, double power) {
		boolean valid = this.currentState != MachineCafeAutomatiqueState.OFF && power >= 0.0 && power <= this.maxPower
				&& (this.isSuspendable() || power > 0.0);
		if (valid) {
			this.powerCap = power;
			this.setNewIntensity(currentTime);
		}
	}

	protected double energyDuring(Duration d) {
		return Electricity.computeConsumption(d, this.tension * this.currentIntensity.getValue());
	}

	@Override
	public void initialiseState(Time initialTime) {
		super.initialiseState(initialTime);

		this.currentState = MachineCafeAutomatiqueState.OFF;
		this.drink = null;
		this.heating = false;
		this.powerCap = this.maxPower;
		this.totalConsumption = 0.0;

		if (VERBOSE) {
			this.logMessage("simulation begins.");
		}
		this.checkInvariants();
	}

	@Override
	public void initialiseVariables() {
		super.initialiseVariables();
		this.currentIntensity.initialise(0.0);
		this.checkInvariants();
	}

	@Override
	public Duration timeAdvance() {
		return Duration.INFINITY;
	}

	@Override
	public ArrayList<EventI> output() {
		return null;
	}

	@Override
	public void userDefinedExternalTransition(Duration elapsedTime) {
		super.userDefinedExternalTransition(elapsedTime);

		ArrayList<EventI> events = this.getStoredEventAndReset();
		assert events != null && !events.isEmpty();

		this.totalConsumption += this.energyDuring(elapsedTime);

		events.sort((a, b) -> ((AbstractMachineCafeAutomatiqueEvent) a).rank()
				- ((AbstractMachineCafeAutomatiqueEvent) b).rank());
		for (EventI e : events) {
			assert e instanceof AbstractMachineCafeAutomatiqueEvent
					: new NeoSim4JavaException(e + " is not a coffee machine event");
			e.executeOn(this);
			if (VERBOSE) {
				this.logMessage("external transition on " + e + " -> " + this.currentState
						+ (this.heating ? " (heating)" : "") + ", cap " + this.powerCap + " W, intensity "
						+ this.currentIntensity.getValue() + " A");
			}
		}

		this.checkInvariants();
	}

	@Override
	public void endSimulation(Time endTime) {
		this.totalConsumption += this.energyDuring(endTime.subtract(this.getCurrentStateTime()));
		if (VERBOSE) {
			this.logMessage("simulation ends.");
		}
		super.endSimulation(endTime);
	}

	public static class MachineCafeAutomatiqueElectricityReport implements SimulationReportI, GlobalReportI {
		private static final long serialVersionUID = 1L;
		protected final String modelURI;
		protected final double totalConsumption;

		public MachineCafeAutomatiqueElectricityReport(String modelURI, double totalConsumption) {
			this.modelURI = modelURI;
			this.totalConsumption = totalConsumption;
		}

		@Override
		public String getModelURI() {
			return this.modelURI;
		}

		public double getTotalConsumption() {
			return this.totalConsumption;
		}

		@Override
		public String printout(String indent) {
			return indent + "---\n" + indent + "|" + this.modelURI + " report\n" + indent
					+ "|total consumption in kwh = " + this.totalConsumption + ".\n" + indent + "---\n";
		}

		@Override
		public String toString() {
			return this.printout("");
		}
	}

	@Override
	public SimulationReportI getFinalReport() {
		return new MachineCafeAutomatiqueElectricityReport(this.getURI(), this.totalConsumption);
	}
}
