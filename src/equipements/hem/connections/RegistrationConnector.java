package equipements.hem.connections;

import fr.sorbonne_u.components.connectors.AbstractConnector;
import fr.sorbonne_u.components.hem2026.bases.RegistrationCI;

/**
 * Connecteur du service d'enregistrement : il relie le port sortant d'un
 * appareil au port entrant d'enregistrement du HEM, sans rien traduire.
 *
 * <p>Created on : 2026-11-17</p>
 *
 * @author	ALASCA youmust team
 */
public class RegistrationConnector
extends		AbstractConnector
implements	RegistrationCI
{
	@Override
	public boolean registered(String uid) throws Exception
	{
		return ((RegistrationCI)this.offering).registered(uid);
	}

	@Override
	public boolean register(
		String uid,
		String controlPortURI,
		String xmlControlAdapter
		) throws Exception
	{
		return ((RegistrationCI)this.offering).register(
										uid, controlPortURI, xmlControlAdapter);
	}

	@Override
	public void unregister(String uid) throws Exception
	{
		((RegistrationCI)this.offering).unregister(uid);
	}
}
