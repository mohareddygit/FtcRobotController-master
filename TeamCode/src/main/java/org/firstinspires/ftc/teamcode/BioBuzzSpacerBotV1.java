package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.util.ElapsedTime;

@TeleOp(name="NachoBuzz", group="Iterative Opmode")
public class BioBuzzSpacerBotV1 extends OpMode {
    
    // Drivetrain Motors
    private DcMotor leftDrive = null;
    private DcMotor rightDrive = null;
    
    // Intake & Launcher Mechanisms
    private DcMotor intakeMotor = null;
    private DcMotor flywheelMotor = null;
    
    // Custom Gating / Transport Spacer Servo
    private Servo spacerServo = null;
    
    // Servo Position Constants (Adjust based on mechanical build)
    private static final double SERVO_CLOSED_POS = 0.0; // Block pollen channel
    private static final double SERVO_OPEN_POS = 0.5;   // Allow pollen to pass
    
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

    private DcMotor intake = null;

    @Override
    public void init() {
        telemetry.addData("Status", "Initializing Robot Hardware...");
        
        // 1. Hardware Map matching REV Control Hub configurations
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


        /*
         * Setting zeroPowerBehavior to BRAKE enables a "brake mode". This causes the motor to
         * slow down much faster when it is coasting. This creates a much more controllable
         * drivetrain. As the robot stops much quicker.
         */
        // Set zero power behavior for precise driving stops
        leftDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        rightDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);

        //more
        //intake.setZeroPowerBehavior(BRAKE);
        
        // 3. Set Initial Servo Position to locked/closed
        spacerServo.setPosition(SERVO_CLOSED_POS);
        
        telemetry.addData("Status", "Initialization Complete. Spacer Servo Reset.");
    }

    @Override
    public void init_loop() {}

    @Override
    public void start() {
        runtime.reset();
    }

    @Override
    public void loop() {
        // --- 1. DRIVETRAIN (Tank Drive Setup) ---
       /* double leftPower  = -gamepad1.left_stick_y;
        double rightPower = -gamepad1.right_stick_y;
        
        leftDrive.setPower(leftPower);
        rightDrive.setPower(rightPower);

        */
//more start
        /*
         * Here we call a function called arcadeDrive. The arcadeDrive function takes the input from
         * the joysticks, and applies power to the left and right drive motor to move the robot
         * as requested by the driver. "arcade" refers to the control style we're using here.
         * Much like a classic arcade game, when you move the left joystick forward both motors
         * work to drive the robot forward, and when you move the right joystick left and right
         * both motors work to rotate the robot. Combinations of these inputs can be used to create
         * more complex maneuvers.
         */
        arcadeDrive(-gamepad1.left_stick_y, gamepad1.right_stick_x);

        /*
         * Set the intake power variable to equal the right trigger, minus the left trigger.
         * Each trigger outputs a signal from 0-1, with 0 as fully released, and 1 fully depressed.
         * This gives us proportional control of the intake speed. The speed increases as we pull
         * the right trigger further. It's occasionally helpful to be able to reverse the intake,
         * so we also factor in the left trigger. If the left trigger is fully depressed,
         * the intakePower variable will be -1. If the right trigger is fully depressed, the variable
         * will be 1. If the driver pulls both triggers, the intake will remain off.
         * We use this technique (creating a variable, and setting it to our control inputs) to
         * allow us to avoid setting the same motors/servos power more than once per loop. That can
         * create erratic behavior.
         */
        intakePower = gamepad1.right_trigger - gamepad1.left_trigger;

        //intake.setPower(intakePower);


        // --- 2. INTAKE CONTROL ---
        /*if (gamepad1.right_trigger > 0.1) {
            intakeMotor.setPower(0.8);   // Collect pollen from floor
        } else if (gamepad1.left_trigger > 0.1) {
            intakeMotor.setPower(-0.8);  // Reverse intake to clear jams
        } else {
            intakeMotor.setPower(0.0);
        }

         */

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
