package equipements.uncontrolable.mil.events;

import fr.sorbonne_u.devs_simulation.es.events.ES_Event;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.time.Time;

public abstract class	AbstractAspirateurClassiqueEvent
extends		ES_Event
{
	private static final long serialVersionUID = 1L;

	public				AbstractAspirateurClassiqueEvent(Time timeOfOccurrence)
	{
		super(timeOfOccurrence, null);
	}


	public abstract int	rank();

	@Override
	public boolean		hasPriorityOver(EventI e)
	{
		if (e instanceof AbstractAspirateurClassiqueEvent) {
			return this.rank() < ((AbstractAspirateurClassiqueEvent) e).rank();
		}
		return true;
	}
}
// -----------------------------------------------------------------------------
