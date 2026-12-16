package equipements.uncontrolable.mil;

import fr.sorbonne_u.devs_simulation.models.time.Time;

public interface		AspirateurClassiqueMopOperationI
{

	public void			turnOn(Time currentTime);


	public void			turnOff(Time currentTime);

	public void			activateMop(Time currentTime);


	public void			deactivateMop(Time currentTime);
}
// -----------------------------------------------------------------------------
