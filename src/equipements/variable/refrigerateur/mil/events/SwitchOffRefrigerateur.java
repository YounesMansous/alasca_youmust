package equipements.variable.refrigerateur.mil.events;

import equipements.variable.Refrigerateur.RefrigerateurState;
import equipements.variable.refrigerateur.mil.RefrigerateurOperationI;
import fr.sorbonne_u.devs_simulation.es.events.ES_Event;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.interfaces.AtomicModelI;
import fr.sorbonne_u.devs_simulation.models.time.Time;

public class SwitchOffRefrigerateur extends ES_Event implements	RefrigerateurEventI{

	
	private static final long serialVersionUID = 1L;

	
	public SwitchOffRefrigerateur(Time timeOfOccurrence)
		{
			super(timeOfOccurrence, null);
		}
	
	
	
	@Override
	public boolean		hasPriorityOver(EventI e)
	{
		return false;
	}

	
	
	
	@Override
	public void			executeOn(AtomicModelI model)
	{
		assert	model instanceof RefrigerateurOperationI :
			new NeoSim4JavaException(
					"Precondition violation: "
					+ "model instanceof RefrigerateurOperationI ");

		RefrigerateurOperationI refrigerateur = (RefrigerateurOperationI)model;
		assert	refrigerateur.getState() != RefrigerateurState.OFF :
				new NeoSim4JavaException(
						"model not in the right state, should not be "
						+ "RefrigerateurState.OFF but is " + refrigerateur.getState());
		refrigerateur.setState(RefrigerateurState.OFF);
	}
}
