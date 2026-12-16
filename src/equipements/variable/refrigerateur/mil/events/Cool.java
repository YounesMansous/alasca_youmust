package equipements.variable.refrigerateur.mil.events;

import equipements.variable.Refrigerateur.RefrigerateurState;
import equipements.variable.refrigerateur.mil.RefrigerateurOperationI;
import fr.sorbonne_u.devs_simulation.es.events.ES_Event;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.interfaces.AtomicModelI;
import fr.sorbonne_u.devs_simulation.models.time.Time;

public class Cool extends ES_Event implements	RefrigerateurEventI{

	
	private static final long serialVersionUID = 1L;

	public Cool(Time timeOfOccurrence)
	{
		super(timeOfOccurrence, null);
	}

	
	@Override
	public boolean		hasPriorityOver(EventI e)
	{

		// Resume ajoute : on reprend avant de refroidir
		if (e instanceof SwitchOnRefrigerateur || e instanceof DoNotCool
				|| e instanceof ResumeRefrigerateur) {
			return false;
		} else {
			return true;
		}
	}
	
	
	
	@Override
	public void			executeOn(AtomicModelI model)
	{
		assert	model instanceof RefrigerateurOperationI :
			new NeoSim4JavaException(
					"Precondition violation: "
					+ "model instanceof RefrigerateurOperationI ");

		RefrigerateurOperationI refrigerateur = (RefrigerateurOperationI)model;
		assert	refrigerateur.getState() == RefrigerateurState.ON:
				new NeoSim4JavaException(
						"model not in the right state, should be "
						+ "RefrigerateurState.ON but is " + refrigerateur.getState());
		// un frigo suspendu ne peut pas refroidir
		assert	!refrigerateur.isSuspended():
				new NeoSim4JavaException(
						"model suspended, it cannot cool");
		refrigerateur.setState(RefrigerateurState.COOLING);
	}
	

}

