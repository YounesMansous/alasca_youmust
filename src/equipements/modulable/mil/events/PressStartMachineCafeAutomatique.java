package equipements.modulable.mil.events;

import equipements.modulable.MachineCafeAutomatiqueDrink;
import equipements.modulable.mil.MachineCafeAutomatiqueOperationI;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.models.events.EventInformationI;
import fr.sorbonne_u.devs_simulation.models.time.Time;

public class PressStartMachineCafeAutomatique
extends AbstractMachineCafeAutomatiqueEvent
{
	private static final long serialVersionUID = 1L;

	public static class DrinkValue
	implements EventInformationI
	{
		private static final long serialVersionUID = 1L;
		protected final MachineCafeAutomatiqueDrink drink;

		public DrinkValue(MachineCafeAutomatiqueDrink drink)
		{
			assert drink != null : new NeoSim4JavaException("drink != null");
			this.drink = drink;
		}

		public MachineCafeAutomatiqueDrink getDrink()
		{
			return this.drink;
		}

		@Override
		public String toString()
		{
			return this.drink.toString();
		}
	}

	public PressStartMachineCafeAutomatique(
		Time timeOfOccurrence,
		EventInformationI content
		)
	{
		super(timeOfOccurrence, content);
		assert content instanceof DrinkValue :
				new NeoSim4JavaException("content instanceof DrinkValue");
	}

	public PressStartMachineCafeAutomatique(
		Time timeOfOccurrence,
		MachineCafeAutomatiqueDrink drink
		)
	{
		this(timeOfOccurrence, new DrinkValue(drink));
	}

	@Override
	public int rank()
	{
		return 0;
	}

	@Override
	protected void execute(MachineCafeAutomatiqueOperationI m)
	{
		m.pressStart(this.getTimeOfOccurrence(),
					 ((DrinkValue) this.getEventInformation()).getDrink());
	}
}
