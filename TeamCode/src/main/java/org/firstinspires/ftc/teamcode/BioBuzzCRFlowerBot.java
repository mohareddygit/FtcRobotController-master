package org.firstinspires.ftc.teamcode;

import static com.qualcomm.robotcore.hardware.DcMotor.ZeroPowerBehavior.BRAKE;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.CRServo; // Continuous Rotation Servo library
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.util.ElapsedTime;

@TeleOp(name="NachoBuzzCRFlower", group="Iterative Opmode")
public class BioBuzzCRFlowerBot extends OpMode {
    
    // Drivetrain Motors
    private DcMotor leftDrive = null;
    private DcMotor rightDrive = null;
    
    // Intake & Launcher Mechanisms
    private DcMotor intakeMotor = null;     // Secondary internal transport or ramp roller shaft
    private DcMotor flywheelMotor = null;   // Active launcher assembly
    
    // UPDATED: Custom Gating / Transport Spacer Servo changed to a Continuous Rotation Servo
    private CRServo spacerServo = null;

    // Continuous Rotation Servo driving the main Gecko Wheel collector
    private CRServo flowerServo = null; 
    
    // NEW: Continuous Rotation Power Level Constants for the Spacer Gate
    private static final double SPIN_FORWARD_POWER =  1.0; // Full speed forward to feed pollen
    private static final double SPIN_REVERSE_POWER = -1.0; // Full speed reverse to clear jams
    private static final double SPIN_STOP_POWER    =  0.0; // Dead stop / Static state
    
    // Timing states for smooth deployment
    private ElapsedTime runtime = new ElapsedTime();
    private double launchTimer = -1.0;

    double leftPower;
    double rightPower;
    double intakePower;

    @Override
    public void init() {
        telemetry.addData("Status", "Initializing Robot Hardware...");
        
        // 1. Hardware Map matching REV Control Hub configurations
        leftDrive     = hardwareMap.get(DcMotor.class, "left_drive");
        rightDrive    = hardwareMap.get(DcMotor.class, "right_drive");
        intakeMotor   = hardwareMap.get(DcMotor.class, "intake");
        flywheelMotor = hardwareMap.get(DcMotor.class, "launcher");
        
        // UPDATED: Map the spacer servo as a continuous rotation class object
        spacerServo   = hardwareMap.get(CRServo.class, "spacer");

        // Map the continuous rotation Gecko Wheel servo
        flowerServo   = hardwareMap.get(CRServo.class, "flower_servo");

        // 2. Configure Directions
        leftDrive.setDirection(DcMotor.Direction.FORWARD);
        rightDrive.setDirection(DcMotor.Direction.REVERSE);
        intakeMotor.setDirection(DcMotor.Direction.FORWARD);
        flywheelMotor.setDirection(DcMotor.Direction.FORWARD);
        
        // Note: Change to REVERSE if your mechanisms spin backward
        spacerServo.setDirection(CRServo.Direction.FORWARD);
        flowerServo.setDirection(CRServo.Direction.FORWARD);

        // Set zero power behavior for precise driving stops
        leftDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        rightDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        intakeMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        
        // 3. Set Initial Servo Status to stopped
        spacerServo.setPower(SPIN_STOP_POWER);
        flowerServo.setPower(SPIN_STOP_POWER);
        
        telemetry.addData("Status", "Initialization Complete. Both CR Servos Active.");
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
        intakePower = gamepad1.right_trigger - gamepad1.left_trigger;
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
            
            // Allow flywheel 0.4 seconds to reach RPM before spinning the spacer gate
            if (runtime.seconds() - launchTimer > 0.4) {
                spacerServo.setPower(SPIN_FORWARD_POWER); // UPDATED: Continuously spin to feed pollen
            } else {
                spacerServo.setPower(SPIN_STOP_POWER);    // Hold still while spooling
            }
        } 
        // Manual override: Force continuous reverse via 'A' button if clearing launcher jams
        else if (gamepad1.a) {
            flywheelMotor.setPower(0.0);
            spacerServo.setPower(SPIN_REVERSE_POWER); // UPDATED: Spin backwards to clear objects
            launchTimer = -1.0;
        } 
        // Default idle state
        else {
            flywheelMotor.setPower(0.0);
            spacerServo.setPower(SPIN_STOP_POWER);    // UPDATED: Halt servo rotation
            launchTimer = -1.0;                       // Reset tracking timestamp
        }

        // --- 4. TELEMETRY MONITORING ---
        telemetry.addData("Runtime", "%.1f seconds", runtime.seconds());
        telemetry.addData("Drive Motors", "L: %.2f | R: %.2f", leftPower, rightPower);
        telemetry.addData("Intake/Gecko Power", "%.2f", intakePower);
        telemetry.addData("Spacer CR Power", "%.2f", spacerServo.getPower());
        telemetry.addData("Flywheel Power", "%.2f", flywheelMotor.getPower());
    }

    @Override
    public void stop() {
        leftDrive.setPower(0);
        rightDrive.setPower(0);
        intakeMotor.setPower(0);
        flywheelMotor.setPower(0);
        spacerServo.setPower(SPIN_STOP_POWER); // Cut power to the spacer wheel on stop
        flowerServo.setPower(SPIN_STOP_POWER);  // Cut power to the Gecko Wheel roller on stop
    }

    void arcadeDrive(double forward, double rotate) {
        leftPower = forward + rotate;
        rightPower = forward - rotate;

        leftDrive.setPower(leftPower);
        rightDrive.setPower(rightPower);
    }
}
