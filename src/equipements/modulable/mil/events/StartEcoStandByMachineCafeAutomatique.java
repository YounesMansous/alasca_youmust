package equipements.modulable.mil.events;

import equipements.modulable.mil.MachineCafeAutomatiqueOperationI;
import fr.sorbonne_u.devs_simulation.models.time.Time;

public class StartEcoStandByMachineCafeAutomatique
extends AbstractMachineCafeAutomatiqueEvent
{
	private static final long serialVersionUID = 1L;

	public StartEcoStandByMachineCafeAutomatique(Time timeOfOccurrence)
	{
		super(timeOfOccurrence);
	}

	@Override
	public int rank()
	{
		return 2;
	}

	@Override
	protected void execute(MachineCafeAutomatiqueOperationI m)
	{
		m.startEcoStandBy(this.getTimeOfOccurrence());
	}
}
