package equipements.hem.connections;

import fr.sorbonne_u.components.ComponentI;
import fr.sorbonne_u.components.hem2026.bases.RegistrationCI;
import fr.sorbonne_u.components.ports.AbstractOutboundPort;

/**
 * Port sortant du service d'enregistrement : c'est par lui qu'un appareil
 * appelle le HEM pour s'enregistrer ou se désenregistrer.
 *
 * <p>Created on : 2026-11-17</p>
 *
 * @author	ALASCA youmust team
 */
public class RegistrationOutboundPort
extends		AbstractOutboundPort
implements	RegistrationCI
{
	private static final long serialVersionUID = 1L;

	// Constructeur sans URI
	public RegistrationOutboundPort(ComponentI owner) throws Exception
	{
		super(RegistrationCI.class, owner);
	}

	// Constructeur avec URI
	public RegistrationOutboundPort(String uri, ComponentI owner)
	throws Exception
	{
		super(uri, RegistrationCI.class, owner);
	}

	@Override
	public boolean registered(String uid) throws Exception
	{
		return ((RegistrationCI)this.getConnector()).registered(uid);
	}

	@Override
	public boolean register(
		String uid,
		String controlPortURI,
		String xmlControlAdapter
		) throws Exception
	{
		return ((RegistrationCI)this.getConnector()).register(
										uid, controlPortURI, xmlControlAdapter);
	}

	@Override
	public void unregister(String uid) throws Exception
	{
		((RegistrationCI)this.getConnector()).unregister(uid);
	}
}
