package equipements.hem.connections;

import equipements.modulable.MachineCafeAutomatiqueExternalControlJava4CI;
import fr.sorbonne_u.components.connectors.AbstractConnector;
import fr.sorbonne_u.components.hem2026.bases.AdjustableCI;
import fr.sorbonne_u.exceptions.PostconditionException;
import fr.sorbonne_u.exceptions.PreconditionException;

/**
 * La classe <code>MachineCafeAutomatiqueConnector</code> est le connecteur,
 * écrit à la main, qui permet au HEM de piloter la machine à café : il
 * traduit l'interface générique {@code AdjustableCI} du HEM en appels à
 * l'interface de contrôle externe de la machine
 * ({@code MachineCafeAutomatiqueExternalControlJava4CI}).
 *
 * <p><strong>Les modes</strong></p>
 *
 * <p>
 * Les 3 modes sont 3 paliers de la puissance de chauffe de la chaudière :
 * le mode {@code k} vaut {@code k / 3} de la puissance maximale, soit 500,
 * 1000 et 1500 W. Un mode bas ralentit la chauffe sans gâcher le café.
 * </p>
 *
 * <p><strong>La suspension</strong></p>
 *
 * <p>
 * Suspendre coupe la chaudière (puissance à 0). La machine ne l'accepte que
 * dans les phases où ça ne gâche rien (chauffe, maintien au chaud) : dans les
 * autres, {@code suspend()} renvoie {@code false} sans toucher à la machine.
 * </p>
 *
 * <p><strong>Deux sortes de refus</strong></p>
 *
 * <ul>
 * <li>le HEM se trompe (mode hors bornes, changer de mode pendant une
 *   suspension...) : c'est une erreur de programmation, donc une
 *   précondition ;</li>
 * <li>la machine refuse (éteinte, phase non suspendable) : c'est une
 *   situation normale, donc la méthode renvoie {@code false}.</li>
 * </ul>
 *
 * <p>
 * Ce connecteur sert aussi de modèle pour le descripteur XML à partir duquel
 * le HEM générera le connecteur avec Javassist.
 * </p>
 *
 * <p><strong>Implementation Invariants</strong></p>
 *
 * <pre>
 * invariant	{@code currentMode >= 1 && currentMode <= MAX_MODE}
 * </pre>
 *
 * <p>Created on : 2026-11-17</p>
 *
 * @author	ALASCA youmust team
 */
