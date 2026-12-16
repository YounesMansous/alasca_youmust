package equipements.uncontrolable.mil.events;

import equipements.uncontrolable.mil.AspirateurClassiqueOperationI;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.models.interfaces.AtomicModelI;
import fr.sorbonne_u.devs_simulation.models.time.Time;

public class			SetHighAspirateurClassique
extends		AbstractAspirateurClassiqueEvent
{
	private static final long serialVersionUID = 1L;

	public				SetHighAspirateurClassique(Time timeOfOccurrence)
	{
		super(timeOfOccurrence);
	}

	@Override
	public int			rank()
	{
		return 2;
	}

	@Override
	public void			executeOn(AtomicModelI model)
	{
		assert	model instanceof AspirateurClassiqueOperationI :
				new NeoSim4JavaException(
						"model instanceof AspirateurClassiqueOperationI");

		((AspirateurClassiqueOperationI) model).setHigh(
												this.getTimeOfOccurrence());
	}
}
