package equipements.uncontrolable.mil.events;

import equipements.uncontrolable.mil.AspirateurClassiqueWaterTankOperationI;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.models.interfaces.AtomicModelI;
import fr.sorbonne_u.devs_simulation.models.time.Time;

/**
 * L'événement <code>RefillWaterAspirateurClassique</code> : l'utilisateur
 * remplit le réservoir d'eau. Reçu par le modèle du réservoir seulement.
 *
 * <p>Created on : 2026-12-15</p>
 *
 * @author	ALASCA youmust team
 */
public class			RefillWaterAspirateurClassique
extends		AbstractAspirateurClassiqueEvent
{
	private static final long serialVersionUID = 1L;

	public				RefillWaterAspirateurClassique(Time timeOfOccurrence)
	{
		super(timeOfOccurrence);
	}

	@Override
	public int			rank()
	{
		return 1;
	}

	@Override
	public void			executeOn(AtomicModelI model)
	{
		assert	model instanceof AspirateurClassiqueWaterTankOperationI :
				new NeoSim4JavaException(
						"model instanceof AspirateurClassiqueWaterTankOperationI");

		((AspirateurClassiqueWaterTankOperationI) model).refillWater(
												this.getTimeOfOccurrence());
	}
}
