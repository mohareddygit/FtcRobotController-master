package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;

@Autonomous(name = "NachoBuzzAutoFar", group = "Autonomous")
public class NachoBuzzAutoFar extends LinearOpMode {

    // Drivetrain Motors
    private DcMotor leftDrive = null;
    private DcMotor rightDrive = null;

    // Intake & Launcher Mechanisms
    private DcMotor intakeMotor = null;
    private DcMotor flywheelMotor = null;

    // Continuous Rotation Servos
    private CRServo spacerServo = null;
    private CRServo flowerServo = null;

    // Constants matching NachoBuzzTeleOp4
    private static final double SPIN_STOP_POWER       = 0.0;
    private static final double FLYWHEEL_TARGET_POWER = 0.65;
    private static final double SPACER_FEED_POWER     = 0.85;

    // --- TUNING CONSTANTS (Adjust on your practice field!) ---
    private static final double DRIVE_SPEED                    = 0.5;
    private static final double TURN_SPEED                     = 0.4;
    private static final long FLYWHEEL_SPINUP_MS               = 1500; // 1.5 sec spin-up before feeding
    private static final long SPACER_FEED_MS                   = 8500; // 8.5 sec feeding (1.5 + 8.5 = 10 sec total)

    //try playing with the following values
    private static final long FIRST_BACKWARD_MS                = 500;  // Time for initial backward drive
    private static final long TURN_LEFT_90_MS                  = 750;  // Step 4: Time for ~90-degree left turn
    private static final long SECOND_BACKWARD_MS               = 1300; // Step 5: Second backward drive
    private static final long PAUSE_AFTER_SECOND_BACKWARD_MS   = 1000; // Step 6: 1-second sleep after second backward
    private static final long TURN_RIGHT_50_MS                 = 500;  // Step 7: Turn right
    private static final long FINAL_BACKWARD_MS                = 3000; // Step 8: Final backward drive

    //end of play
    @Override
    public void runOpMode() {
        // 1. Hardware Map matching REV Control Hub configurations
        leftDrive     = hardwareMap.get(DcMotor.class, "left_drive");
        rightDrive    = hardwareMap.get(DcMotor.class, "right_drive");
        intakeMotor   = hardwareMap.get(DcMotor.class, "intake");
        flywheelMotor = hardwareMap.get(DcMotor.class, "launcher");

        spacerServo   = hardwareMap.get(CRServo.class, "spacer");
        flowerServo   = hardwareMap.get(CRServo.class, "flower_servo");

        // 2. Configure Directions (Copied directly from NachoBuzzTeleOp4)
        leftDrive.setDirection(DcMotor.Direction.FORWARD);
        rightDrive.setDirection(DcMotor.Direction.REVERSE);
        intakeMotor.setDirection(DcMotor.Direction.FORWARD);
        flywheelMotor.setDirection(DcMotor.Direction.FORWARD);

        spacerServo.setDirection(CRServo.Direction.REVERSE);
        flowerServo.setDirection(CRServo.Direction.REVERSE);

        // 3. Zero Power Behavior
        leftDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        rightDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        intakeMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);

        // 4. Ensure all mechanisms start stopped
        stopAll();

        telemetry.addData("Status", "Initialized. Ready for Start.");
        telemetry.update();

        waitForStart();

        if (opModeIsActive()) {
            // STEP 1: Start shooting flywheel motor first and let it reach speed
            telemetry.addData("Step 1", "Spinning up flywheel...");
            telemetry.update();
            flywheelMotor.setPower(FLYWHEEL_TARGET_POWER);
            sleep(FLYWHEEL_SPINUP_MS);

            // STEP 2: Rotate spacer servo to feed pieces into the flywheel
            telemetry.addData("Step 2", "Feeding with spacer servo...");
            telemetry.update();
            spacerServo.setPower(SPACER_FEED_POWER);
            sleep(SPACER_FEED_MS);

            // Stop shooter and spacer before driving
            flywheelMotor.setPower(SPIN_STOP_POWER);
            spacerServo.setPower(SPIN_STOP_POWER);

            // STEP 3: Move backward
            telemetry.addData("Step 3", "Driving backward...");
            telemetry.update();
            drive(-DRIVE_SPEED, -DRIVE_SPEED, FIRST_BACKWARD_MS);

            // STEP 4: Turn left (left wheels backward, right wheels forward)
            telemetry.addData("Step 4", "Turning left...");
            telemetry.update();
            drive(-TURN_SPEED, TURN_SPEED, TURN_LEFT_90_MS);

            // STEP 5: Second backward drive
            telemetry.addData("Step 5", "Second backward drive...");
            telemetry.update();
            drive(-DRIVE_SPEED, -DRIVE_SPEED, SECOND_BACKWARD_MS);

            // STEP 6: Sleep 1 second before rotating right
            telemetry.addData("Step 6", "Pausing 1 second...");
            telemetry.update();
            sleep(PAUSE_AFTER_SECOND_BACKWARD_MS);

            // STEP 7: Rotate right (left wheels forward, right wheels backward)
            telemetry.addData("Step 7", "Rotating right...");
            telemetry.update();
            drive(TURN_SPEED, -TURN_SPEED, TURN_RIGHT_50_MS);

            // STEP 8: Final backward drive
            telemetry.addData("Step 8", "Final backward drive...");
            telemetry.update();
            drive(-DRIVE_SPEED, -DRIVE_SPEED, FINAL_BACKWARD_MS);

            // Finish safely
            stopAll();
            telemetry.addData("Status", "Autonomous Complete.");
            telemetry.update();
        }
    }

    private void drive(double leftPower, double rightPower, long durationMs) {
        if (!opModeIsActive()) return;
        leftDrive.setPower(leftPower);
        rightDrive.setPower(rightPower);
        sleep(durationMs);
        leftDrive.setPower(0);
        rightDrive.setPower(0);
        sleep(150); // Brief pause between movements for stability
    }

    private void stopAll() {
        leftDrive.setPower(0);
        rightDrive.setPower(0);
        intakeMotor.setPower(0);
        flywheelMotor.setPower(0);
        spacerServo.setPower(SPIN_STOP_POWER);
        flowerServo.setPower(SPIN_STOP_POWER);
    }
}
