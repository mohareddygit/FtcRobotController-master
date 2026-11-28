package org.firstinspires.ftc.teamcode;

import static com.qualcomm.robotcore.hardware.DcMotor.ZeroPowerBehavior.BRAKE;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.util.ElapsedTime;

@Autonomous(name="NachoBuzzAuto", group="Autonomous")
public class BioBuzzSpacerBotAuto extends LinearOpMode {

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

    // Encoder Math Constants (Based on goBILDA 5203 Series 19.2:1 Yellow Jacket Motors)
    static final double COUNTS_PER_MOTOR_REV  = 537.7;    
    static final double WHEEL_DIAMETER_INCHES = 3.77953;  // 96mm wheels
    static final double COUNTS_PER_INCH       = (COUNTS_PER_MOTOR_REV) / (WHEEL_DIAMETER_INCHES * 3.14159);

    private ElapsedTime runtime = new ElapsedTime();

    @Override
    public void runOpMode() {
        telemetry.addData("Status", "Initializing Robot Hardware for Auto...");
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

        // 5. Reset Encoders for precise navigation
        leftDrive.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        rightDrive.setMode(DcMotor.RunMode.STOP_AND_RESET_ENCODER);
        
        leftDrive.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        rightDrive.setMode(DcMotor.RunMode.RUN_USING_ENCODER);

        telemetry.addData("Status", "Initialization Complete. Encoders Reset.");
        telemetry.update();

        // Wait for the game to start (driver presses PLAY)
        waitForStart();

        if (opModeIsActive()) {
            
            // --- STEP 1: Drive forward 24 inches to get into scoring position ---
            telemetry.addData("Auto Step", "Driving to Score Position...");
            telemetry.update();
            encoderDrive(0.5, 2.0, 2.0, 4.0); // Drive 24 inches forward with a 4s timeout

            // --- STEP 2: Spin up the Flywheel Motor ---
            telemetry.addData("Auto Step", "Spinning up launcher...");
            telemetry.update();
            flywheelMotor.setPower(1.0);
            sleep(400); // Wait exactly 0.4 seconds to match TeleOp spin-up timing requirements

            // --- STEP 3: Deploy the Spacer Servo Gate & Feed Pollen ---
            telemetry.addData("Auto Step", "Releasing Spacer & Scoring...");
            telemetry.update();
            spacerServo.setPosition(SERVO_OPEN_POS); // Open gate
            intakeMotor.setPower(1.0);               // Push pre-loads through the system
            sleep(2000);                             // Give 2 seconds to complete the score

            // Stop scoring mechanisms safely
            intakeMotor.setPower(0.0);
            flywheelMotor.setPower(0.0);
            spacerServo.setPosition(SERVO_CLOSED_POS);

            // --- STEP 4: Reverse 12 inches to clear the element and park ---
            telemetry.addData("Auto Step", "Backing up to Park...");
            telemetry.update();
            encoderDrive(0.4, -2.0, -2.0, 3.0); // Back up 12 inches with a 3s timeout

            telemetry.addData("Status", "Autonomous Complete.");
            telemetry.update();
        }
    }

    /**
     * Absolute encoder-based helper method to move precise distances.
     */
    public void encoderDrive(double speed, double leftInches, double rightInches, double timeoutS) {
        int newLeftTarget;
        int newRightTarget;

        if (opModeIsActive()) {
            // Calculate absolute target encoder ticks
            newLeftTarget = leftDrive.getCurrentPosition() + (int)(leftInches * COUNTS_PER_INCH);
            newRightTarget = rightDrive.getCurrentPosition() + (int)(rightInches * COUNTS_PER_INCH);
            
            leftDrive.setTargetPosition(newLeftTarget);
            rightDrive.setTargetPosition(newRightTarget);

            // Set modes to drive to positions
            leftDrive.setMode(DcMotor.RunMode.RUN_TO_POSITION);
            rightDrive.setMode(DcMotor.RunMode.RUN_TO_POSITION);

            // Begin moving
            runtime.reset();
            leftDrive.setPower(Math.abs(speed));
            rightDrive.setPower(Math.abs(speed));

            // Keep looping until the motors reach target positions or timeout passes
            while (opModeIsActive() && (runtime.seconds() < timeoutS) && 
                  (leftDrive.isBusy() && rightDrive.isBusy())) {
                telemetry.addData("Path Running", "Targets: L[%d] R[%d]", newLeftTarget, newRightTarget);
                telemetry.addData("Current Position", "Actual: L[%d] R[%d]", leftDrive.getCurrentPosition(), rightDrive.getCurrentPosition());
                telemetry.update();
            }

            // Halt motor movement
            leftDrive.setPower(0);
            rightDrive.setPower(0);

            // Restore baseline encoder tracking modes
            leftDrive.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
            rightDrive.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        }
    }
}
