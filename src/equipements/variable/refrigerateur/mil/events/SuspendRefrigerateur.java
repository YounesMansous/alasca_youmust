package equipements.variable.refrigerateur.mil.events;

import equipements.variable.Refrigerateur.RefrigerateurState;
import equipements.variable.refrigerateur.mil.RefrigerateurOperationI;
import fr.sorbonne_u.devs_simulation.es.events.ES_Event;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.interfaces.AtomicModelI;
import fr.sorbonne_u.devs_simulation.models.time.Time;

// Le HEM suspend le frigo : il arrete de refroidir (etat ON, 5 W)
// et ne peut plus refroidir jusqu'a la reprise.
public class SuspendRefrigerateur extends ES_Event implements	RefrigerateurEventI{

	private static final long serialVersionUID = 1L;

	public SuspendRefrigerateur(Time timeOfOccurrence)
	{
		super(timeOfOccurrence, null);
	}


	// au meme instant : apres SwitchOn, Resume, DoNotCool et Cool
	@Override
	public boolean		hasPriorityOver(EventI e)
	{

		if (e instanceof SwitchOnRefrigerateur || e instanceof ResumeRefrigerateur
				|| e instanceof DoNotCool || e instanceof Cool) {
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
		assert	refrigerateur.getState() != RefrigerateurState.OFF:
				new NeoSim4JavaException(
						"model not in the right state, should not be "
						+ "RefrigerateurState.OFF");
		assert	!refrigerateur.isSuspended():
				new NeoSim4JavaException(
						"model already suspended");
		refrigerateur.setState(RefrigerateurState.ON);
		refrigerateur.setSuspended(true);
	}

}
