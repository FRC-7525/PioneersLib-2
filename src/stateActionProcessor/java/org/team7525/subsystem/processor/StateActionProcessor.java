package org.team7525.subsystem.processor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.RoundEnvironment;
import javax.annotation.processing.SupportedAnnotationTypes;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import javax.tools.Diagnostic;

/** Compile-time validation for {@code @StateAction} declarations. */
@SupportedAnnotationTypes("org.team7525.subsystem.annotations.StateAction")
public final class StateActionProcessor extends AbstractProcessor {
    private static final String STATE_ACTION_ANNOTATION =
            "org.team7525.subsystem.annotations.StateAction";
    private static final String MANAGED_SUBSYSTEM = "org.team7525.subsystem.ManagedSubsystem";

    private final Map<String, Element> registeredStates = new HashMap<>();
    private final Set<String> seenMethods = new HashSet<>();

    @Override
    public SourceVersion getSupportedSourceVersion() {
        return SourceVersion.latestSupported();
    }

    @Override
    public boolean process(
            Set<? extends TypeElement> annotations, RoundEnvironment roundEnvironment) {
        Elements elements = processingEnv.getElementUtils();
        Types types = processingEnv.getTypeUtils();
        TypeElement managedType = elements.getTypeElement(MANAGED_SUBSYSTEM);
        if (managedType == null) {
            return false;
        }

        for (Element element :
                roundEnvironment.getElementsAnnotatedWith(
                        elements.getTypeElement(STATE_ACTION_ANNOTATION))) {
            if (!(element instanceof ExecutableElement method)) {
                error(element, "@StateAction can only annotate a method");
                continue;
            }
            if (!seenMethods.add(method.toString() + "@" + method.getEnclosingElement())) {
                continue;
            }

            validateMethod(method);
            Element enclosingElement = method.getEnclosingElement();
            if (!(enclosingElement instanceof TypeElement subsystemType)) {
                error(method, "@StateAction method must be declared in a subsystem class");
                continue;
            }

            TypeElement stateType = findStateEnum(subsystemType, managedType, types);
            if (stateType == null) {
                error(
                        method,
                        "@StateAction method must be declared in a class extending "
                                + "ManagedSubsystem with a concrete state enum type");
                continue;
            }

            Set<String> declaredStateNames = new HashSet<>();
            for (Element enumConstant : ElementFilter.fieldsIn(elements.getAllMembers(stateType))) {
                if (enumConstant.getKind() == ElementKind.ENUM_CONSTANT) {
                    declaredStateNames.add(enumConstant.getSimpleName().toString());
                }
            }

            AnnotationMirror actionAnnotation = findActionAnnotation(method);
            if (actionAnnotation == null) continue;
            for (String stateName : getStateNames(actionAnnotation, elements, method)) {
                if (!declaredStateNames.contains(stateName)) {
                    error(
                            method,
                            "Unknown state '"
                                    + stateName
                                    + "' for enum "
                                    + stateType.getQualifiedName());
                    continue;
                }

                String key = subsystemType.getQualifiedName() + "#" + stateName;
                Element previous = registeredStates.putIfAbsent(key, method);
                if (previous != null) {
                    error(
                            method,
                            "State '"
                                    + stateName
                                    + "' already has a @StateAction method: "
                                    + previous.getSimpleName());
                }
            }
        }
        return true;
    }

    private void validateMethod(ExecutableElement method) {
        Set<Modifier> modifiers = method.getModifiers();
        if (!modifiers.contains(Modifier.PRIVATE)
                || modifiers.contains(Modifier.STATIC)
                || !method.getParameters().isEmpty()
                || method.getReturnType().getKind() != javax.lang.model.type.TypeKind.VOID) {
            error(method, "@StateAction method must be private, non-static, no-argument, and void");
        }
    }

    private TypeElement findStateEnum(
            TypeElement subsystemType, TypeElement managedType, Types types) {
        return findStateEnum(subsystemType.asType(), managedType, types, new HashSet<>());
    }

    private TypeElement findStateEnum(
            TypeMirror current, TypeElement managedType, Types types, Set<String> visited) {
        if (!(current instanceof DeclaredType declaredType)) return null;
        String currentName = types.erasure(current).toString();
        if (!visited.add(currentName + current.toString())) return null;

        if (types.isSameType(types.erasure(current), types.erasure(managedType.asType()))) {
            if (declaredType.getTypeArguments().isEmpty()) return null;
            TypeMirror stateArgument = declaredType.getTypeArguments().getFirst();
            Element stateElement = types.asElement(stateArgument);
            if (stateElement instanceof TypeElement stateType
                    && stateType.getKind() == ElementKind.ENUM) {
                return stateType;
            }
            return null;
        }

        for (TypeMirror parent : types.directSupertypes(current)) {
            TypeElement stateType = findStateEnum(parent, managedType, types, visited);
            if (stateType != null) return stateType;
        }
        return null;
    }

    private AnnotationMirror findActionAnnotation(ExecutableElement method) {
        for (AnnotationMirror mirror : method.getAnnotationMirrors()) {
            Element annotationElement = mirror.getAnnotationType().asElement();
            if (annotationElement instanceof TypeElement annotationType
                    && annotationType.getQualifiedName().contentEquals(STATE_ACTION_ANNOTATION)) {
                return mirror;
            }
        }
        return null;
    }

    private List<String> getStateNames(
            AnnotationMirror mirror, Elements elements, Element annotatedElement) {
        List<String> names = new ArrayList<>();
        for (Map.Entry<? extends ExecutableElement, ? extends AnnotationValue> entry :
                elements.getElementValuesWithDefaults(mirror).entrySet()) {
            if (!entry.getKey().getSimpleName().contentEquals("value")) continue;
            Object value = entry.getValue().getValue();
            if (value instanceof java.util.List<?> values) {
                for (Object item : values) {
                    if (item instanceof AnnotationValue annotationValue
                            && annotationValue.getValue() instanceof String stateName) {
                        names.add(stateName);
                    }
                }
            }
        }
        if (names.isEmpty()) {
            processingEnv
                    .getMessager()
                    .printMessage(
                            Diagnostic.Kind.ERROR,
                            "@StateAction must name at least one state",
                            annotatedElement);
        }
        return names;
    }

    private void error(Element element, String message) {
        processingEnv.getMessager().printMessage(Diagnostic.Kind.ERROR, message, element);
    }
}
