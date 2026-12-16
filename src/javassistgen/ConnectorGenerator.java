package javassistgen;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

import fr.sorbonne_u.components.connectors.AbstractConnector;
import fr.sorbonne_u.components.hem2026.bases.AdjustableCI;
import javassist.CannotCompileException;
import javassist.ClassPool;
import javassist.CtClass;
import javassist.CtField;
import javassist.CtMethod;
import javassist.CtNewConstructor;
import javassist.CtNewMethod;
import javassist.LoaderClassPath;
import utils.ControlAdapterParser;
import utils.ControlAdapterParser.ControlAdapterDescriptor;
import utils.ControlAdapterParser.InstanceVarDescriptor;
import utils.ControlAdapterParser.MethodDescriptor;
import utils.ControlAdapterParser.ParameterDescriptor;

public class ConnectorGenerator {

	/** les classes déjà générées, par uid de l'appareil. */
	protected static final Map<String, Class<?>> GENERATED = new HashMap<String, Class<?>>();
	/** le code source généré, par uid, pour l'afficher en cas de besoin. */
	protected static final Map<String, String> SOURCES = new HashMap<String, String>();

	public static Class<?> generate(String xml) throws Exception {
		return generate(ControlAdapterParser.parse(xml));
	}

	public static synchronized Class<?> generate(ControlAdapterDescriptor d) throws Exception {
		assert d != null : new IllegalArgumentException("d != null");

		Class<?> existing = GENERATED.get(d.uid);
		if (existing != null) {
			return existing;
		}

		ClassPool pool = new ClassPool(true);
		// le pool doit voir les classes du projet (interfaces des appareils)
		pool.appendClassPath(new LoaderClassPath(ConnectorGenerator.class.getClassLoader()));
		// les "required" pour que les corps puissent écrire des noms courts
		for (String r : d.required) {
			pool.importPackage(r);
		}

		String className = ConnectorGenerator.class.getPackage().getName() + "." + toClassName(d.uid);
		CtClass cc = pool.makeClass(className);
		cc.setSuperclass(pool.get(AbstractConnector.class.getName()));
		cc.addInterface(pool.get(AdjustableCI.class.getName()));

		StringBuilder source = new StringBuilder();
		source.append("public class ").append(className)
				.append(" extends AbstractConnector implements AdjustableCI {\n");

		// Les variables du connecteur
		for (InstanceVarDescriptor v : d.instanceVars) {
			String src = v.modifiers + " " + v.type + " " + v.name + (v.staticInit != null ? " = " + v.staticInit : "")
					+ ";";
			source.append("  ").append(src).append("\n");
			try {
				cc.addField(CtField.make(src, cc));
			} catch (CannotCompileException e) {
				throw new Exception("variable incorrecte : " + src, e);
			}
		}

		// BCM crée le connecteur avec un constructeur sans argument
		cc.addConstructor(CtNewConstructor.defaultConstructor(cc));

		// Les méthodes internes d'aide, avec la signature du descripteur.
		// Elles sont ajoutées avant les opérations, qui peuvent les appeler.
		for (MethodDescriptor m : d.internals) {
			StringBuilder params = new StringBuilder();
			for (ParameterDescriptor p : m.parameters) {
				if (p.type == null) {
					throw new Exception(
							"le paramètre " + p.name + " de la " + "méthode interne " + m.name + " n'a pas de type");
				}
				if (params.length() > 0) {
					params.append(", ");
				}
				params.append(p.type).append(" ").append(p.name);
			}
			String src = m.modifiers + " " + m.returnType + " " + m.name + "(" + params + ")" + throwsClause(m) + " "
					+ body(m, d.offered);
			addMethod(cc, src, source);
		}

		// Les 10 opérations d'AdjustableCI, avec la signature de l'interface
		// elle-même (et non devinée) et le corps du descripteur
		for (Method im : AdjustableCI.class.getMethods()) {
			MethodDescriptor m = d.operations.get(im.getName());
			if (m == null) {
				throw new Exception("l'opération " + im.getName() + " manque dans le descripteur");
			}
			Class<?>[] types = im.getParameterTypes();
			if (types.length != m.parameters.size()) {
				throw new Exception("l'opération " + im.getName() + " attend " + types.length
						+ " paramètre(s), le descripteur " + "en donne " + m.parameters.size());
			}
			StringBuilder params = new StringBuilder();
			for (int i = 0; i < types.length; i++) {
				if (i > 0) {
					params.append(", ");
				}
				params.append(types[i].getName()).append(" ").append(m.parameters.get(i).name);
			}
			String src = "public " + im.getReturnType().getName() + " " + im.getName() + "(" + params + ") throws "
					+ "java.lang.Exception " + body(m, d.offered);
			addMethod(cc, src, source);
		}

		source.append("}\n");

		Class<?> ret = cc.toClass(ConnectorGenerator.class);
		cc.detach();
		GENERATED.put(d.uid, ret);
		SOURCES.put(d.uid, source.toString());
		return ret;
	}

	/**
	 * renvoie le code source de la classe générée pour un appareil, pour pouvoir
	 * l'afficher dans les traces, ou {@code null} si aucune classe n'a encore été
	 * générée pour lui.
	 *
	 * @param uid l'uid de l'appareil.
	 * @return le code source généré.
	 */
	public static synchronized String generatedSource(String uid) {
		return SOURCES.get(uid);
	}

	protected static String toClassName(String uid) {
		return "Generated_" + uid.replaceAll("[^A-Za-z0-9_]", "_") + "_Connector";
	}

	/** la clause throws d'une méthode interne (vide si le XML n'en a pas). */
	protected static String throwsClause(MethodDescriptor m) {
		if (m.thrown.isEmpty()) {
			return "";
		}
		return " throws " + String.join(", ", m.thrown);
	}

	protected static String body(MethodDescriptor m, String offered) {
		String decl = "";
		if (m.equipmentRef != null && !m.equipmentRef.isEmpty()) {
			decl = offered + " " + m.equipmentRef + " = (" + offered + ") this.offering;\n";
		}
		return "{\n" + decl + m.body + "\n}";
	}

	protected static void addMethod(CtClass cc, String src, StringBuilder source) throws Exception {
		source.append("  ").append(src.replace("\n", "\n  ")).append("\n");
		try {
			CtMethod method = CtNewMethod.make(src, cc);
			cc.addMethod(method);
		} catch (CannotCompileException e) {
			throw new Exception("le code suivant ne compile pas :\n" + src, e);
		}
	}
}