public class MachineCafeAutomatiqueConnector
extends		AbstractConnector
implements	AdjustableCI
{
	// -------------------------------------------------------------------------
	// Constantes et variables
	// -------------------------------------------------------------------------

	/** nombre de modes (paliers de puissance de la chaudière). */
	public static final int		MAX_MODE = 3;
	/**
	 * écart de température, en °C, entre la cible et l'eau, à partir duquel
	 * il devient tout à fait urgent de reprendre la machine.
	 */
	public static final double	MAX_ADMISSIBLE_DELTA = 20.0;

	/** mode choisi par le HEM (au départ le plus élevé, 1500 W). */
	protected int		currentMode;
	/** vrai si le HEM a suspendu la machine. */
	protected boolean	isSuspended;

	// -------------------------------------------------------------------------
	// Constructeur
	// -------------------------------------------------------------------------

	/**
	 * crée le connecteur : au départ, la machine est au mode maximal, qui
	 * correspond à la puissance qu'elle a quand le HEM ne la pilote pas encore.
	 */
	public				MachineCafeAutomatiqueConnector()
	{
		super();
		this.currentMode = MAX_MODE;
		this.isSuspended = false;
	}

	// -------------------------------------------------------------------------
	// Outils internes
	// -------------------------------------------------------------------------

	/** la machine, vue à travers son interface de contrôle externe. */
	protected MachineCafeAutomatiqueExternalControlJava4CI	machine()
	{
		return (MachineCafeAutomatiqueExternalControlJava4CI) this.offering;
	}

	/**
	 * renvoie la puissance de chauffe, en watts, correspondant à un mode.
	 *
	 * <pre>
	 * pre	{@code mode >= 1 && mode <= MAX_MODE}
	 * post	{@code return > 0.0}
	 * </pre>
	 */
	protected double	powerOfMode(int mode) throws Exception
	{
		assert	mode >= 1 && mode <= MAX_MODE :
				new PreconditionException("mode >= 1 && mode <= MAX_MODE");

		return mode * this.machine().getMaxPowerLevelJava4() / MAX_MODE;
	}

	// -------------------------------------------------------------------------
	// AdjustableCI : les modes
	// -------------------------------------------------------------------------

	@Override
	public int			maxMode() throws Exception
	{
		return MAX_MODE;
	}

	@Override
	public boolean		upMode() throws Exception
	{
		assert	!this.suspended() : new PreconditionException("!suspended()");
		assert	this.currentMode() < MAX_MODE :
				new PreconditionException("currentMode() < MAX_MODE");

		return this.setMode(this.currentMode + 1);
	}

	@Override
	public boolean		downMode() throws Exception
	{
		assert	!this.suspended() : new PreconditionException("!suspended()");
		assert	this.currentMode() > 1 :
				new PreconditionException("currentMode() > 1");

		return this.setMode(this.currentMode - 1);
	}

	@Override
	public boolean		setMode(int modeIndex) throws Exception
	{
		assert	!this.suspended() : new PreconditionException("!suspended()");
		assert	modeIndex >= 1 && modeIndex <= this.maxMode() :
				new PreconditionException(
						"modeIndex >= 1 && modeIndex <= maxMode()");

		// Le contrat d'AdjustableCI impose currentMode() == modeIndex après
		// l'appel, même en cas d'échec : le mode est la consigne du HEM, qu'on
		// mémorise toujours. Le résultat dit seulement si la consigne a pu être
		// appliquée à la machine.
		this.currentMode = modeIndex;
		try {
			// Le HEM ne pilote pas une machine en veille
			if (!this.machine().on()) {
				return false;
			}
			this.machine().setCurrentPowerLevelJava4(this.powerOfMode(modeIndex));
		} catch (Exception e) {
			return false;
		}
		return true;
	}

	@Override
	public int			currentMode() throws Exception
	{
		// Pendant une suspension, c'est le mode qui sera rétabli à la reprise
		return this.currentMode;
	}

	@Override
	public double		getModeConsumption(int modeIndex) throws Exception
	{
		assert	modeIndex >= 1 && modeIndex <= this.maxMode() :
				new PreconditionException(
						"modeIndex >= 1 && modeIndex <= maxMode()");

		return this.powerOfMode(modeIndex);
	}

	// -------------------------------------------------------------------------
	// AdjustableCI : la suspension
	// -------------------------------------------------------------------------

	@Override
	public boolean		suspended() throws Exception
	{
		return this.isSuspended;
	}

	@Override
	public boolean		suspend() throws Exception
	{
		assert	!this.suspended() : new PreconditionException("!suspended()");

		try {
			// La machine refuse d'être coupée en veille, ou dans une phase où
			// l'eau doit rester chaude (du rinçage à la vapeur) : on ne la
			// touche pas
			if (!this.machine().on() || !this.machine().isSuspendable()) {
				return false;
			}
			this.machine().setCurrentPowerLevelJava4(0.0);
			this.isSuspended = true;
		} catch (Exception e) {
			return false;
		}
		return true;
	}

	@Override
	public boolean		resume() throws Exception
	{
		assert	this.suspended() : new PreconditionException("suspended()");

		try {
			// Si l'utilisateur a éteint la machine pendant la suspension, elle
			// est sortie du contrôle du HEM (sa puissance est déjà revenue au
			// maximum) : il n'y a plus rien à rétablir
			if (this.machine().on()) {
				this.machine().setCurrentPowerLevelJava4(
										this.powerOfMode(this.currentMode));
			}
			this.isSuspended = false;
		} catch (Exception e) {
			return false;
		}
		return true;
	}

	@Override
	public double		emergency() throws Exception
	{
		assert	this.suspended() : new PreconditionException("suspended()");

		// Plus l'eau est loin de sa température cible, plus il est urgent de
		// reprendre : un café commandé attend (chauffe en pause), ou la
		// prochaine commande sera longue à servir
		double ret = 0.0;
		if (this.machine().on()) {
			double delta = this.machine().getTargetTemperatureJava4() -
								this.machine().getCurrentTemperatureJava4();
			ret = Math.max(0.0, Math.min(1.0, delta / MAX_ADMISSIBLE_DELTA));
		}

		assert	ret >= 0.0 && ret <= 1.0 :
				new PostconditionException("return >= 0.0 && return <= 1.0");
		return ret;
	}
}
