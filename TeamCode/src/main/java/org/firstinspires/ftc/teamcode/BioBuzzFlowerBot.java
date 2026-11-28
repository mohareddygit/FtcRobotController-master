package org.firstinspires.ftc.teamcode;

import static com.qualcomm.robotcore.hardware.DcMotor.ZeroPowerBehavior.BRAKE;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.CRServo; // Continuous Rotation Servo library
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.util.ElapsedTime;

@TeleOp(name="NachoBuzzFLower", group="Iterative Opmode")
public class BioBuzzFlowerBot extends OpMode {
    
    // Drivetrain Motors
    private DcMotor leftDrive = null;
    private DcMotor rightDrive = null;
    
    // Intake & Launcher Mechanisms
    private DcMotor intakeMotor = null;     // Secondary internal transport or ramp roller shaft
    private DcMotor flywheelMotor = null;   // Active launcher assembly
    
    // Custom Gating / Transport Spacer Servo
    private Servo spacerServo = null;

    // UPDATED: Continuous Rotation Servo driving the main Gecko Wheel collector
    private CRServo flowerServo = null; 
    
    // Servo Position Constants (Gating/Spacer Channel)
    private static final double SERVO_CLOSED_POS = 0.0; 
    private static final double SERVO_OPEN_POS = 0.5;   
    
    // Timing states for smooth deployment
    private ElapsedTime runtime = new ElapsedTime();
    private double launchTimer = -1.0;

    /*
     * These two variables store the power we need to apply to the motors. In other cases, we may
     * choose to declare these variables inside the arcadeDrive() function, instead we declare them
     * here so that we can access them in our main loop for telemetry.
     */
    double leftPower;
    double rightPower;

    // Create a variable to set to the intake.
    double intakePower;

    @Override
    public void init() {
        telemetry.addData("Status", "Initializing Robot Hardware...");
        
        // 1. Hardware Map matching REV Control Hub configurations
        leftDrive     = hardwareMap.get(DcMotor.class, "left_drive");
        rightDrive    = hardwareMap.get(DcMotor.class, "right_drive");
        intakeMotor   = hardwareMap.get(DcMotor.class, "intake");
        flywheelMotor = hardwareMap.get(DcMotor.class, "launcher");
        spacerServo   = hardwareMap.get(Servo.class, "spacer");

        // Map the continuous rotation Gecko Wheel servo
        flowerServo   = hardwareMap.get(CRServo.class, "flower_servo");

        // 2. Configure Directions
        leftDrive.setDirection(DcMotor.Direction.FORWARD);
        rightDrive.setDirection(DcMotor.Direction.REVERSE);
        intakeMotor.setDirection(DcMotor.Direction.FORWARD);
        flywheelMotor.setDirection(DcMotor.Direction.FORWARD);
        
        /*
         * Note: If the Gecko Wheel servo spins backward and pushes pollen away 
         * instead of pulling it in, change FORWARD to REVERSE below.
         */
        flowerServo.setDirection(CRServo.Direction.FORWARD);

        // Set zero power behavior for precise driving stops
        leftDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        rightDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        intakeMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        
        // 3. Set Initial Servo Status
        spacerServo.setPosition(SERVO_CLOSED_POS);
        flowerServo.setPower(0.0); // Keep collection servo stationary at startup
        
        telemetry.addData("Status", "Initialization Complete. Gecko Wheel CR Servo Active.");
    }

    @Override
    public void init_loop() {}

    @Override
    public void start() {
        runtime.reset();
    }

    @Override
    public void loop() {
        // --- 1. DRIVETRAIN (Arcade Drive Setup) ---
        arcadeDrive(-gamepad1.left_stick_y, gamepad1.right_stick_x);

        // --- 2. GECKO WHEEL COLLECTION PIPELINE ---
        /*
         * Right Trigger provides positive power input (Suck pollen into the bot).
         * Left Trigger provides negative power input (Spit pollen out / Clear jams).
         */
        intakePower = gamepad1.right_trigger - gamepad1.left_trigger;

        // Drive both your transport motor and the Gecko Wheel servo in sync
        intakeMotor.setPower(intakePower);
        flowerServo.setPower(intakePower); 

        // --- 3. AUTOMATED FLYWHEEL & SPACER TIMING ---
        // Pressing Right Bumper activates automated sequential firing
        if (gamepad1.right_bumper) {
            flywheelMotor.setPower(1.0); // Spin up shooter flywheel to peak velocity
            
            if (launchTimer < 0) {
                // Mark timestamp when button was initially pressed
                launchTimer = runtime.seconds();
            }
            
            // Allow flywheel 0.4 seconds to reach RPM before lifting spacer gate
            if (runtime.seconds() - launchTimer > 0.4) {
                spacerServo.setPosition(SERVO_OPEN_POS); 
            } else {
                spacerServo.setPosition(SERVO_CLOSED_POS);
            }
        } 
        // Manual override: Force open spacer gate via 'A' button if clearing jams
        else if (gamepad1.a) {
            flywheelMotor.setPower(0.0);
            spacerServo.setPosition(SERVO_OPEN_POS);
            launchTimer = -1.0;
        } 
        // Default idle state
        else {
            flywheelMotor.setPower(0.0);
            spacerServo.setPosition(SERVO_CLOSED_POS);
            launchTimer = -1.0; // Reset tracking timestamp
        }

        // --- 4. TELEMETRY MONITORING ---
        telemetry.addData("Runtime", "%.1f seconds", runtime.seconds());
        telemetry.addData("Drive Motors", "L: %.2f | R: %.2f", leftPower, rightPower);
        telemetry.addData("Intake Power", "%.2f", intakePower);
        telemetry.addData("Spacer Position", "%.2f", spacerServo.getPosition());
        telemetry.addData("Flywheel Power", "%.2f", flywheelMotor.getPower());
    }

    @Override
    public void stop() {
        leftDrive.setPower(0);
        rightDrive.setPower(0);
        intakeMotor.setPower(0);
        flywheelMotor.setPower(0);
        spacerServo.setPosition(SERVO_CLOSED_POS);
        flowerServo.setPower(0.0); // Cut all power to the Gecko Wheel roller on stop
    }

    void arcadeDrive(double forward, double rotate) {
        leftPower = forward + rotate;
        rightPower = forward - rotate;

        /*
         * Send calculated power to motors
         */
        leftDrive.setPower(leftPower);
        rightDrive.setPower(rightPower);
    }
}
