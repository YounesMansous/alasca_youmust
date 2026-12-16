package equipements.simple.hotte.mil;

import equipements.simple.HotteMode;
import fr.sorbonne_u.devs_simulation.models.time.Time;

public interface HotteOperationI {
	
	
	public void			turnOn(Time currentTime);

	public void			turnOff(Time currentTime);

	
	public void			setMode(HotteMode hotteMode, Time currentTime);


}
