package equipements.modulable.mil;

import equipements.modulable.MachineCafeAutomatiqueDrink;
import fr.sorbonne_u.devs_simulation.models.time.Time;

public interface MachineCafeAutomatiqueOperationI
{
	public void pressStart(Time currentTime, MachineCafeAutomatiqueDrink drink);

	public void switchOff(Time currentTime);

	public void startRinsing(Time currentTime);

	public void startGrinding(Time currentTime);

	public void startInfusing(Time currentTime);

	public void startBrewing(Time currentTime);

	public void startSteaming(Time currentTime);

	public void startReady(Time currentTime);

	public void startEcoStandBy(Time currentTime);

	public void startHeating(Time currentTime);

	public void endHeating(Time currentTime);

	public void setPowerLevel(Time currentTime, double power);
}
