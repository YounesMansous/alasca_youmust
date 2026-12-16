package equipements.uncontrolable.mil.events;

import equipements.uncontrolable.mil.AspirateurClassiqueMopOperationI;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.models.interfaces.AtomicModelI;
import fr.sorbonne_u.devs_simulation.models.time.Time;

/**
 * L'événement <code>ActivateMopAspirateurClassique</code> : l'utilisateur met
 * la serpillière en marche. Reçu par le modèle électrique (la pompe démarre)
 * et par le modèle du réservoir (l'eau commence à couler).
 *
 * <p>Created on : 2026-12-15</p>
 *
 * @author	ALASCA youmust team
 */
public class			ActivateMopAspirateurClassique
extends		AbstractAspirateurClassiqueEvent
{
	private static final long serialVersionUID = 1L;

	public				ActivateMopAspirateurClassique(Time timeOfOccurrence)
	{
		super(timeOfOccurrence);
	}

	@Override
	public int			rank()
	{
		return 3;
	}

	@Override
	public void			executeOn(AtomicModelI model)
	{
		assert	model instanceof AspirateurClassiqueMopOperationI :
				new NeoSim4JavaException(
						"model instanceof AspirateurClassiqueMopOperationI");

		((AspirateurClassiqueMopOperationI) model).activateMop(
												this.getTimeOfOccurrence());
	}
}
