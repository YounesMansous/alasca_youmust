package equipements.hem.connections;

import equipements.hem.HEM;
import fr.sorbonne_u.components.ComponentI;
import fr.sorbonne_u.components.hem2026.bases.RegistrationCI;
import fr.sorbonne_u.components.ports.AbstractInboundPort;
import fr.sorbonne_u.exceptions.PreconditionException;

/**
 * Port entrant du service d'enregistrement du HEM : un appareil l'appelle
 * pour s'enregistrer auprès du HEM, ou se désenregistrer. Chaque appel est
 * exécuté par le HEM, sur son propre thread.
 *
 * <p>Created on : 2026-11-17</p>
 *
 * @author	ALASCA youmust team
 */
public class RegistrationInboundPort
extends		AbstractInboundPort
implements	RegistrationCI
{
	private static final long serialVersionUID = 1L;

	// Constructeur sans URI
	public RegistrationInboundPort(ComponentI owner) throws Exception
	{
		super(RegistrationCI.class, owner);
		assert	owner instanceof HEM :
				new PreconditionException("owner instanceof HEM");
	}

	// Constructeur avec URI
	public RegistrationInboundPort(String uri, ComponentI owner)
	throws Exception
	{
		super(uri, RegistrationCI.class, owner);
		assert	owner instanceof HEM :
				new PreconditionException("owner instanceof HEM");
	}

	@Override
	public boolean registered(String uid) throws Exception
	{
		return this.getOwner().handleRequest(o -> ((HEM)o).registered(uid));
	}

	@Override
	public boolean register(
		String uid,
		String controlPortURI,
		String xmlControlAdapter
		) throws Exception
	{
		return this.getOwner().handleRequest(
				o -> ((HEM)o).register(uid, controlPortURI, xmlControlAdapter));
	}

	@Override
	public void unregister(String uid) throws Exception
	{
		this.getOwner().handleRequest(
				o -> {	((HEM)o).unregister(uid);
						return null;
				});
	}
}
