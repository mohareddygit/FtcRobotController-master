package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;

@TeleOp(name = "My Motor Control", group = "Tutorial")
public class SecondMotorControl extends LinearOpMode {

    // 1. Declare the motor variable
    private DcMotor testMotor;

    @Override
    public void runOpMode() {
        // 2. Map the physical motor using the name from your hardware configuration
        testMotor = hardwareMap.get(DcMotor.class, "motor3");

        telemetry.addData("Status", "Initialized");
        telemetry.update();

        // Wait for the driver to press the PLAY button on the Driver Station
        waitForStart();

        // 3. Run until the driver presses the STOP button
        while (opModeIsActive()) {
            
            // Link gamepad 1's left stick Y-axis directly to the motor's power
            // Gamepad Y-axis values are inverted by default (pushing up is negative), 
            // so we invert it with a minus sign to make pushing up go forward.
            double motorPower = -gamepad1.right_stick_y;
            
            testMotor.setPower(motorPower);

            // Send feedback data back to the Driver Station screen
            telemetry.addData("Motor Power", motorPower);
            telemetry.update();
        }
    }
}
