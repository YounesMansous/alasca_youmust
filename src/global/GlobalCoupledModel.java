package global;

import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import equipements.meter.mil.ElectricMeterElectricityModel;
import equipements.variable.refrigerateur.mil.RefrigerateurInternalTemperatureModel;
import fr.sorbonne_u.components.hem2026e2.GlobalReportI;
import fr.sorbonne_u.devs_simulation.hioa.models.vars.StaticVariableDescriptor;
import fr.sorbonne_u.devs_simulation.hioa.models.vars.VariableSink;
import fr.sorbonne_u.devs_simulation.hioa.models.vars.VariableSource;
import fr.sorbonne_u.devs_simulation.models.CoupledModel;
import fr.sorbonne_u.devs_simulation.models.events.EventI;
import fr.sorbonne_u.devs_simulation.models.events.EventSink;
import fr.sorbonne_u.devs_simulation.models.events.EventSource;
import fr.sorbonne_u.devs_simulation.models.events.ReexportedEvent;
import fr.sorbonne_u.devs_simulation.models.interfaces.ModelI;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.CoordinatorI;
import fr.sorbonne_u.devs_simulation.simulators.interfaces.SimulationReportI;
import fr.sorbonne_u.devs_simulation.utils.StandardLogger;

// La maison entiere : tous les appareils et le compteur dans une seule boite.
public class GlobalCoupledModel extends		CoupledModel{

	private static final long serialVersionUID = 1L;


	public static final String	URI = GlobalCoupledModel.class.getSimpleName();

	public				GlobalCoupledModel(
			String uri,
			TimeUnit simulatedTimeUnit,
			CoordinatorI simulationEngine,
			ModelI[] submodels,
			Map<Class<? extends EventI>,EventSink[]> imported,
			Map<Class<? extends EventI>,ReexportedEvent> reexported,
			Map<EventSource, EventSink[]> connections,
			Map<StaticVariableDescriptor, VariableSink[]> importedVars,
			Map<VariableSource, StaticVariableDescriptor> reexportedVars,
			Map<VariableSource, VariableSink[]> bindings
			) throws Exception
		{
			super(uri, simulatedTimeUnit, simulationEngine, submodels,
				  imported, reexported, connections,
				  importedVars, reexportedVars, bindings);
			this.getSimulationEngine().setLogger(new StandardLogger());
		}

	// Quand plusieurs modeles agissent au meme instant, la bibliotheque
	// en choisit un au hasard. Ici on fixe l'ordre :
	//  1. les testeurs et les modeles de puissance ;
	//  2. le modele de temperature du frigo (il voit le nouvel etat) ;
	//  3. le compteur en dernier (il lit les nouveaux courants).
	// Sans ca, le compteur pouvait lire l'ancien courant et le garder
	// 1 minute de trop (0,81275 kWh au lieu de 0,8225 kWh).
	@Override
	public String		select(String[] candidates)
	{
		ArrayList<String> others = new ArrayList<>();
		boolean temperature = false;
		for (int i = 0 ; i < candidates.length ; i++) {
			if (RefrigerateurInternalTemperatureModel.URI.equals(candidates[i])) {
				temperature = true;
			} else if (!ElectricMeterElectricityModel.URI.equals(candidates[i])) {
				others.add(candidates[i]);
			}
		}
		if (others.size() == 1) {
			return others.get(0);
		} else if (others.size() > 1) {
			return super.select(others.toArray(new String[0]));
		} else if (temperature) {
			return RefrigerateurInternalTemperatureModel.URI;
		} else {
			return candidates[0];
		}
	}

	// rapport global : la liste des rapports de chaque appareil et du compteur
	public static class		GlobalReport
	implements	SimulationReportI, GlobalReportI
	{
		private static final long serialVersionUID = 1L;
		protected ArrayList<GlobalReportI>	subreports;
		protected String		modelURI;

		public				GlobalReport(String modelURI)
		{
			super();
			this.modelURI = modelURI;
			this.subreports = new ArrayList<>();
		}

		@Override
		public String		getModelURI()
		{
			return this.modelURI;
		}

		public void			addSubReport(GlobalReportI r)
		{
			this.subreports.add(r);
		}

		@Override
		public String		printout(String indent)
		{
			StringBuffer ret = new StringBuffer(indent);
			ret.append("--------------------------\n");
			ret.append(indent);
			ret.append(this.modelURI);
			ret.append(" report\n");
			for (int i = 0; i < this.subreports.size() ; i++) {
				ret.append(this.subreports.get(i).printout(indent + "  "));
			}
			ret.append(indent);
			ret.append("--------------------------\n");
			return ret.toString();
		}

		@Override
		public String		toString()
		{
			return this.printout("");
		}
	}

	// on garde seulement les rapports utiles (les testeurs n'en ont pas)
	@Override
	public SimulationReportI	getFinalReport()
	{
		GlobalReport ret = new GlobalReport(URI);
		for (int i = 0 ; i < this.submodels.length ; i++) {
			SimulationReportI r = this.submodels[i].getFinalReport();
			if (r instanceof GlobalReportI) {
				ret.addSubReport((GlobalReportI) r);
			}
		}
		return ret;
	}

}
