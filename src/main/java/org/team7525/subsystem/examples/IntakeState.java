package org.team7525.subsystem.examples;

import org.team7525.subsystem.SubsystemStates;

/** State setpoints for {@link IntakeSubsystemExample}; deliberately defined in a separate file. */
public enum IntakeState implements SubsystemStates {
    STOWED(0.0, 0.0),
    INTAKING(Math.toRadians(45.0), 6.0),
    OUTTAKING(Math.toRadians(45.0), -6.0),
    ZEROING(0.0, 0.0);

    private final double pivotAngleRadians;
    private final double rollerVoltage;

    IntakeState(double pivotAngleRadians, double rollerVoltage) {
        this.pivotAngleRadians = pivotAngleRadians;
        this.rollerVoltage = rollerVoltage;
    }

    public double getPivotAngleRadians() {
        return pivotAngleRadians;
    }

    public double getRollerVoltage() {
        return rollerVoltage;
    }

    @Override
    public String getStateString() {
        return name();
    }
}
