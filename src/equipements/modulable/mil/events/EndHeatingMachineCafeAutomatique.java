package equipements.modulable.mil.events;

import equipements.modulable.mil.MachineCafeAutomatiqueOperationI;
import fr.sorbonne_u.devs_simulation.models.time.Time;

public class EndHeatingMachineCafeAutomatique
extends AbstractMachineCafeAutomatiqueEvent
{
	private static final long serialVersionUID = 1L;

	public EndHeatingMachineCafeAutomatique(Time timeOfOccurrence)
	{
		super(timeOfOccurrence);
	}

	@Override
	public int rank()
	{
		return 4;
	}

	@Override
	protected void execute(MachineCafeAutomatiqueOperationI m)
	{
		m.endHeating(this.getTimeOfOccurrence());
	}
}
