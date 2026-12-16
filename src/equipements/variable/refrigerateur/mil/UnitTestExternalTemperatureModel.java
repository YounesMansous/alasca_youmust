package equipements.variable.refrigerateur.mil;

import java.util.concurrent.TimeUnit;

import fr.sorbonne_u.devs_simulation.hioa.annotations.ExportedVariable;
import fr.sorbonne_u.devs_simulation.hioa.annotations.ModelExportedVariable;
import fr.sorbonne_u.devs_simulation.hioa.models.AtomicHIOA;
import fr.sorbonne_u.devs_simulation.hioa.models.vars.Value;
import fr.sorbonne_u.devs_simulation.models.time.Duration;
import fr.sorbonne_u.devs_simulation.models.time.Time;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.AtomicSimulatorI;
import fr.sorbonne_u.devs_simulation.utils.Pair;
import fr.sorbonne_u.devs_simulation.utils.StandardLogger;

// Temperature de la cuisine autour du frigo, pour le test unitaire.
// Elle est constante : on veut voir seulement l'effet du frigo
// (refroidir, ne pas refroidir, changer de mode).
@ModelExportedVariable(name = "externalTemperature", type = Double.class)
public class UnitTestExternalTemperatureModel extends AtomicHIOA
{
	private static final long serialVersionUID = 1L;

	public static final String URI = UnitTestExternalTemperatureModel.class.getSimpleName();

	public static boolean		VERBOSE = false;

	public static boolean		DEBUG = false;

	// 20 C : temperature d'une cuisine (le radiateur utilisait 5 C, dehors).
	public static double		EXTERNAL_TEMPERATURE = 20.0;

	@ExportedVariable(type = Double.class)
	protected final Value<Double>	externalTemperature = new Value<Double>(this);


	public UnitTestExternalTemperatureModel(String uri, TimeUnit simulatedTimeUnit,
			AtomicSimulatorI simulationEngine)
	{
		super(uri, simulatedTimeUnit, simulationEngine);
		this.getSimulationEngine().setLogger(new StandardLogger());
	}

	@Override
	public boolean		useFixpointInitialiseVariables()
	{
		return true;
	}

	@Override
	public void			initialiseState(Time initialTime)
	{
		if (VERBOSE) {
			this.logMessage("simulation begins.");
		}
		super.initialiseState(initialTime);
	}

	// Pas de dependance : on initialise directement a 20 C.
	// Le modele de temperature du frigo attend cette valeur pour
	// initialiser sa propre temperature.
	@Override
	public Pair<Integer, Integer>	fixpointInitialiseVariables()
	{
		int justInitialised = 0;
		int notInitialisedYet = 0;

		if (!this.externalTemperature.isInitialised()) {
			this.externalTemperature.initialise(EXTERNAL_TEMPERATURE);
			justInitialised++;
			if (VERBOSE) {
				StringBuffer message = new StringBuffer();
				message.append("initialising the external temperature at ");
				message.append(EXTERNAL_TEMPERATURE);
				this.logMessage(message.toString());
			}
		}
		return new Pair<>(justInitialised, notInitialisedYet);
	}

	// La temperature ne change jamais : aucune transition interne.
	@Override
	public Duration		timeAdvance()
	{
		return Duration.INFINITY;
	}

	@Override
	public void			endSimulation(Time endTime)
	{
		if (VERBOSE) {
			this.logMessage("simulation ends.");
		}
		super.endSimulation(endTime);
	}
}
