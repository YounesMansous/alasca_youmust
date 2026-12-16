package equipements.simple.hotte.mil.events;

import equipements.simple.HotteMode;
import equipements.simple.hotte.mil.HotteOperationI;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.events.EventInformationI;
import fr.sorbonne_u.devs_simulation.models.interfaces.AtomicModelI;
import fr.sorbonne_u.devs_simulation.models.time.Time;

public class SetModeHotte extends AbstractHotteEvent {
	
	
	public static class	ModeValue
	implements	EventInformationI
	{
		private static final long serialVersionUID = 1L;
		protected final HotteMode mode;

		public	ModeValue (HotteMode mode)
		{
			super();

			assert	mode != null :
					new NeoSim4JavaException(
							"hotteMode != null ");

			this.mode = mode;
		}


		public HotteMode	getMode()	{ return this.mode; }

		@Override
		public String	toString()
		{
			StringBuffer sb = new StringBuffer(this.getClass().getSimpleName());
			sb.append('[');
			sb.append(this.mode);
			sb.append(']');
			return sb.toString();
		}
	}

	private static final long	serialVersionUID = 1L;
	protected final ModeValue modeValue;

	
	public	SetModeHotte(Time timeOfOccurrence, EventInformationI content)
		{
			super(timeOfOccurrence, content);

			assert	content != null && content instanceof ModeValue :
					new NeoSim4JavaException(
							"Precondition violation: event content is null or"
							+ " not a ModeValue " + content);

			this.modeValue = (ModeValue) content;
		}
	
	@Override
	public boolean		hasPriorityOver(EventI e)
	{
		
		if (e instanceof SwitchOffHotte) {
			return true;
		} else {
			return false;
		}
	}
	
	
	@Override
	public void			executeOn(AtomicModelI model)
	{
		assert	model instanceof HotteOperationI :
				new NeoSim4JavaException(
						"Precondition violation: model instanceof "
						+ "HotteOperationI");

		HotteOperationI hotte = (HotteOperationI)model;

		hotte.setMode(this.modeValue.getMode(),
									  this.getTimeOfOccurrence());
	}


}
