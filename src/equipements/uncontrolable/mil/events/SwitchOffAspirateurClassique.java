package equipements.uncontrolable.mil.events;

import equipements.uncontrolable.mil.AspirateurClassiqueMopOperationI;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.models.interfaces.AtomicModelI;
import fr.sorbonne_u.devs_simulation.models.time.Time;

/**
 * L'événement <code>SwitchOffAspirateurClassique</code> : l'utilisateur éteint
 * l'aspirateur, ce qui arrête aussi la serpillière. Reçu par le modèle
 * électrique et par le modèle du réservoir.
 *
 * <p>Created on : 2026-12-15</p>
 *
 * @author	ALASCA youmust team
 */
public class			SwitchOffAspirateurClassique
extends		AbstractAspirateurClassiqueEvent
{
	private static final long serialVersionUID = 1L;

	public				SwitchOffAspirateurClassique(Time timeOfOccurrence)
	{
		super(timeOfOccurrence);
	}

	@Override
	public int			rank()
	{
		return 6;
	}

	@Override
	public void			executeOn(AtomicModelI model)
	{
		assert	model instanceof AspirateurClassiqueMopOperationI :
				new NeoSim4JavaException(
						"model instanceof AspirateurClassiqueMopOperationI");

		((AspirateurClassiqueMopOperationI) model).turnOff(
												this.getTimeOfOccurrence());
	}
}
