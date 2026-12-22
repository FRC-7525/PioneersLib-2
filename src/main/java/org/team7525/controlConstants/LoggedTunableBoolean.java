package org.team7525.controlConstants;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.littletonrobotics.junction.networktables.LoggedNetworkBoolean;

/**
 * Boolean equivalent of LoggedTunableNumber. Reads from the dashboard only when tuning is enabled;
 * otherwise it always returns the supplied default value.
 */
public class LoggedTunableBoolean implements BooleanSupplier {
    private static final String TABLE_KEY = "/Tuning";

    private final boolean tuningEnabled;
    private final boolean defaultValue;
    private final LoggedNetworkBoolean dashboardValue;
    private final Map<Integer, Boolean> lastHasChangedValues = new HashMap<>();

    public LoggedTunableBoolean(String dashboardKey, boolean tuningEnabled, boolean defaultValue) {
        this.tuningEnabled = tuningEnabled;
        this.defaultValue = defaultValue;
        dashboardValue =
                tuningEnabled
                        ? new LoggedNetworkBoolean(TABLE_KEY + "/" + dashboardKey, defaultValue)
                        : null;
    }

    /** Returns the dashboard value in tuning mode, or the default value otherwise. */
    public boolean get() {
        return tuningEnabled ? dashboardValue.get() : defaultValue;
    }

    /** Checks whether this value changed since the caller last checked it. */
    public boolean hasChanged(int id) {
        boolean currentValue = get();
        Boolean lastValue = lastHasChangedValues.put(id, currentValue);
        return lastValue == null || currentValue != lastValue;
    }

    /** Runs an action when any supplied tunable boolean changes. */
    public static void ifChanged(
            int id, Consumer<boolean[]> action, LoggedTunableBoolean... values) {
        boolean anyChanged = false;
        for (LoggedTunableBoolean value : values) {
            anyChanged |= value.hasChanged(id);
        }
        if (anyChanged) {
            boolean[] currentValues = new boolean[values.length];
            for (int index = 0; index < values.length; index++) {
                currentValues[index] = values[index].get();
            }
            action.accept(currentValues);
        }
    }

    /** Runs an action when any supplied tunable boolean changes. */
    public static void ifChanged(int id, Runnable action, LoggedTunableBoolean... values) {
        ifChanged(id, ignored -> action.run(), values);
    }

    @Override
    public boolean getAsBoolean() {
        return get();
    }
}
