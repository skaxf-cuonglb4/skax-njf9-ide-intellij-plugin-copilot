package com.nexcore.nexcore.services;

import com.nexcore.nexcore.model.CodeElement;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.fileTypes.FileTypeManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.*;

import java.io.IOException;
import java.util.List;

/**
 * Service for generating and managing unit tests.
 */
public class UnitTestGeneratorService {

    private final Project project;

    public UnitTestGeneratorService(Project project) {
        this.project = project;
    }

    /**
     * Generates a test file for the given method with parameters.
     *
     * @param element The code element representing the method
     * @param parameters The test parameters with values
     * @return The generated test file, or null if generation failed
     */
    public PsiFile generateTestFile(CodeElement element, List<CodeElement.MethodParameter> parameters) {
        if (!element.isMethod()) {
            return null;
        }

        PsiMethod method = element.getPsiMethod();
        if (method == null) {
            return null;
        }

        PsiClass containingClass = method.getContainingClass();
        if (containingClass == null) {
            return null;
        }

        // Get test directory
        VirtualFile testDir = getOrCreateTestDirectory();
        if (testDir == null) {
            return null;
        }

        // Generate test class name
        String className = containingClass.getName();
        String testClassName = className + "Test";
        String testMethodName = "test" + capitalize(method.getName());

        // Generate test file content
        String packageName = getPackageName(containingClass);
        String testContent = generateTestContent(packageName, testClassName, testMethodName,
                                                  className, method.getName(), parameters);

        // Create or update test file
        return WriteCommandAction.runWriteCommandAction(project, (com.intellij.openapi.util.Computable<PsiFile>) () -> {
            PsiDirectory testDirectory = PsiManager.getInstance(project).findDirectory(testDir);
            if (testDirectory == null) {
                return null;
            }

            // Create package structure
            PsiDirectory targetDir = createPackageStructure(testDirectory, packageName);
            if (targetDir == null) {
                return null;
            }

            // Check if test file already exists
            String fileName = testClassName + ".java";
            PsiFile existingFile = targetDir.findFile(fileName);

            if (existingFile != null) {
                // Update existing file
                PsiJavaFile javaFile = (PsiJavaFile) existingFile;
                updateTestFile(javaFile, testMethodName, method.getName(), parameters);
                return existingFile;
            } else {
                // Create new file
                return createNewTestFile(targetDir, fileName, testContent);
            }
        });
    }

    /**
     * Gets or creates the test source directory.
     */
    private VirtualFile getOrCreateTestDirectory() {
        VirtualFile baseDir = project.getProjectFile();
        if (baseDir != null) {
            baseDir = baseDir.getParent().getParent();
        }
        if (baseDir == null) {
            return null;
        }

        try {
            VirtualFile srcDir = baseDir.findChild("src");
            if (srcDir == null) {
                srcDir = baseDir.createChildDirectory(this, "src");
            }

            VirtualFile testDir = srcDir.findChild("test");
            if (testDir == null) {
                testDir = srcDir.createChildDirectory(this, "test");
            }

            VirtualFile javaDir = testDir.findChild("java");
            if (javaDir == null) {
                javaDir = testDir.createChildDirectory(this, "java");
            }

            return javaDir;
        } catch (IOException e) {
            // Log error but return null gracefully
            return null;
        }
    }

    /**
     * Creates package structure in the test directory.
     */
    private PsiDirectory createPackageStructure(PsiDirectory baseDir, String packageName) {
        if (packageName == null || packageName.isEmpty()) {
            return baseDir;
        }

        String[] packages = packageName.split("\\.");
        PsiDirectory currentDir = baseDir;

        for (String pkg : packages) {
            PsiDirectory subDir = currentDir.findSubdirectory(pkg);
            if (subDir == null) {
                subDir = currentDir.createSubdirectory(pkg);
            }
            currentDir = subDir;
        }

        return currentDir;
    }

    /**
     * Gets the package name from a PsiClass.
     */
    private String getPackageName(PsiClass psiClass) {
        PsiFile containingFile = psiClass.getContainingFile();
        if (containingFile instanceof PsiJavaFile) {
            return ((PsiJavaFile) containingFile).getPackageName();
        }
        return "";
    }

