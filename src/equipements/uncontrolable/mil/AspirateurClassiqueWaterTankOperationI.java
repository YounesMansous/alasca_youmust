package equipements.uncontrolable.mil;

import fr.sorbonne_u.devs_simulation.models.time.Time;


public interface		AspirateurClassiqueWaterTankOperationI
extends		AspirateurClassiqueMopOperationI
{

	public void			refillWater(Time currentTime);
}
