package org.firstinspires.ftc.teamcode;

import static com.qualcomm.robotcore.hardware.DcMotor.ZeroPowerBehavior.BRAKE;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.Servo;

@Autonomous(name="NachoBuzz: Multi-Fire Auto (No Encoders)", group="Autonomous")
public class BioBuzzSpacerBotAutoMultiFire extends LinearOpMode {

    // Drivetrain Motors
    private DcMotor leftDrive = null;
    private DcMotor rightDrive = null;
    
    // Intake & Launcher Mechanisms
    private DcMotor intakeMotor = null;
    private DcMotor flywheelMotor = null;
    
    // Custom Gating / Transport Spacer Servo
    private Servo spacerServo = null;
    
    // Servo Position Constants (Mirrored from TeleOp)
    private static final double SERVO_CLOSED_POS = 0.0; 
    private static final double SERVO_OPEN_POS = 0.5;   

    @Override
    public void runOpMode() {
        telemetry.addData("Status", "Initializing Robot Hardware (Multi-Fire)...");
        telemetry.update();
        
        // 1. Hardware Map matching TeleOp precisely
        leftDrive     = hardwareMap.get(DcMotor.class, "left_drive");
        rightDrive    = hardwareMap.get(DcMotor.class, "right_drive");
        intakeMotor   = hardwareMap.get(DcMotor.class, "intake");
        flywheelMotor = hardwareMap.get(DcMotor.class, "launcher");
        spacerServo   = hardwareMap.get(Servo.class, "spacer");

        // 2. Configure Directions
        leftDrive.setDirection(DcMotor.Direction.FORWARD);
        rightDrive.setDirection(DcMotor.Direction.REVERSE);
        intakeMotor.setDirection(DcMotor.Direction.FORWARD);
        flywheelMotor.setDirection(DcMotor.Direction.FORWARD);

        // 3. Set Brake Behaviors
        leftDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        rightDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        intakeMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        
        // 4. Initial Position Setup
        spacerServo.setPosition(SERVO_CLOSED_POS);

        telemetry.addData("Status", "Initialization Complete. Ready.");
        telemetry.update();

        // Wait for the game to start (driver presses PLAY)
        waitForStart();

        if (opModeIsActive()) {
            
            // --- STEP 1: Drive forward toward scoring position ---
            telemetry.addData("Auto Step", "Driving Forward...");
            telemetry.update();
            leftDrive.setPower(0.5);
            rightDrive.setPower(0.5);
            sleep(1200); // Drive forward at 50% power for 1.2 seconds

            // Stop the drivetrain completely before launching
            leftDrive.setPower(0.0);
            rightDrive.setPower(0.0);
            sleep(200); // Small pause to let the bot stabilize

            // --- STEP 2: Spin up the Flywheel Motor ---
            telemetry.addData("Auto Step", "Spinning up launcher...");
            telemetry.update();
            flywheelMotor.setPower(1.0);
            sleep(400); // Wait exactly 0.4 seconds to match TeleOp spin-up timing requirements

            // --- STEP 3: Multi-Fire Servo Gate Loop (Repeats 5 more times) ---
            // Keep the intake running continuously to push game pieces forward
            intakeMotor.setPower(1.0);               

            // Runs total of 6 cycles (Initial release + 5 additional cycles)
            for (int i = 0; i <= 5; i++) {
                if (!opModeIsActive()) break; // Safety exit check

                telemetry.addData("Auto Step", "Scoring - Cycle %d/6", (i + 1));
                telemetry.update();

                // Open the gate to let a piece pass into the launcher wheels
                spacerServo.setPosition(SERVO_OPEN_POS);
                sleep(300); // Wait 0.3 seconds for servo to travel and piece to exit

                // Close the gate to stop the next piece and allow the flywheel to regain RPM speed
                spacerServo.setPosition(SERVO_CLOSED_POS);
                sleep(400); // Wait 0.4 seconds to settle the stack and recover launcher speed
            }

            // Stop scoring mechanisms safely post-loop
            intakeMotor.setPower(0.0);
            flywheelMotor.setPower(0.0);
            spacerServo.setPosition(SERVO_CLOSED_POS);
            sleep(200);

            // --- STEP 4: Reverse to clear the element and park ---
            telemetry.addData("Auto Step", "Backing up to Park...");
            telemetry.update();
            leftDrive.setPower(-0.4);
            rightDrive.setPower(-0.4);
            sleep(800); // Reverse at 40% power for 0.8 seconds

            // Final stop for all drive motor power
            leftDrive.setPower(0.0);
            rightDrive.setPower(0.0);

            telemetry.addData("Status", "Autonomous Complete.");
            telemetry.update();
        }
    }
}
