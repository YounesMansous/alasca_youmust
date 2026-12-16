package equipements.modulable.mil.events;

import equipements.modulable.MachineCafeAutomatiqueConfigurationI;
import equipements.modulable.mil.MachineCafeAutomatiqueOperationI;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.models.events.EventInformationI;
import fr.sorbonne_u.devs_simulation.models.time.Time;

public class SetPowerLevelMachineCafeAutomatique
extends AbstractMachineCafeAutomatiqueEvent
{
	private static final long serialVersionUID = 1L;

	public static class PowerValue
	implements EventInformationI
	{
		private static final long serialVersionUID = 1L;
		protected final double power;

		public PowerValue(double power)
		{
			assert power >= 0.0 &&
					power <= MachineCafeAutomatiqueConfigurationI.MAX_POWER_LEVEL.getData() :
					new NeoSim4JavaException("0 <= power <= MAX_POWER_LEVEL");
			this.power = power;
		}

		public double getPower()
		{
			return this.power;
		}

		@Override
		public String toString()
		{
			return this.power + " W";
		}
	}

	public SetPowerLevelMachineCafeAutomatique(
		Time timeOfOccurrence,
		EventInformationI content
		)
	{
		super(timeOfOccurrence, content);
		assert content instanceof PowerValue :
				new NeoSim4JavaException("content instanceof PowerValue");
	}

	public SetPowerLevelMachineCafeAutomatique(Time timeOfOccurrence, double power)
	{
		this(timeOfOccurrence, new PowerValue(power));
	}

	@Override
	public int rank()
	{
		return 1;
	}

	@Override
	protected void execute(MachineCafeAutomatiqueOperationI m)
	{
		m.setPowerLevel(this.getTimeOfOccurrence(),
						((PowerValue) this.getEventInformation()).getPower());
	}
}
