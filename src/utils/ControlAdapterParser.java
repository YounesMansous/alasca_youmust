package utils;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

public class ControlAdapterParser {
	public static final String NAMESPACE = "http://www.sorbonne-universite.fr/alasca/control-adapter";

	public static final String[] OPERATIONS = { "maxMode", "upMode", "downMode", "setMode", "currentMode",
			"getModeConsumption", "suspended", "suspend", "resume", "emergency" };

	// -------------------------------------------------------------------------
	// Les objets produits par la lecture
	// -------------------------------------------------------------------------

	/** un paramètre de méthode qui peut être nul */
	public static class ParameterDescriptor {
		public final String type;
		public final String name;

		public ParameterDescriptor(String type, String name) {
			this.type = type;
			this.name = name;
		}
	}

	/** une variable d'instance (ou statique) du connecteur. */
	public static class InstanceVarDescriptor {
		public final String modifiers;
		public final String type;
		public final String name;
		/** expression d'initialisation, ou {@code null} s'il n'y en a pas. */
		public final String staticInit;

		public InstanceVarDescriptor(String modifiers, String type, String name, String staticInit) {
			this.modifiers = modifiers;
			this.type = type;
			this.name = name;
			this.staticInit = staticInit;
		}
	}

	public static class MethodDescriptor {
		public final String modifiers;
		public final String returnType;
		public final String name;
		public final List<ParameterDescriptor> parameters;
		public final List<String> thrown;
		/** nom de la variable qui désigne l'appareil dans le corps, ou null. */
		public final String equipmentRef;
		/** le corps : du code Java, sans les accolades. */
		public final String body;

		public MethodDescriptor(String modifiers, String returnType, String name, List<ParameterDescriptor> parameters,
				List<String> thrown, String equipmentRef, String body) {
			this.modifiers = modifiers;
			this.returnType = returnType;
			this.name = name;
			this.parameters = Collections.unmodifiableList(parameters);
			this.thrown = Collections.unmodifiableList(thrown);
			this.equipmentRef = equipmentRef;
			this.body = body;
		}
	}

	/** le descripteur complet d'un appareil. */
	public static class ControlAdapterDescriptor {
		/** identifiant unique de l'appareil (son numéro de série). */
		public final String uid;
		/** nom complet de l'interface de contrôle offerte par l'appareil. */
		public final String offered;
		public final double nominalConsumption;
		/** consommation minimale, ou {@code null} si absente. */
		public final Double minConsumption;
		/** consommation maximale, ou {@code null} si absente. */
		public final Double maxConsumption;
		/** noms complets des classes utilisées dans les corps. */
		public final List<String> required;
		public final List<InstanceVarDescriptor> instanceVars;
		/** méthodes internes d'aide, dans l'ordre du document. */
		public final List<MethodDescriptor> internals;
		/** opérations d'AdjustableCI, indexées par leur nom. */
		public final Map<String, MethodDescriptor> operations;

		public ControlAdapterDescriptor(String uid, String offered, double nominalConsumption, Double minConsumption,
				Double maxConsumption, List<String> required, List<InstanceVarDescriptor> instanceVars,
				List<MethodDescriptor> internals, Map<String, MethodDescriptor> operations) {
			this.uid = uid;
			this.offered = offered;
			this.nominalConsumption = nominalConsumption;
			this.minConsumption = minConsumption;
			this.maxConsumption = maxConsumption;
			this.required = Collections.unmodifiableList(required);
			this.instanceVars = Collections.unmodifiableList(instanceVars);
			this.internals = Collections.unmodifiableList(internals);
			this.operations = Collections.unmodifiableMap(operations);
		}
	}

