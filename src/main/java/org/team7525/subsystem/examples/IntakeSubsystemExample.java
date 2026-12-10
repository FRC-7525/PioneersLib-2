package org.team7525.subsystem.examples;

import java.util.Objects;
import org.team7525.subsystem.ManagedSubsystem;
import org.team7525.subsystem.annotations.StateAction;

/**
 * Example pivot-and-roller intake showing enum setpoints, default state behavior, and a special
 * zeroing action. Implement {@link IntakeIO} with the robot's motor controllers and sensors.
 */
public final class IntakeSubsystemExample extends ManagedSubsystem<IntakeState> {

    private static final double ZEROING_PIVOT_VOLTS = -1.0;

    /** Hardware boundary for this example; robot code supplies a concrete implementation. */
    public interface IntakeIO {
        void setPivotAngle(double angleRadians);

        void setPivotVoltage(double voltage);

        void setRollerVoltage(double voltage);

        boolean isPivotZeroed();

        void resetPivotPosition();
    }

    private final IntakeIO io;

    public IntakeSubsystemExample(String name, IntakeIO io) {
        super(name, IntakeState.STOWED);
        this.io = Objects.requireNonNull(io, "io");
    }

    /** Applies the setpoints carried by the current state. */
    @Override
    protected void runDefaultState() {
        IntakeState currentState = getState();
        io.setPivotAngle(currentState.getPivotAngleRadians());
        io.setRollerVoltage(currentState.getRollerVoltage());
    }

    /** Homes the pivot, then returns to the normal stowed behavior. */
    @StateAction("ZEROING")
    private void runZeroing() {
        io.setRollerVoltage(getState().getRollerVoltage());
        if (io.isPivotZeroed()) {
            io.setPivotVoltage(0.0);
            io.resetPivotPosition();
            setState(IntakeState.STOWED);
        } else {
            io.setPivotVoltage(ZEROING_PIVOT_VOLTS);
        }
    }
}
