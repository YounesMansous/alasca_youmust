package equipements.variable.refrigerateur.mil.events;

import equipements.variable.RefrigerateurMode;
import equipements.variable.refrigerateur.mil.RefrigerateurOperationI;
import fr.sorbonne_u.devs_simulation.es.events.ES_Event;
import fr.sorbonne_u.devs_simulation.exceptions.NeoSim4JavaException;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.events.EventInformationI;
import fr.sorbonne_u.devs_simulation.models.interfaces.AtomicModelI;
import fr.sorbonne_u.devs_simulation.models.time.Time;

public class SetModeRefrigerateur extends ES_Event implements	RefrigerateurEventI {
	
	public static class	ModeValue
	implements	EventInformationI
	{
		private static final long serialVersionUID = 1L;
		protected final RefrigerateurMode mode;

		public	ModeValue (RefrigerateurMode mode)
		{
			super();

			assert	mode != null :
					new NeoSim4JavaException(
							"mode != null ");

			this.mode = mode;
		}


		public RefrigerateurMode	getMode()	{ return this.mode; }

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
	
	private static final long serialVersionUID = 1L;
	protected final ModeValue modeValue;


	public SetModeRefrigerateur(Time timeOfOccurrence, EventInformationI content) {
		super(timeOfOccurrence, content);
		
		assert	content != null && content instanceof ModeValue :
			new NeoSim4JavaException(
					"Precondition violation: event content is null or"
					+ " not a ModeValue " + content);

		this.modeValue = (ModeValue) content;

	}


	@Override
	public boolean hasPriorityOver(EventI e)
	{
		
		if (e instanceof SwitchOffRefrigerateur) {
			return true;
		} else {
			return false;
		}
	}

	@Override
	public void	executeOn(AtomicModelI model)
	{
		assert	model instanceof RefrigerateurOperationI :
				new NeoSim4JavaException(
						"Precondition violation: model instanceof "
						+ "RefrigerateurOperationI");

		RefrigerateurOperationI refrigerateur = (RefrigerateurOperationI)model;

		refrigerateur.setMode(this.modeValue.getMode(), this.getTimeOfOccurrence());
	}

	
}
