package org.firstinspires.ftc.teamcode;

import static com.qualcomm.robotcore.hardware.DcMotor.ZeroPowerBehavior.BRAKE;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.hardware.camera.WebcamName;
import org.firstinspires.ftc.vision.VisionPortal;
import org.firstinspires.ftc.vision.apriltag.AprilTagDetection;
import org.firstinspires.ftc.vision.apriltag.AprilTagProcessor;

import java.util.List;

@Autonomous(name="NachoBuzz: Hybrid Vision Auto", group="Autonomous")
public class BioBuzzSpacerBotAutoHybrid extends LinearOpMode {

    // Drivetrain Motors
    private DcMotor leftDrive = null;
    private DcMotor rightDrive = null;
    
    // Intake & Launcher Mechanisms
    private DcMotor intakeMotor = null;
    private DcMotor flywheelMotor = null;
    
    // Custom Gating / Transport Spacer Servo
    private Servo spacerServo = null;

    // Vision System Variables
    private AprilTagProcessor aprilTag;
    private VisionPortal visionPortal;
    
    // Vision & Mechanical Target Constraints
    private static final int TARGET_TAG_ID = 1;          // Change to match your target element ID
    private static final double DESIRED_DISTANCE = 12.0;  // Target alignment stopping point from the tag (inches)

    // Servo Position Constants (Mirrored from TeleOp)
    private static final double SERVO_CLOSED_POS = 0.0; 
    private static final double SERVO_OPEN_POS = 0.5;   

    private ElapsedTime runtime = new ElapsedTime();

    @Override
    public void runOpMode() {
        telemetry.addData("Status", "Initializing Vision Pipeline...");
        telemetry.update();

        // 1. Initialize the built-in SDK AprilTag Processor
        aprilTag = new AprilTagProcessor.Builder().build();

        // 2. Build the VisionPortal stream mapping "Webcam 1"
        visionPortal = new VisionPortal.Builder()
                .setCamera(hardwareMap.get(WebcamName.class, "Webcam 1"))
                .addProcessor(aprilTag)
                .build();
        
        // 3. Hardware Map matching TeleOp precisely
        leftDrive     = hardwareMap.get(DcMotor.class, "left_drive");
        rightDrive    = hardwareMap.get(DcMotor.class, "right_drive");
        intakeMotor   = hardwareMap.get(DcMotor.class, "intake");
        flywheelMotor = hardwareMap.get(DcMotor.class, "launcher");
        spacerServo   = hardwareMap.get(Servo.class, "spacer");

        // 4. Configure Directions
        leftDrive.setDirection(DcMotor.Direction.FORWARD);
        rightDrive.setDirection(DcMotor.Direction.REVERSE);
        intakeMotor.setDirection(DcMotor.Direction.FORWARD);
        flywheelMotor.setDirection(DcMotor.Direction.FORWARD);

        // 5. Set Brake Behaviors
        leftDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        rightDrive.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        intakeMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        
        // 6. Initial Position Setup
        spacerServo.setPosition(SERVO_CLOSED_POS);

        telemetry.addData("Status", "Initialization Complete. Ready.");
        telemetry.update();

        // Wait for the game to start (driver presses PLAY)
        waitForStart();

        if (opModeIsActive()) {
            
            // --- STEP 1: Fast time-based push to get close to the target zone ---
            telemetry.addData("Auto Step", "[1/5] Driving Forward (Time-Based)...");
            telemetry.update();
            leftDrive.setPower(0.5);
            rightDrive.setPower(0.5);
            sleep(1000); // Drive for 1.0 second (Shortened from 1.2s to leave room for vision adjustments)

            // --- STEP 2: Vision Target Acquisition & Fine Distance Adjustment ---
            telemetry.addData("Auto Step", "[2/5] Aligning with AprilTag ID: " + TARGET_TAG_ID);
            telemetry.update();
            
            runtime.reset();
            // Spend up to 3.5 seconds adjusting distance via live vision calculations
            while (opModeIsActive() && runtime.seconds() < 3.5) {
                double currentRange = getTagRange(TARGET_TAG_ID);

                if (currentRange == -1) {
                    // Tag not in view: hold chassis steady to prevent drifting blindly
                    leftDrive.setPower(0);
                    rightDrive.setPower(0);
                    continue;
                }

                // Error margin between target and live position
                double distanceError = currentRange - DESIRED_DISTANCE;

                // Stop adjusting if the chassis drifts within a tight 0.75-inch deadband
                if (Math.abs(distanceError) < 0.75) {
                    break;
                }

                // Proportional controller scale factor (adjust 0.04 if response is twitchy)
                double drivePower = distanceError * 0.04;
                
                // Enforce safety limits to prevent aggressive overshooting
                drivePower = Math.max(-0.35, Math.min(0.35, drivePower));

                leftDrive.setPower(drivePower);
                rightDrive.setPower(drivePower);

                telemetry.addData("Vision Track", "Tag Distance: %.2f in | Target Power: %.2f", currentRange, drivePower);
                telemetry.update();
            }

            // --- STEP 3: Complete Drivetrain Stall ---
            telemetry.addData("Auto Step", "[3/5] Drivetrain Stopped. Securing Position.");
            telemetry.update();
            leftDrive.setPower(0.0);
            rightDrive.setPower(0.0);
            sleep(250); // Pause to settle inertia

            // --- STEP 4: Launcher Pre-Spool Sequence ---
            telemetry.addData("Auto Step", "[4/5] Spinning up launcher...");
            telemetry.update();
            flywheelMotor.setPower(1.0);
            sleep(400); // Exact 0.4-second spool requirement from TeleOp

            // --- STEP 5: Multi-Fire Servo Gate Loop (6 Firing Waves total) ---
            intakeMotor.setPower(1.0); // Constant agitation to keep objects feeding smoothly

            for (int i = 0; i <= 5; i++) {
                if (!opModeIsActive()) break;

                telemetry.addData("Auto Step", "[5/5] Firing Wave %d/6", (i + 1));
                telemetry.update();

                // Clear the channel
                spacerServo.setPosition(SERVO_OPEN_POS);
                sleep(300); 

                // Block and let launcher build RPM momentum back up
                spacerServo.setPosition(SERVO_CLOSED_POS);
                sleep(400); 
            }

            // Clean system structural shutdown
            intakeMotor.setPower(0.0);
            flywheelMotor.setPower(0.0);
            spacerServo.setPosition(SERVO_CLOSED_POS);
            
            // Close camera processing stream cleanly to lower CPU footprint
            visionPortal.close();

            telemetry.addData("Status", "Autonomous Routine Completed Successfully.");
            telemetry.update();
        }
    }

    /**
     * Loops active vision buffers to track down a specific Target ID and returns its distance in inches.
     * Returns -1 if the target tag is missing from the camera's frame of reference.
     */
    private double getTagRange(int targetId) {
        List<AprilTagDetection> detections = aprilTag.getDetections(); //
        for (AprilTagDetection detection : detections) {
            if (detection.id == targetId && detection.ftcPose != null) {
                return detection.ftcPose.range; // Returns absolute point-to-point range in inches
            }
        }
        return -1; 
    }
}