	public static ControlAdapterDescriptor parse(String xml) throws Exception {
		assert xml != null && !xml.isEmpty() : new IllegalArgumentException("xml != null && !xml.isEmpty()");

		DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
		factory.setNamespaceAware(true);
		// Par sécurité, on refuse les DOCTYPE : un descripteur n'en a pas
		// besoin, et ils permettraient de faire lire des fichiers externes
		factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
		factory.setExpandEntityReferences(false);
		DocumentBuilder builder = factory.newDocumentBuilder();
		Document doc = builder.parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));

		Element root = doc.getDocumentElement();
		if (!"control-adapter".equals(root.getLocalName()) || !NAMESPACE.equals(root.getNamespaceURI())) {
			throw new IllegalArgumentException(
					"la racine doit être <control-adapter> dans l'espace de noms " + NAMESPACE);
		}

		String uid = requiredAttribute(root, "uid");
		String offered = requiredAttribute(root, "offered");

		// <consumption nominal="..." min="..." max="..."/>
		Element consumption = requiredChild(root, "consumption");
		double nominal = Double.parseDouble(requiredAttribute(consumption, "nominal"));
		Double min = optionalDouble(consumption, "min");
		Double max = optionalDouble(consumption, "max");

		// <required>nom.complet.DeClasse</required>*
		List<String> required = new ArrayList<String>();
		for (Element r : children(root, "required")) {
			required.add(r.getTextContent().trim());
		}

		// <instance-var modifiers="..." type="..." name="..." static-init="..."/>*
		List<InstanceVarDescriptor> vars = new ArrayList<InstanceVarDescriptor>();
		for (Element v : children(root, "instance-var")) {
			vars.add(new InstanceVarDescriptor(requiredAttribute(v, "modifiers"), requiredAttribute(v, "type"),
					requiredAttribute(v, "name"),
					v.hasAttribute("static-init") ? v.getAttribute("static-init") : null));
		}

		// <internal modifiers="..." type="..." name="...">...</internal>*
		List<MethodDescriptor> internals = new ArrayList<MethodDescriptor>();
		for (Element in : children(root, "internal")) {
			internals.add(readMethod(in, requiredAttribute(in, "modifiers"), requiredAttribute(in, "type"),
					requiredAttribute(in, "name")));
		}

		// les 10 opérations d'AdjustableCI, toutes obligatoires
		Map<String, MethodDescriptor> operations = new LinkedHashMap<String, MethodDescriptor>();
		for (String op : OPERATIONS) {
			operations.put(op, readMethod(requiredChild(root, op), null, null, op));
		}

		return new ControlAdapterDescriptor(uid, offered, nominal, min, max, required, vars, internals, operations);
	}

	public static ControlAdapterDescriptor parseFile(File file) throws Exception {
		assert file != null && file.exists() : new IllegalArgumentException("file != null && file.exists()");

		return parse(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
	}

	/** lit les paramètres, exceptions et corps d'une méthode. */
	protected static MethodDescriptor readMethod(Element method, String modifiers, String returnType, String name) {
		List<ParameterDescriptor> params = new ArrayList<ParameterDescriptor>();
		for (Element p : children(method, "parameter")) {
			params.add(new ParameterDescriptor(p.hasAttribute("type") ? p.getAttribute("type") : null,
					requiredAttribute(p, "name")));
		}
		List<String> thrown = new ArrayList<String>();
		for (Element t : children(method, "thrown")) {
			thrown.add(t.getTextContent().trim());
		}
		Element body = requiredChild(method, "body");
		String ref = body.hasAttribute("equipmentRef") ? body.getAttribute("equipmentRef") : null;
		return new MethodDescriptor(modifiers, returnType, name, params, thrown, ref, body.getTextContent());
	}

	/** les enfants directs d'un élément ayant ce nom (dans notre espace). */
	protected static List<Element> children(Element parent, String name) {
		List<Element> ret = new ArrayList<Element>();
		for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
			if (n instanceof Element && name.equals(n.getLocalName()) && NAMESPACE.equals(n.getNamespaceURI())) {
				ret.add((Element) n);
			}
		}
		return ret;
	}

	/** l'unique enfant de ce nom ; erreur s'il est absent. */
	protected static Element requiredChild(Element parent, String name) {
		List<Element> found = children(parent, name);
		if (found.isEmpty()) {
			throw new IllegalArgumentException("élément <" + name + "> manquant dans <" + parent.getLocalName() + ">");
		}
		return found.get(0);
	}

	/** la valeur d'un attribut obligatoire ; erreur s'il est absent. */
	protected static String requiredAttribute(Element e, String name) {
		if (!e.hasAttribute(name)) {
			throw new IllegalArgumentException("attribut " + name + " manquant dans <" + e.getLocalName() + ">");
		}
		return e.getAttribute(name);
	}

	protected static Double optionalDouble(Element e, String name) {
		return e.hasAttribute(name) ? Double.valueOf(Double.parseDouble(e.getAttribute(name))) : null;
	}
}
