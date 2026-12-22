package org.team7525.subsystem.opmodes;

/**
 * Small application-level scope selector shared by OpModes and trigger logic. The value changes
 * only in OpMode lifecycle methods; this is not mechanism state.
 */
public final class OpModeContext {
    public enum Scope {
        NONE,
        COMPETITION,
        TUNING,
        SYSID
    }

    private static volatile Scope activeScope = Scope.NONE;

    private OpModeContext() {}

    public static Scope getActiveScope() {
        return activeScope;
    }

    public static boolean isActive(Scope scope) {
        return activeScope == scope;
    }

    public static void setActiveScope(Scope scope) {
        activeScope = scope == null ? Scope.NONE : scope;
    }
}
