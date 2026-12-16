package equipements.uncontrolable.mil.events;

import equipements.uncontrolable.mil.AspirateurClassiqueMopOperationI;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.models.interfaces.AtomicModelI;
import fr.sorbonne_u.devs_simulation.models.time.Time;

public class			DeactivateMopAspirateurClassique
extends		AbstractAspirateurClassiqueEvent
{
	private static final long serialVersionUID = 1L;

	public				DeactivateMopAspirateurClassique(Time timeOfOccurrence)
	{
		super(timeOfOccurrence);
	}

	@Override
	public int			rank()
	{
		return 5;
	}

	@Override
	public void			executeOn(AtomicModelI model)
	{
		assert	model instanceof AspirateurClassiqueMopOperationI :
				new NeoSim4JavaException(
						"model instanceof AspirateurClassiqueMopOperationI");

		((AspirateurClassiqueMopOperationI) model).deactivateMop(
												this.getTimeOfOccurrence());
	}
}
