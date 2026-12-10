package org.team7525.subsystem.examples;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.team7525.subsystem.examples.IntakeSubsystemExample.IntakeIO;

class IntakeSubsystemExampleTest {
    private static final class TestIO implements IntakeIO {
        double pivotAngle;
        double pivotVoltage;
        double rollerVoltage;
        boolean pivotZeroed;
        int resetCount;

        @Override
        public void setPivotAngle(double angleRadians) {
            pivotAngle = angleRadians;
        }

        @Override
        public void setPivotVoltage(double voltage) {
            pivotVoltage = voltage;
        }

        @Override
        public void setRollerVoltage(double voltage) {
            rollerVoltage = voltage;
        }

        @Override
        public boolean isPivotZeroed() {
            return pivotZeroed;
        }

        @Override
        public void resetPivotPosition() {
            resetCount++;
        }
    }

    @Test
    void defaultActionAppliesEnumSetpoints() {
        TestIO io = new TestIO();
        IntakeSubsystemExample intake = new IntakeSubsystemExample("intake", io);
        intake.setState(IntakeState.INTAKING);

        intake.periodic();

        assertEquals(IntakeState.INTAKING.getPivotAngleRadians(), io.pivotAngle, 1e-9);
        assertEquals(IntakeState.INTAKING.getRollerVoltage(), io.rollerVoltage, 1e-9);
    }

    @Test
    void zeroingActionHomesAndReturnsToStowed() {
        TestIO io = new TestIO();
        IntakeSubsystemExample intake = new IntakeSubsystemExample("intake", io);
        intake.setState(IntakeState.ZEROING);

        intake.periodic();
        assertEquals(-1.0, io.pivotVoltage, 1e-9);
        assertEquals(0, io.resetCount);

        io.pivotZeroed = true;
        intake.periodic();

        assertEquals(0.0, io.pivotVoltage, 1e-9);
        assertEquals(1, io.resetCount);
        assertEquals(IntakeState.STOWED, intake.getState());
    }
}
