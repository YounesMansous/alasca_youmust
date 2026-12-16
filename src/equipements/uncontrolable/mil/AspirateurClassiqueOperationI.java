package equipements.uncontrolable.mil;

import fr.sorbonne_u.devs_simulation.models.time.Time;

public interface		AspirateurClassiqueOperationI
extends		AspirateurClassiqueMopOperationI
{

	public void			setHigh(Time currentTime);


	public void			setLow(Time currentTime);


	public void			waterTankEmpty(Time currentTime);
}