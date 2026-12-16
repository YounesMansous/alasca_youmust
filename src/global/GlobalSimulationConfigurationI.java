package global;

import java.util.concurrent.TimeUnit;

import equipements.simple.hotte.mil.HotteSimulationConfigurationI;
import equipements.variable.refrigerateur.mil.RefrigerateurSimulationConfigurationI;
import fr.sorbonne_u.devs_simulation.utils.AssertionChecking;

// Configuration de la simulation globale : une seule unite de temps
// pour tous les appareils (sinon les modeles ne peuvent pas etre couples).
public interface GlobalSimulationConfigurationI
{
	public static final TimeUnit	TIME_UNIT = TimeUnit.HOURS;

	public static boolean	staticInvariants()
	{
		boolean ret = true;
		ret &= HotteSimulationConfigurationI.staticInvariants();
		ret &= RefrigerateurSimulationConfigurationI.staticInvariants();
		ret &= AssertionChecking.checkStaticInvariant(
				HotteSimulationConfigurationI.TIME_UNIT.equals(TIME_UNIT),
				GlobalSimulationConfigurationI.class,
				"HotteSimulationConfigurationI.TIME_UNIT.equals(TIME_UNIT)");
		ret &= AssertionChecking.checkStaticInvariant(
				RefrigerateurSimulationConfigurationI.TIME_UNIT.equals(TIME_UNIT),
				GlobalSimulationConfigurationI.class,
				"RefrigerateurSimulationConfigurationI.TIME_UNIT.equals(TIME_UNIT)");
		return ret;
	}
}