    /**
     * Generates test file content.
     */
    private String generateTestContent(String packageName, String testClassName, String testMethodName,
                                       String targetClassName, String methodName,
                                       List<CodeElement.MethodParameter> parameters) {
        StringBuilder content = new StringBuilder();

        if (packageName != null && !packageName.isEmpty()) {
            content.append("package ").append(packageName).append(";\n\n");
        }

        content.append("import org.junit.jupiter.api.Test;\n");
        content.append("import static org.junit.jupiter.api.Assertions.*;\n\n");

        content.append("public class ").append(testClassName).append(" {\n\n");
        content.append("    @Test\n");
        content.append("    public void ").append(testMethodName).append("() {\n");
        content.append("        // Arrange\n");
        content.append("        ").append(targetClassName).append(" instance = new ").append(targetClassName).append("();\n");

        // Add parameter declarations
        for (CodeElement.MethodParameter param : parameters) {
            String value = param.getTestValue();
            if (value == null || value.isEmpty()) {
                value = getDefaultValue(param.getType());
            }
            content.append("        ").append(param.getType()).append(" ").append(param.getName())
                   .append(" = ").append(value).append(";\n");
        }

        content.append("\n        // Act\n");
        content.append("        var result = instance.").append(methodName).append("(");
        for (int i = 0; i < parameters.size(); i++) {
            if (i > 0) content.append(", ");
            content.append(parameters.get(i).getName());
        }
        content.append(");\n\n");

        content.append("        // Assert\n");
        content.append("        // TODO: Add assertions\n");
        content.append("        assertNotNull(result);\n");
        content.append("    }\n");
        content.append("}\n");

        return content.toString();
    }

    /**
     * Updates an existing test file with a new test method.
     */
    private void updateTestFile(PsiJavaFile javaFile, String testMethodName, String methodName,
                                List<CodeElement.MethodParameter> parameters) {
        PsiClass[] classes = javaFile.getClasses();
        if (classes.length == 0) {
            return;
        }

        PsiClass testClass = classes[0];

        // Check if method already exists
        PsiMethod[] methods = testClass.findMethodsByName(testMethodName, false);
        if (methods.length > 0) {
            // Method exists, update it
            // For now, we'll leave it as is
            return;
        }

        // Add new test method
        PsiElementFactory factory = JavaPsiFacade.getElementFactory(project);
        String methodText = generateTestMethodText(testMethodName, testClass.getName(), methodName, parameters);
        PsiMethod newMethod = factory.createMethodFromText(methodText, testClass);
        testClass.add(newMethod);
    }

    /**
     * Generates test method text.
     */
    private String generateTestMethodText(String testMethodName, String targetClassName,
                                          String methodName, List<CodeElement.MethodParameter> parameters) {
        StringBuilder content = new StringBuilder();
        content.append("    @Test\n");
        content.append("    public void ").append(testMethodName).append("() {\n");
        content.append("        // Arrange\n");
        content.append("        ").append(targetClassName).append(" instance = new ").append(targetClassName).append("();\n");

        for (CodeElement.MethodParameter param : parameters) {
            String value = param.getTestValue();
            if (value == null || value.isEmpty()) {
                value = getDefaultValue(param.getType());
            }
            content.append("        ").append(param.getType()).append(" ").append(param.getName())
                   .append(" = ").append(value).append(";\n");
        }

        content.append("\n        // Act\n");
        content.append("        var result = instance.").append(methodName).append("(");
        for (int i = 0; i < parameters.size(); i++) {
            if (i > 0) content.append(", ");
            content.append(parameters.get(i).getName());
        }
        content.append(");\n\n");

        content.append("        // Assert\n");
        content.append("        assertNotNull(result);\n");
        content.append("    }\n");

        return content.toString();
    }

    /**
     * Creates a new test file.
     */
    private PsiFile createNewTestFile(PsiDirectory directory, String fileName, String content) {
        PsiFile file = PsiFileFactory.getInstance(project)
                .createFileFromText(fileName, FileTypeManager.getInstance().getFileTypeByExtension("java"), content);
        return (PsiFile) directory.add(file);
    }

    /**
     * Gets default value for a type.
     */
    private String getDefaultValue(String type) {
        switch (type.toLowerCase()) {
            case "int":
            case "integer":
            case "long":
            case "short":
            case "byte":
                return "0";
            case "double":
            case "float":
                return "0.0";
            case "boolean":
                return "false";
            case "char":
            case "character":
                return "'a'";
            case "string":
                return "\"\"";
            default:
                return "null";
        }
    }

    /**
     * Capitalizes the first letter of a string.
     */
    private String capitalize(String str) {
        if (str == null || str.isEmpty()) {
            return str;
        }
        return str.substring(0, 1).toUpperCase() + str.substring(1);
    }
}

