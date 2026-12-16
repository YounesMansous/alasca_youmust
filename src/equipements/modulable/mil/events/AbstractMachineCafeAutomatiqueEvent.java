package equipements.modulable.mil.events;

import equipements.modulable.mil.MachineCafeAutomatiqueOperationI;
import fr.sorbonne_u.devs_simulation.es.events.ES_Event;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.events.EventInformationI;
import fr.sorbonne_u.devs_simulation.models.interfaces.AtomicModelI;
import fr.sorbonne_u.devs_simulation.models.time.Time;

public abstract class AbstractMachineCafeAutomatiqueEvent
extends ES_Event
{
	private static final long serialVersionUID = 1L;

	public AbstractMachineCafeAutomatiqueEvent(Time timeOfOccurrence)
	{
		this(timeOfOccurrence, null);
	}

	public AbstractMachineCafeAutomatiqueEvent(
		Time timeOfOccurrence,
		EventInformationI content
		)
	{
		super(timeOfOccurrence, content);
	}

	public abstract int rank();

	protected abstract void execute(MachineCafeAutomatiqueOperationI m);

	@Override
	public boolean hasPriorityOver(EventI e)
	{
		if (e instanceof AbstractMachineCafeAutomatiqueEvent) {
			return this.rank() < ((AbstractMachineCafeAutomatiqueEvent) e).rank();
		}
		return true;
	}

	@Override
	public void executeOn(AtomicModelI model)
	{
		assert model instanceof MachineCafeAutomatiqueOperationI :
				new NeoSim4JavaException(
						"model instanceof MachineCafeAutomatiqueOperationI");

		this.execute((MachineCafeAutomatiqueOperationI) model);
	}
}
