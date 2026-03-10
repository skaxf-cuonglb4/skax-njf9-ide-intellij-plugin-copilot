package com.nexcore.nexcore.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a method diagram with its flow and database queries.
 */
public class MethodDiagram {
    private final String className;
    private final String methodName;
    private final String fullSignature;
    private final List<DiagramStep> steps;

    public MethodDiagram(String className, String methodName, String fullSignature) {
        this.className = className;
        this.methodName = methodName;
        this.fullSignature = fullSignature;
        this.steps = new ArrayList<>();
    }

    public void addStep(DiagramStep step) {
        steps.add(step);
    }

    public String getClassName() {
        return className;
    }

    public String getMethodName() {
        return methodName;
    }

    public String getFullSignature() {
        return fullSignature;
    }

    public List<DiagramStep> getSteps() {
        return steps;
    }

    /**
     * Represents a single step in the method flow.
     */
    public static class DiagramStep {
        private final StepType type;
        private final String description;
        private final String code;
        private final String sqlQuery;
        private final boolean hasNullCheck;

        // Call graph information
        private final String calledClassName;
        private final String calledMethodName;
        private final String calledMethodSignature;

        public DiagramStep(StepType type, String description, String code) {
            this(type, description, code, null, false);
        }

        public DiagramStep(StepType type, String description, String code, String sqlQuery, boolean hasNullCheck) {
            this(type, description, code, sqlQuery, hasNullCheck, null, null, null);
        }

        public DiagramStep(StepType type, String description, String code, String sqlQuery, boolean hasNullCheck,
                          String calledClassName, String calledMethodName, String calledMethodSignature) {
            this.type = type;
            this.description = description;
            this.code = code;
            this.sqlQuery = sqlQuery;
            this.hasNullCheck = hasNullCheck;
            this.calledClassName = calledClassName;
            this.calledMethodName = calledMethodName;
            this.calledMethodSignature = calledMethodSignature;
        }

        public StepType getType() {
            return type;
        }

        public String getDescription() {
            return description;
        }

        public String getCode() {
            return code;
        }

        public String getSqlQuery() {
            return sqlQuery;
        }

        public boolean hasNullCheck() {
            return hasNullCheck;
        }

        public boolean hasSqlQuery() {
            return sqlQuery != null && !sqlQuery.isEmpty();
        }

        public boolean hasMethodCall() {
            return calledClassName != null;
        }

        public String getCalledClassName() {
            return calledClassName;
        }

        public String getCalledMethodName() {
            return calledMethodName;
        }

        public String getCalledMethodSignature() {
            return calledMethodSignature;
        }
    }

    /**
     * Types of diagram steps.
     */
    public enum StepType {
        INQUIRE,          // 계약된 단건 조회 (Single record lookup)
        SELECT,           // 계약 정보 SELECT (Data select)
        NULL_CHECK,       // (record = null && record) - Null check
        PROCESS,          // 계약정보 단건 조회 (Data processing)
        RESPONSE          // Response data
    }
}

