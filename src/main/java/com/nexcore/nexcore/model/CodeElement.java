package com.nexcore.nexcore.model;

import com.intellij.psi.PsiMethod;
import com.intellij.psi.PsiParameter;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a single code element within a source file.
 * <p>
 * A code element can be a package declaration, class, interface, enum,
 * annotation, method, or field. This class is used to store metadata
 * about code structure for display in the tree view.
 * </p>
 *
 * <h2>Why we use this:</h2>
 * <ul>
 *   <li>Data Transfer: Clean way to transfer code analysis results between layers</li>
 *   <li>Type Safety: Strongly typed instead of using raw strings or maps</li>
 *   <li>Immutability: Final fields prevent accidental modification</li>
 * </ul>
 *
 * <h2>Example Usage:</h2>
 * <pre>
 * CodeElement classElement = new CodeElement("Class", "UserService");
 * CodeElement methodElement = new CodeElement("Method", "getUserById(int id)");
 * CodeElement fieldElement = new CodeElement("Field", "userName");
 * </pre>
 *
 * @author Your Team
 * @version 1.0
 * @since 1.0
 */
public class CodeElement {

    /**
     * The type of code element.
     * <p>
     * Common values include:
     * <ul>
     *   <li>"Package" - Package declaration</li>
     *   <li>"Class" - Class declaration</li>
     *   <li>"Interface" - Interface declaration</li>
     *   <li>"Enum" - Enum declaration</li>
     *   <li>"Annotation" - Annotation type</li>
     *   <li>"Method" - Method declaration</li>
     *   <li>"Field" - Field/variable declaration</li>
     * </ul>
     * </p>
     */
    private final String type;

    /**
     * The name of the code element.
     * <p>
     * Examples:
     * <ul>
     *   <li>For Package: "com.example.demo1.services"</li>
     *   <li>For Class: "AuthenticationService"</li>
     *   <li>For Method: "authenticate(String username, String password)"</li>
     *   <li>For Field: "isAuthenticated"</li>
     * </ul>
     * </p>
     */
    private final String name;

    /**
     * Reference to the PSI method (for method elements only).
     */
    private PsiMethod psiMethod;

    /**
     * List of method parameters (for method elements only).
     */
    private List<MethodParameter> parameters;

    /**
     * Creates a new CodeElement with the specified type and name.
     *
     * @param type The type of code element (e.g., "Class", "Method", "Field")
     * @param name The name of the element
     * @throws IllegalArgumentException if type or name is null or empty
     */
    public CodeElement(String type, String name) {
        if (type == null || type.trim().isEmpty()) {
            throw new IllegalArgumentException("Type cannot be null or empty");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Name cannot be null or empty");
        }
        this.type = type;
        this.name = name;
        this.parameters = new ArrayList<>();
    }

    /**
     * Creates a new CodeElement with PSI method reference (for methods).
     *
     * @param type The type of code element (should be "Method")
     * @param name The name of the element
     * @param psiMethod The PSI method reference
     */
    public CodeElement(String type, String name, PsiMethod psiMethod) {
        this(type, name);
        this.psiMethod = psiMethod;
        if (psiMethod != null) {
            this.parameters = new ArrayList<>();
            for (PsiParameter param : psiMethod.getParameterList().getParameters()) {
                String paramType = param.getType().getPresentableText();
                String paramName = param.getName();
                this.parameters.add(new MethodParameter(paramName, paramType));
            }
        }
    }

    /**
     * Gets the type of this code element.
     *
     * @return The element type (never null or empty)
     */
    public String getType() {
        return type;
    }

    /**
     * Gets the name of this code element.
     *
     * @return The element name (never null or empty)
     */
    public String getName() {
        return name;
    }

    /**
     * Gets the PSI method reference (for method elements).
     *
     * @return The PSI method, or null if not a method
     */
    public PsiMethod getPsiMethod() {
        return psiMethod;
    }

    /**
     * Gets the list of method parameters (for method elements).
     *
     * @return The list of parameters
     */
    public List<MethodParameter> getParameters() {
        return parameters;
    }

    /**
     * Checks if this element is a method.
     *
     * @return true if this is a method element
     */
    public boolean isMethod() {
        return "Method".equals(type) && psiMethod != null;
    }

    /**
     * Checks if this element is a class.
     * <p>
     * This method returns true if the element type is "Class".
     * Used for context menu and diagram generation.
     * </p>
     *
     * @return true if this is a class element
     */
    public boolean isClass() {
        return "Class".equals(type);
    }

    /**
     * Checks if this element is an interface.
     *
     * @return true if this is an interface element
     */
    public boolean isInterface() {
        return "Interface".equals(type);
    }

    /**
     * Checks if this element is an enum.
     *
     * @return true if this is an enum element
     */
    public boolean isEnum() {
        return "Enum".equals(type);
    }

    /**
     * Checks if this element is a field.
     *
     * @return true if this is a field element
     */
    public boolean isField() {
        return "Field".equals(type);
    }

    /**
     * Checks if this element is an annotation.
     *
     * @return true if this is an annotation element
     */
    public boolean isAnnotation() {
        return "Annotation".equals(type);
    }

    /**
     * Returns a string representation of this code element.
     * <p>
     * Format: "Type: Name"<br>
     * Example: "Class: AuthenticationService"
     * </p>
     *
     * @return A formatted string representation
     */
    @Override
    public String toString() {
        return type + ": " + name;
    }

    /**
     * Compares this code element with another object for equality.
     * <p>
     * Two CodeElements are equal if they have the same type and name.
     * </p>
     *
     * @param obj The object to compare with
     * @return true if equal, false otherwise
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;

        CodeElement that = (CodeElement) obj;
        return type.equals(that.type) && name.equals(that.name);
    }

    /**
     * Returns a hash code for this code element.
     *
     * @return Hash code based on type and name
     */
    @Override
    public int hashCode() {
        int result = type.hashCode();
        result = 31 * result + name.hashCode();
        return result;
    }

    /**
     * Inner class representing a method parameter.
     */
    public static class MethodParameter {
        private final String name;
        private final String type;
        private String testValue;

        public MethodParameter(String name, String type) {
            this.name = name;
            this.type = type;
            this.testValue = "";
        }

        public String getName() {
            return name;
        }

        public String getType() {
            return type;
        }

        public String getTestValue() {
            return testValue;
        }

        public void setTestValue(String testValue) {
            this.testValue = testValue;
        }
    }
}

