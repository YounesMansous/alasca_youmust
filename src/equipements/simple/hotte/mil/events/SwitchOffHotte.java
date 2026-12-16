package equipements.simple.hotte.mil.events;

import equipements.simple.hotte.mil.HotteOperationI;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.interfaces.AtomicModelI;
import fr.sorbonne_u.devs_simulation.models.time.Time;

public class SwitchOffHotte extends AbstractHotteEvent  {

	private static final long serialVersionUID = 1L;
	
	
	public SwitchOffHotte(Time timeOfOccurrence)
	{
		super(timeOfOccurrence, null);
	}

	
	@Override
	public boolean			hasPriorityOver(EventI e)
	{
		return false;
	}

	
	@Override
	public void	executeOn(AtomicModelI model)
	{
		assert	model instanceof HotteOperationI :
				new NeoSim4JavaException(
						"Precondition violation: model instanceof "
						+ "HotteOperationI");

		((HotteOperationI)model).turnOff(this.getTimeOfOccurrence());
	}
}
