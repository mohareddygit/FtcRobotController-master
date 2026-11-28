package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.Servo;

@TeleOp(name = "My Servo Control", group = "Tutorial")
public class FirstServoControl extends LinearOpMode {

    // 1. Declare the servo variable
    private Servo clawServo;

    @Override
    public void runOpMode() {
        // 2. Map the physical servo using the name from your hardware configuration
        clawServo = hardwareMap.get(Servo.class, "0servo");

        telemetry.addData("Status", "Initialized");
        telemetry.update();

        // Wait for the driver to press PLAY
        waitForStart();

        // Loop until STOP is pressed
        while (opModeIsActive()) {
            
            // 3. Check for gamepad button presses to set exact positions
            if (gamepad1.left_bumper) {
                // Move servo to the 0.0 position (minimum limit)
                clawServo.setPosition(0.0);
            } else if (gamepad1.circle) {
                // Move servo to the 1.0 position (maximum limit)
                clawServo.setPosition(1.0);
            } else if (gamepad1. dpad_right) {
                // Move servo exactly to the midpoint position
                clawServo.setPosition(0.5);
            }

            // Send the servo's current targeted position back to the driver screen
            telemetry.addData("Servo Position", clawServo.getPosition());
            telemetry.update();
        }
    }
}
