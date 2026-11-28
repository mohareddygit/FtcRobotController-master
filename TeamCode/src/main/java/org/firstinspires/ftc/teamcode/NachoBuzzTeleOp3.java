package org.firstinspires.ftc.teamcode;

import static com.qualcomm.robotcore.hardware.DcMotor.ZeroPowerBehavior.BRAKE;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.util.ElapsedTime;

@TeleOp(name="NachoBuzzTeleOp3", group="Iterative Opmode")
public class NachoBuzzTeleOp3 extends OpMode {

    // Drivetrain Motors
    private DcMotor leftDrive = null;
    private DcMotor rightDrive = null;

    // Intake & Launcher Mechanisms
    private DcMotor intakeMotor = null;
    private DcMotor flywheelMotor = null;

    // Custom Gating / Transport Spacer Servo
    private CRServo spacerServo = null;

    // Continuous Rotation Servo driving the main Gecko Wheel collector
    private CRServo flowerServo = null;

    // Continuous Rotation Power Level Constants for the Spacer Gate
    private static final double SPIN_STOP_POWER    =  0.0;
    private static final double JOYSTICK_DEADZONE  =  0.1;

    // Timing states
    private ElapsedTime runtime = new ElapsedTime();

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

        // Map the spacer servo as a continuous rotation class object
        spacerServo   = hardwareMap.get(CRServo.class, "spacer");

        // Map the continuous rotation Gecko Wheel servo
        flowerServo   = hardwareMap.get(CRServo.class, "flower_servo");

        // 2. Configure Directions
        leftDrive.setDirection(DcMotor.Direction.FORWARD);
        rightDrive.setDirection(DcMotor.Direction.REVERSE);
        intakeMotor.setDirection(DcMotor.Direction.FORWARD);
        flywheelMotor.setDirection(DcMotor.Direction.FORWARD);

        // Verified hardware directions
        spacerServo.setDirection(CRServo.Direction.REVERSE);
        flowerServo.setDirection(CRServo.Direction.REVERSE);

        // Set zero power behavior for precise driving stops
        leftDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        rightDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        intakeMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);

        // 3. Set Initial Servo Status to stopped
        spacerServo.setPower(SPIN_STOP_POWER);
        flowerServo.setPower(SPIN_STOP_POWER);

        telemetry.addData("Status", "Initialization Complete.");
    }

    @Override
    public void init_loop() {}

    @Override
    public void start() {
        runtime.reset();
    }

    @Override
    public void loop() {
        // --- 1. DRIVETRAIN (GAMEPAD 1) ---
        // Driver 1 manages the arcade drive sticks to maneuver the robot field position
        arcadeDrive(-gamepad1.left_stick_y, gamepad1.right_stick_x);

        // --- 2. GECKO WHEEL COLLECTION PIPELINE (GAMEPAD 1) ---
        // Driver 1 manages the intake collection sweepers using triggers for immediate field capture
        intakePower = gamepad1.right_trigger - gamepad1.left_trigger;
        intakeMotor.setPower(intakePower);
        flowerServo.setPower(intakePower);

        // --- 3. INDEPENDENT FLYWHEEL & SPACER CONTROL (GAMEPAD 2) ---
        // Co-Pilot controls spacer feed with Left Stick Y and flywheel speed with Right Stick Y
        double spacerPower = -gamepad2.left_stick_y;
        double flywheelPower = -gamepad2.right_stick_y;

        // Apply deadzone to Left Stick Y for the Spacer Servo
        if (Math.abs(spacerPower) > JOYSTICK_DEADZONE) {
            spacerServo.setPower(spacerPower);
        } else {
            spacerServo.setPower(SPIN_STOP_POWER);
        }

        // Apply deadzone to Right Stick Y for the Flywheel Motor
        if (Math.abs(flywheelPower) > JOYSTICK_DEADZONE) {
            flywheelMotor.setPower(flywheelPower);
        } else {
            flywheelMotor.setPower(0.0);
        }

        // --- 4. TELEMETRY MONITORING ---
        telemetry.addData("Runtime", "%.1f seconds", runtime.seconds());
        telemetry.addData("Drive/Intake (G1)", "L Pow: %.2f | R Pow: %.2f | Intake: %.2f", leftPower, rightPower, intakePower);
        telemetry.addData("Spacer CR Power (G2 L-Stick)", "%.2f", spacerServo.getPower());
        telemetry.addData("Flywheel Power (G2 R-Stick)", "%.2f", flywheelMotor.getPower());
    }

    @Override
    public void stop() {
        leftDrive.setPower(0);
        rightDrive.setPower(0);
        intakeMotor.setPower(0);
        flywheelMotor.setPower(0);
        spacerServo.setPower(SPIN_STOP_POWER);
        flowerServo.setPower(SPIN_STOP_POWER);
    }

    void arcadeDrive(double forward, double rotate) {
        leftPower = forward + rotate;
        rightPower = forward - rotate;

        leftDrive.setPower(leftPower);
        rightDrive.setPower(rightPower);
    }
}
