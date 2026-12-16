package equipements.variable.refrigerateur.mil;

import equipements.variable.Refrigerateur.RefrigerateurState;
import equipements.variable.RefrigerateurMode;
import fr.sorbonne_u.devs_simulation.models.time.Time;


public interface RefrigerateurOperationI {
	
	
	public RefrigerateurState		getState();

	public void			setState(RefrigerateurState s);
	
	public void			setMode(RefrigerateurMode refrigerateurMode, Time currentTime);

	// suspendu par le HEM : il ne peut plus refroidir jusqu'a la reprise
	public boolean		isSuspended();

	public void			setSuspended(boolean suspended);


}
