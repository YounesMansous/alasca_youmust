package equipements.variable.refrigerateur.mil;

import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import fr.sorbonne_u.devs_simulation.hioa.models.vars.StaticVariableDescriptor;
import fr.sorbonne_u.devs_simulation.hioa.models.vars.VariableSink;
import fr.sorbonne_u.devs_simulation.hioa.models.vars.VariableSource;
import fr.sorbonne_u.devs_simulation.models.CoupledModel;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.events.EventSink;
import fr.sorbonne_u.devs_simulation.models.events.EventSource;
import fr.sorbonne_u.devs_simulation.models.events.ReexportedEvent;
import fr.sorbonne_u.devs_simulation.models.interfaces.ModelI;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.CoordinatorI;

public class RefrigerateurCoupledModel extends		CoupledModel{

	private static final long serialVersionUID = 1L;


	public static final String	URI = RefrigerateurCoupledModel.class.getSimpleName();

	// Constructeur avec seulement des evenements (comme la hotte).
	public				RefrigerateurCoupledModel(
			String uri,
			TimeUnit simulatedTimeUnit,
			CoordinatorI simulationEngine,
			ModelI[] submodels,
			Map<Class<? extends EventI>,EventSink[]> imported,
			Map<Class<? extends EventI>,ReexportedEvent> reexported,
			Map<EventSource, EventSink[]> connections
			) throws Exception
		{
			super(uri, simulatedTimeUnit, simulationEngine, submodels,
				  imported, reexported, connections);
		}


	public				RefrigerateurCoupledModel(
			String uri,
			TimeUnit simulatedTimeUnit,
			CoordinatorI simulationEngine,
			ModelI[] submodels,
			Map<Class<? extends EventI>,EventSink[]> imported,
			Map<Class<? extends EventI>,ReexportedEvent> reexported,
			Map<EventSource, EventSink[]> connections,
			Map<StaticVariableDescriptor, VariableSink[]> importedVars,
			Map<VariableSource, StaticVariableDescriptor> reexportedVars,
			Map<VariableSource, VariableSink[]> bindings
			) throws Exception
		{
			super(uri, simulatedTimeUnit, simulationEngine, submodels,
				  imported, reexported, connections,
				  importedVars, reexportedVars, bindings);
		}

	// Au meme instant, la bibliotheque choisit l'ordre au hasard.
	// Le modele de temperature passe en dernier : il voit ainsi le nouvel
	// etat et la nouvelle puissance (resultat toujours 1,179 C).
	@Override
	public String		select(String[] candidates)
	{
		ArrayList<String> others = new ArrayList<>();
		for (int i = 0 ; i < candidates.length ; i++) {
			if (!RefrigerateurInternalTemperatureModel.URI.equals(candidates[i])) {
				others.add(candidates[i]);
			}
		}
		if (others.isEmpty()) {
			return candidates[0];
		} else if (others.size() == 1) {
			return others.get(0);
		} else {
			return super.select(others.toArray(new String[0]));
		}
	}

}
