package equipements.uncontrolable.mil.events;

import equipements.uncontrolable.mil.AspirateurClassiqueMopOperationI;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.models.interfaces.AtomicModelI;
import fr.sorbonne_u.devs_simulation.models.time.Time;

/**
 * L'événement <code>SwitchOnAspirateurClassique</code> : l'utilisateur allume
 * l'aspirateur. Reçu par le modèle électrique et par le modèle du réservoir.
 *
 * <p>Created on : 2026-12-15</p>
 *
 * @author	ALASCA youmust team
 */
public class			SwitchOnAspirateurClassique
extends		AbstractAspirateurClassiqueEvent
{
	private static final long serialVersionUID = 1L;

	public				SwitchOnAspirateurClassique(Time timeOfOccurrence)
	{
		super(timeOfOccurrence);
	}

	@Override
	public int			rank()
	{
		return 0;
	}

	@Override
	public void			executeOn(AtomicModelI model)
	{
		assert	model instanceof AspirateurClassiqueMopOperationI :
				new NeoSim4JavaException(
						"model instanceof AspirateurClassiqueMopOperationI");

		((AspirateurClassiqueMopOperationI) model).turnOn(
												this.getTimeOfOccurrence());
	}
}
